package com.integralab.auth;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
public class AccountMailService {
    private final ObjectProvider<JavaMailSender> mail;
    private final boolean enabled;
    private final String from;
    private final String frontendUrl;
    public AccountMailService(ObjectProvider<JavaMailSender> mail,
            @Value("${app.mail.enabled:false}") boolean enabled,
            @Value("${app.mail.from:}") String from,
            @Value("${app.frontend-url:http://localhost:5173}") String frontendUrl) {
        this.mail = mail; this.enabled = enabled; this.from = from;
        this.frontendUrl = frontendUrl.replaceAll("/+$", "");
    }
    public void requireAvailable() {
        if (!enabled || from.isBlank() || mail.getIfAvailable() == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Account email is not configured");
        }
    }
    public void sendToken(String email, String purpose, String token) {
        requireAvailable();
        var message = new SimpleMailMessage();
        message.setFrom(from); message.setTo(email);
        message.setSubject(purpose.equals("RESET") ? "IntegraLab: redefinir senha / reset password" : "IntegraLab: confirmar e-mail / verify email");
        String path = purpose.equals("RESET") ? "/reset-password" : "/verify-email";
        message.setText("Abra o link para continuar / Open the link to continue:\n" + frontendUrl + path + "#token=" + token
                + "\n\nO link expira em 30 minutos e pode ser usado uma vez. / This link expires in 30 minutes and can be used once.");
        mail.getObject().send(message);
    }
}
