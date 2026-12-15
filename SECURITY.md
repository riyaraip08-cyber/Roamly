# Security and Privacy

Status: proposed controls; **none implemented yet**.

## Assets
Accounts, travel dates (they reveal when someone is away), API keys, LLM budget.

## Authentication
Email and password with Spring Security's delegating password encoder; server sessions in PostgreSQL; HttpOnly, Secure, SameSite cookies; CSRF tokens; session rotation on sign-in; 30-minute idle and 7-day absolute timeout (proposed). Email verification and password reset need an email service, to be decided before public launch.

## Authorization
Roles TRAVELER and ADMIN. Ownership checked in the service layer on every access; others' resources return 404. Admins cannot read user messages or trips. Each endpoint has a test for the wrong user.

## Rate limits (proposed starting values)
| Target | Limit |
|---|---|
| Sign-in | 5 per 15 minutes per account and IP |
| Registration | 5 per hour per IP |
| General API | 100 per minute per user |
| Planning runs | 5 per day per user, 1 active per trip |
| Chat messages | 30 per hour per user |
| All LLM spend | Monthly cap; new runs stop when reached |

## Implemented so far
Sessions, CSRF, BCrypt, ownership checks (tested for another user), sign-in and registration limits, content security policy, 30-minute idle and 7-day absolute timeout. Exploring an area needs no account: it accepts only destinations with a stored boundary, one background worker makes one request at a time, and a failed area waits five minutes before a retry. Map data is written by the public: it is shown as text, and website values are kept only if they are plain http or https addresses.

Not yet: the general API and planning limits above, audit log, email verification, password reset. Limits are held in memory, so they reset on restart and count per instance. In `prod` the client address comes from forwarded headers, which a client may be able to forge unless the proxy overwrites them. Two limits therefore ignore the address: 20 sign-in attempts per account in 15 minutes and 100 new accounts per hour overall. The cost is that someone can lock an account out of sign-in for 15 minutes, or use up the hourly sign-up allowance. Registration reveals whether an email already has an account.

## Threats
| Threat | Controls |
|---|---|
| Prompt injection from retrieved, web or provider text | Treated as delimited data; read-only tools; no arbitrary URL fetch; writes only through user-confirmed change sets; identity from session; injection tests |
| Exfiltration through model output | No remote images; only stored source links |
| XSS, CSRF | Sanitised Markdown, CSP, tokens |
| SSRF | Provider hosts fixed in configuration |
| Cost abuse | Quotas and caps above; no LLM for guests |
| Secret leakage | Environment variables; `.env` ignored; `.env.example` has no values; CI secret scan; no keys in frontend |
| Vulnerable dependencies | CI scanning, Dependabot, pinned versions |

Injection defences reduce but do not remove risk. The damage limit is that tools cannot write, book or send.

## Privacy
- Collect the minimum: no traveller names, identity documents or payment data.
- No names or emails sent to LLM or travel providers. Free text a user types does reach the LLM and search provider; say so in the UI.
- Export and delete on request. Logs exclude content and tokens.
- Review the DPDP Act obligations before any public launch.

## Never
Bookings, payments, stored card data or passport numbers.
