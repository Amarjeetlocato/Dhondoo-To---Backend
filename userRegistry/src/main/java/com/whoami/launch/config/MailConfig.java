package com.whoami.launch.config;

import java.util.Properties;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

@Configuration
public class MailConfig {

    @Value("${spring.mail.host:smtp.gmail.com}")
    private String primaryHost;

    @Value("${spring.mail.port:587}")
    private int primaryPort;

    @Value("${spring.mail.username:}")
    private String primaryUsername;

    @Value("${spring.mail.password:}")
    private String primaryPassword;

    // Secondary / Fallback SMTP Configuration (via Environment Variables)
    @Value("${spring.mail.secondary.host:smtp.gmail.com}")
    private String secondaryHost;

    @Value("${spring.mail.secondary.port:587}")
    private int secondaryPort;

    @Value("${spring.mail.secondary.username:}")
    private String secondaryUsername;

    @Value("${spring.mail.secondary.password:}")
    private String secondaryPassword;

    @Bean(name = "primaryMailSender")
    @Primary
    public JavaMailSender primaryMailSender() {
        return buildMailSender(primaryHost, primaryPort, primaryUsername, primaryPassword);
    }

    @Bean(name = "secondaryMailSender")
    public JavaMailSender secondaryMailSender() {
        if (secondaryUsername == null || secondaryUsername.trim().isEmpty()) {
            return null;
        }
        return buildMailSender(secondaryHost, secondaryPort, secondaryUsername, secondaryPassword);
    }

    private JavaMailSender buildMailSender(String host, int port, String username, String password) {
        JavaMailSenderImpl mailSender = new JavaMailSenderImpl();
        mailSender.setHost(host);
        mailSender.setPort(port);
        mailSender.setUsername(username);
        mailSender.setPassword(password);

        Properties props = mailSender.getJavaMailProperties();
        props.put("mail.transport.protocol", "smtp");
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.connectiontimeout", "5000");
        props.put("mail.smtp.timeout", "5000");
        props.put("mail.smtp.writetimeout", "5000");

        return mailSender;
    }
}
