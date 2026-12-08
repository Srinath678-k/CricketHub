package com.crickethub.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final String mailHost;
    private final String mailFrom;
    private final String frontendUrl;

    public EmailService(
        ObjectProvider<JavaMailSender> mailSenderProvider,
        @Value("${spring.mail.host:}") String mailHost,
        @Value("${app.mail.from:}") String mailFrom,
        @Value("${app.frontend.url:http://localhost:5173}") String frontendUrl
    ) {
        this.mailSender = mailSenderProvider.getIfAvailable();
        this.mailHost = mailHost != null ? mailHost.trim() : "";
        this.mailFrom = mailFrom != null ? mailFrom.trim() : "";
        this.frontendUrl = frontendUrl != null ? frontendUrl.replaceAll("/+$", "") : "http://localhost:5173";
    }

    public boolean isConfigured() {
        return mailSender != null && !mailHost.isBlank() && !mailFrom.isBlank();
    }

    public boolean sendVerificationEmail(String toEmail, String fullName, String token) {
        String verifyUrl = frontendUrl + "/verify-email?token=" + token;
        String subject = "Verify your CricketHub email address";
        String body = "Hi " + fullName + ",\n\n"
            + "Welcome to CricketHub! Please verify your email address by opening the link below:\n\n"
            + verifyUrl + "\n\n"
            + "This link expires in 24 hours. If you did not register on CricketHub, you can ignore this email.\n";
        return sendEmail(toEmail, subject, body);
    }

    public boolean sendPasswordResetEmail(String toEmail, String fullName, String token) {
        String resetUrl = frontendUrl + "/reset-password?token=" + token;
        String subject = "Reset your CricketHub password";
        String body = "Hi " + fullName + ",\n\n"
            + "We received a request to reset your CricketHub password. Open the link below to set a new password:\n\n"
            + resetUrl + "\n\n"
            + "This link expires in 30 minutes and can only be used once. If you did not request this, ignore this email.\n";
        return sendEmail(toEmail, subject, body);
    }

    private boolean sendEmail(String toEmail, String subject, String body) {
        if (!isConfigured()) {
            log.warn("SMTP is not configured (MAIL_HOST / MAIL_FROM missing); skipping email delivery to {}", toEmail);
            return false;
        }
        SimpleMailMessage msg = new SimpleMailMessage();
        msg.setFrom(mailFrom);
        msg.setTo(toEmail);
        msg.setSubject(subject);
        msg.setText(body);
        mailSender.send(msg);
        log.info("Sent email '{}' to {}", subject, toEmail);
        return true;
    }
}
