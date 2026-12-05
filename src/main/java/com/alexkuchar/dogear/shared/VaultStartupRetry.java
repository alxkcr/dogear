package com.alexkuchar.dogear.shared;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.boot.bootstrap.BootstrapRegistry;
import org.springframework.boot.bootstrap.BootstrapRegistryInitializer;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.logging.DeferredLog;
import org.springframework.cloud.vault.config.VaultProperties;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.http.client.InterceptingClientHttpRequestFactory;
import org.springframework.util.backoff.BackOffExecution;
import org.springframework.util.backoff.ExponentialBackOff;
import org.springframework.vault.client.ClientHttpRequestFactoryFactory;
import org.springframework.vault.config.AbstractVaultConfiguration.ClientFactoryWrapper;
import org.springframework.vault.support.ClientOptions;
import org.springframework.vault.support.SslConfiguration;

class VaultStartupRetry implements BootstrapRegistryInitializer {

    private static final Duration DEFAULT_TIMEOUT = Duration.ofMinutes(10);

    @Override
    public void initialize(BootstrapRegistry registry) {
        var starting = new AtomicBoolean(true);
        var log = new DeferredLog();
        registry.addCloseListener(event -> {
            starting.set(false);
            log.switchTo(VaultStartupRetry.class);
        });
        registry.registerIfAbsent(ClientFactoryWrapper.class, context -> {
            var vault = context.get(VaultProperties.class);
            var timeout = context.get(Binder.class)
                    .bind("dogear.vault.startup-timeout", Duration.class)
                    .orElse(DEFAULT_TIMEOUT);
            var options = new ClientOptions(
                    Duration.ofMillis(vault.getConnectionTimeout()), Duration.ofMillis(vault.getReadTimeout()));
            var factory = new InterceptingClientHttpRequestFactory(
                    ClientHttpRequestFactoryFactory.create(options, SslConfiguration.unconfigured()),
                    List.of(new RetryWhileStarting(starting, Instant.now().plus(timeout), log)));
            var wrapper = new ClientFactoryWrapper(factory);
            try {
                wrapper.afterPropertiesSet();
            } catch (Exception exception) {
                throw new IllegalStateException(exception);
            }
            return wrapper;
        });
    }

    private record RetryWhileStarting(AtomicBoolean starting, Instant deadline, DeferredLog log)
            implements ClientHttpRequestInterceptor {

        @Override
        public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
                throws IOException {
            if (!starting.get()) {
                return execution.execute(request, body);
            }
            var backOff = new ExponentialBackOff(500, 2);
            backOff.setMaxInterval(10_000);
            var waits = backOff.start();
            while (true) {
                long wait;
                try {
                    var response = execution.execute(request, body);
                    if (response.getStatusCode().value() != HttpStatus.SERVICE_UNAVAILABLE.value()) {
                        return response;
                    }
                    wait = nextWait(waits);
                    if (wait == BackOffExecution.STOP) {
                        return response;
                    }
                    response.close();
                    log.warn("Vault is sealed, retrying in " + wait + " ms");
                } catch (IOException exception) {
                    wait = nextWait(waits);
                    if (wait == BackOffExecution.STOP) {
                        throw exception;
                    }
                    log.warn("Vault is unreachable (" + exception.getMessage() + "), retrying in " + wait + " ms");
                }
                sleep(wait);
            }
        }

        private long nextWait(BackOffExecution waits) {
            var remaining = Duration.between(Instant.now(), deadline).toMillis();
            return remaining <= 0 ? BackOffExecution.STOP : Math.min(waits.nextBackOff(), remaining);
        }

        private static void sleep(long millis) throws IOException {
            try {
                Thread.sleep(millis);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IOException("Interrupted while waiting for Vault", exception);
            }
        }
    }
}
