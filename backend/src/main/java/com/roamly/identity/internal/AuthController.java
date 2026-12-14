package com.roamly.identity.internal;

import com.roamly.identity.RoamlyUser;
import com.roamly.shared.web.Problems;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);
    private static final Duration SIGN_IN_WINDOW = Duration.ofMinutes(15);
    // BCrypt reads no more than this many bytes.
    private static final int MAX_PASSWORD_BYTES = 72;

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final AuthenticationManager authentication;
    private final SecurityContextRepository contexts;
    private final CsrfTokenRepository csrfTokens;
    private final FindByIndexNameSessionRepository<? extends Session> sessions;
    private final RateLimiter limiter;
    private final SecurityProperties properties;

    AuthController(
            UserRepository users,
            PasswordEncoder encoder,
            AuthenticationManager authentication,
            SecurityContextRepository contexts,
            CsrfTokenRepository csrfTokens,
            FindByIndexNameSessionRepository<? extends Session> sessions,
            RateLimiter limiter,
            SecurityProperties properties) {
        this.users = users;
        this.encoder = encoder;
        this.authentication = authentication;
        this.contexts = contexts;
        this.csrfTokens = csrfTokens;
        this.sessions = sessions;
        this.limiter = limiter;
        this.properties = properties;
    }

    /** Makes the browser receive the CSRF cookie before its first write. */
    @GetMapping("/csrf")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void csrf(CsrfToken token) {
        token.getToken();
    }

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    Profile register(@Valid @RequestBody Registration body, HttpServletRequest request, HttpServletResponse response) {
        requireUsablePassword(body.password());
        // The address can be forged behind some proxies, so a second limit does not depend on it.
        if (!limiter.tryAcquire(
                        "register|" + request.getRemoteAddr(), properties.registrationsPerHour(), Duration.ofHours(1))
                || !limiter.tryAcquire("register-all", properties.registrationsPerHourOverall(), Duration.ofHours(1))) {
            throw Problems.of(HttpStatus.TOO_MANY_REQUESTS, "Too many new accounts right now. Try again later.");
        }
        String email = normalise(body.email());
        if (users.existsByEmail(email)) {
            throw alreadyRegistered();
        }
        User user;
        try {
            user = users.saveAndFlush(new User(
                    email, encoder.encode(body.password()), body.displayName().strip()));
        } catch (DataIntegrityViolationException raced) {
            throw alreadyRegistered();
        }
        startSession(email, body.password(), request, response);
        return Profile.of(user);
    }

    @PostMapping("/auth/login")
    Profile login(@Valid @RequestBody Credentials body, HttpServletRequest request, HttpServletResponse response) {
        String email = normalise(body.email());
        String key = "login|" + request.getRemoteAddr() + "|" + email;
        String accountKey = "login-account|" + email;
        if (!limiter.tryAcquire(key, properties.signInAttempts(), SIGN_IN_WINDOW)
                || !limiter.tryAcquire(accountKey, properties.signInAttemptsPerAccount(), SIGN_IN_WINDOW)) {
            throw Problems.of(HttpStatus.TOO_MANY_REQUESTS, "Too many sign-in attempts. Try again in 15 minutes.");
        }
        try {
            startSession(email, body.password(), request, response);
        } catch (AuthenticationException failed) {
            log.warn("Sign-in failed");
            // The same message whether or not the account exists.
            throw Problems.of(HttpStatus.UNAUTHORIZED, "Email or password is incorrect.");
        }
        limiter.reset(key);
        limiter.reset(accountKey);
        return users.findByEmail(email).map(Profile::of).orElseThrow();
    }

    @GetMapping("/me")
    Profile me(@AuthenticationPrincipal RoamlyUser current) {
        return users.findById(current.id())
                .map(Profile::of)
                .orElseThrow(() -> Problems.of(HttpStatus.UNAUTHORIZED, "Sign in to continue."));
    }

    /** Removes the account and, through the database, everything it owns. */
    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(
            @AuthenticationPrincipal RoamlyUser current,
            @Valid @RequestBody PasswordConfirmation body,
            HttpServletRequest request) {
        User user = users.findById(current.id()).orElseThrow();
        String key = "delete|" + current.id();
        if (!limiter.tryAcquire(key, properties.signInAttempts(), SIGN_IN_WINDOW)) {
            throw Problems.of(HttpStatus.TOO_MANY_REQUESTS, "Too many attempts. Try again in 15 minutes.");
        }
        if (!encoder.matches(body.password(), user.passwordHash())) {
            throw Problems.of(HttpStatus.BAD_REQUEST, "That password is incorrect.");
        }
        users.delete(user);
        sessions.findByPrincipalName(user.email()).keySet().forEach(sessions::deleteById);
        var session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
        log.info("Account deleted");
    }

    private void startSession(String email, String password, HttpServletRequest request, HttpServletResponse response) {
        Authentication result =
                authentication.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(email, password));
        // A new session ID and CSRF token on sign-in, so earlier ones cannot be reused.
        request.getSession(true);
        request.changeSessionId();
        csrfTokens.saveToken(null, request, response);
        csrfTokens.saveToken(csrfTokens.generateToken(request), request, response);
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(result);
        SecurityContextHolder.setContext(context);
        contexts.saveContext(context, request, response);
    }

    private static void requireUsablePassword(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw Problems.of(HttpStatus.BAD_REQUEST, "That password is too long.");
        }
    }

    private static RuntimeException alreadyRegistered() {
        return Problems.of(HttpStatus.CONFLICT, "An account with that email already exists.");
    }

    private static String normalise(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    record Registration(
            @NotBlank @Email @Size(max = 254) String email,

            @NotBlank @Size(min = 10, max = 72, message = "must be 10 to 72 characters")
            String password,

            @NotBlank @Size(max = 60) String displayName) {}

    record Credentials(
            @NotBlank @Size(max = 254) String email,
            @NotBlank @Size(max = 200) String password) {}

    record PasswordConfirmation(@NotBlank @Size(max = 200) String password) {}

    record Profile(String email, String displayName, String role, Instant createdAt) {
        static Profile of(User user) {
            return new Profile(user.email(), user.displayName(), user.role(), user.createdAt());
        }
    }
}
