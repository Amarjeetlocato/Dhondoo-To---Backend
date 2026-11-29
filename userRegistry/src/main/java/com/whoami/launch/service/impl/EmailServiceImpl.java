package com.whoami.launch.service.impl;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import com.whoami.launch.service.EmailService;

import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender primaryMailSender;
    private final JavaMailSender secondaryMailSender;
    private final TemplateEngine templateEngine;

    public EmailServiceImpl(
            @Qualifier("primaryMailSender") JavaMailSender primaryMailSender,
            @Autowired(required = false) @Qualifier("secondaryMailSender") JavaMailSender secondaryMailSender,
            TemplateEngine templateEngine) {
        this.primaryMailSender = primaryMailSender;
        this.secondaryMailSender = secondaryMailSender;
        this.templateEngine = templateEngine;
    }

    private void sendHtmlEmail(
            String to,
            String subject,
            String htmlContent) {

        // 1. Try sending via primary mail sender
        try {
            log.info("Attempting to send email to {} via Primary SMTP...", to);
            MimeMessage message = primaryMailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlContent, true);

            primaryMailSender.send(message);
            log.info("Email successfully sent to {} via Primary SMTP", to);
            return;
        } catch (Exception primaryEx) {
            log.warn("Primary SMTP failed to send email to {}: {}. Evaluating fallback...", to, primaryEx.getMessage());

            // 2. If fallback sender is configured, try sending via secondary mail sender
            if (secondaryMailSender != null) {
                try {
                    log.info("Attempting to send email to {} via Fallback Secondary SMTP...", to);
                    MimeMessage fallbackMessage = secondaryMailSender.createMimeMessage();
                    MimeMessageHelper fallbackHelper = new MimeMessageHelper(fallbackMessage, true, "UTF-8");
                    fallbackHelper.setTo(to);
                    fallbackHelper.setSubject(subject);
                    fallbackHelper.setText(htmlContent, true);

                    secondaryMailSender.send(fallbackMessage);
                    log.info("Email successfully sent to {} via Fallback Secondary SMTP!", to);
                    return;
                } catch (Exception secondaryEx) {
                    log.error("Secondary SMTP fallback also failed to send email to {}: {}", to, secondaryEx.getMessage());
                    throw new RuntimeException("Both primary and fallback email sending failed: " + secondaryEx.getMessage(), secondaryEx);
                }
            } else {
                throw new RuntimeException("Primary email failed and no secondary fallback is configured: " + primaryEx.getMessage(), primaryEx);
            }
        }
    }

    @Override
    public void sendWelcomeEmail(
            String email,
            String fullName) {

        Context context = new Context();

        context.setVariable(
                "name",
                fullName
        );

        String html =
                templateEngine.process(
                        "emails/welcome",
                        context
                );

        sendHtmlEmail(
                email,
                "Welcome to Launch 🎉",
                html
        );
    }

    @Override
    public void sendForgotPasswordEmail(
            String email,
            String otp) {

        Context context = new Context();

        context.setVariable(
                "name",
                email
        );

        context.setVariable(
                "email",
                email
        );

        context.setVariable(
                "otp",
                otp
        );

        String html =
                templateEngine.process(
                        "emails/forgot-password",
                        context
                );

        sendHtmlEmail(
                email,
                "Password Reset Request",
                html
        );
    }

    @Override
    public void sendProfileUpdatedEmail(
            String email,
            String fullName) {

        Context context = new Context();

        context.setVariable(
                "name",
                fullName
        );

        String html =
                templateEngine.process(
                        "emails/profile-updated",
                        context
                );

        sendHtmlEmail(
                email,
                "Profile Updated Successfully",
                html
        );
    }
   
    @Override
    public void sendVerificationOtpEmail(
            String email,
            String otp) {

        Map<String, Object> variables = new HashMap<>();
        variables.put("name", email);
        variables.put("otp", otp);

        String htmlContent =
                templateEngine.process(
                        "emails/verify-otp",
                        new Context(Locale.getDefault(), variables)
                );
System.out.println("IIIIIIIIIII");
        sendHtmlEmail(
                email,
                "Verify Your Email - OTP",
                htmlContent
        );
        
        System.out.println("IIIIIIIIIII");
    }
   

    @Override
    public void sendPasswordUpdatedEmail(
            String email,
            String fullName) {

        Context context = new Context();

        context.setVariable(
                "name",
                fullName
        );

        String html =
                templateEngine.process(
                        "emails/password-updated",
                        context
                );

        sendHtmlEmail(
                email,
                "Password Updated Successfully",
                html
        );
    }

    @Override
    public void sendEmailUpdatedEmail(
            String email,
            String fullName) {

        Context context = new Context();

        context.setVariable(
                "name",
                fullName
        );

        String html =
                templateEngine.process(
                        "emails/email-updated",
                        context
                );

        sendHtmlEmail(
                email,
                "Email Address Updated",
                html
        );
    }

    @Override
    public void sendAccountDeletedEmail(
            String email,
            String fullName) {

        Context context = new Context();

        context.setVariable(
                "name",
                fullName
        );

        String html =
                templateEngine.process(
                        "emails/deleted-account",
                        context
                );

        sendHtmlEmail(
                email,
                "Account Deleted Successfully",
                html
        );
    }

    @Override
    public void sendAccountRetrievedEmail(
            String email,
            String fullName) {

        Context context = new Context();

        context.setVariable(
                "name",
                fullName
        );

        String html =
                templateEngine.process(
                        "emails/account-retrived",
                        context
                );

        sendHtmlEmail(
                email,
                "Account Restored Successfully",
                html
        );
    }

    @Override
    public void sendNewLoginEmail(
            String email,
            String fullName,
            String device,
            String time) {

        Context context = new Context();

        context.setVariable(
                "name",
                fullName
        );

        context.setVariable(
                "device",
                device
        );

        context.setVariable(
                "time",
                time
        );

        String html =
                templateEngine.process(
                        "emails/new-login",
                        context
                );

        sendHtmlEmail(
                email,
                "New Login Detected",
                html
        );
    }
}