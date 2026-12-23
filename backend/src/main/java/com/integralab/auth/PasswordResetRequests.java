package com.integralab.auth;

import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** Handles password reset requests in the background, so every request gets the same reply. */
@Service
public class PasswordResetRequests {
    private static final Logger log = LoggerFactory.getLogger(PasswordResetRequests.class);

    private final AccountSecurityService accounts;
    private final AccountMailService mail;
    private final ThreadPoolExecutor worker = new ThreadPoolExecutor(2, 2, 0, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(200), task -> new Thread(task, "password-reset"));

    public PasswordResetRequests(AccountSecurityService accounts, AccountMailService mail) {
        this.accounts = accounts;
        this.mail = mail;
    }

    public void submit(String email) {
        // A disabled mail service is a configuration problem reported for every address.
        mail.requireAvailable();
        String requestId = MDC.get("requestId");
        try {
            worker.execute(() -> process(email, requestId));
        } catch (RejectedExecutionException e) {
            log.error("Password reset request discarded requestId={} reason=queue-full", requestId);
        }
    }

    private void process(String email, String requestId) {
        try {
            accounts.requestToken(email, "RESET");
        } catch (Exception e) {
            // Exception messages may carry the address, so only the type is logged.
            log.error("Password reset request failed requestId={} type={}", requestId, e.getClass().getSimpleName());
        }
    }

    @PreDestroy
    void stop() throws InterruptedException {
        worker.shutdown();
        if (!worker.awaitTermination(15, TimeUnit.SECONDS)) worker.shutdownNow();
    }
}
