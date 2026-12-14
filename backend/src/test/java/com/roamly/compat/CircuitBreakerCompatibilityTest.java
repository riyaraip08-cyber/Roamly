package com.roamly.compat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Resilience4j 2.4.0 was built against Boot 4.0; this checks that its annotations work on the version we use. */
@SpringBootTest(
        classes = CircuitBreakerCompatibilityTest.Config.class,
        properties = {
            "spring.ai.model.chat=none",
            "spring.ai.model.embedding=none",
            // No database here, so readiness cannot include it.
            "management.endpoint.health.group.readiness.include=readinessState",
            "resilience4j.circuitbreaker.instances.demo.sliding-window-size=2",
            "resilience4j.circuitbreaker.instances.demo.minimum-number-of-calls=2",
            "resilience4j.circuitbreaker.instances.demo.wait-duration-in-open-state=1m"
        })
class CircuitBreakerCompatibilityTest {

    @Autowired
    private FailingProvider provider;

    @Test
    void circuitOpensAfterRepeatedFailures() {
        assertThatThrownBy(provider::call).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(provider::call).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(provider::call).isInstanceOf(CallNotPermittedException.class);
        assertThat(provider.calls()).isEqualTo(2);
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration(exclude = DataSourceAutoConfiguration.class)
    static class Config {

        @Bean
        FailingProvider failingProvider() {
            return new FailingProvider();
        }
    }

    static class FailingProvider {

        private final AtomicInteger calls = new AtomicInteger();

        @CircuitBreaker(name = "demo")
        public void call() {
            calls.incrementAndGet();
            throw new IllegalStateException("provider down");
        }

        public int calls() {
            return calls.get();
        }
    }
}
