package com.Mini_OTA.rebuild.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.TemplateEngine;

@Service
public class EmailService {
    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;
    public EmailService(JavaMailSender mailSender, TemplateEngine templateEngine) {
        this.mailSender = mailSender;
        this.templateEngine = templateEngine;
    }
    @Async
    public void sendSimpleEmail(String to, String subject, String content) throws MessagingException {

        Context context = new Context();

        context.setVariable("subject", subject);

        context.setVariable("content", content);

        context.setVariable("url", "Local Host");

        String html = templateEngine.process(

                "testable",

                context

        );

        MimeMessage message = mailSender.createMimeMessage();

        MimeMessageHelper helper =

                new MimeMessageHelper(message, true, "UTF-8");

        helper.setTo(to);

        helper.setSubject(subject);

        helper.setText(html, true);

        mailSender.send(message);

    }

    @Async
    public void sendOtpEmail(String to, String otp, long expireInMinutes) throws MessagingException {

        Context context = new Context();

        context.setVariable("otp", otp);

        context.setVariable("expireInMinutes", expireInMinutes);

        String html = templateEngine.process(

                "otp-register",

                context

        );

        MimeMessage message = mailSender.createMimeMessage();

        MimeMessageHelper helper =

                new MimeMessageHelper(message, true, "UTF-8");

        helper.setTo(to);

        helper.setSubject("Your Mini OTA verification code");

        helper.setText(html, true);

        mailSender.send(message);

    }

    // Not @Async: the caller must know whether the mail server accepted the
    // message before reporting success (see GuestOtpService).
    @Async
    public void sendGuestBookingOtpEmail(String to, String otp, long expireInMinutes) throws MessagingException {

        Context context = new Context();

        context.setVariable("otp", otp);

        context.setVariable("expireInMinutes", expireInMinutes);

        context.setVariable("title", "Confirm Booking");

        context.setVariable("description", "Use the code below to confirm your Mini OTA booking.");

        String html = templateEngine.process(

                "otp-register",

                context

        );

        MimeMessage message = mailSender.createMimeMessage();

        MimeMessageHelper helper =

                new MimeMessageHelper(message, true, "UTF-8");

        helper.setTo(to);

        helper.setSubject("Confirm Booking");

        helper.setText(html, true);

        mailSender.send(message);

    }

    @Async
    public void sendPasswordResetEmail(String to, String resetLink, long expireInMinutes) throws MessagingException {

        Context context = new Context();

        context.setVariable("resetLink", resetLink);

        context.setVariable("expireInMinutes", expireInMinutes);

        String html = templateEngine.process(

                "password-reset",

                context

        );

        MimeMessage message = mailSender.createMimeMessage();

        MimeMessageHelper helper =

                new MimeMessageHelper(message, true, "UTF-8");

        helper.setTo(to);

        helper.setSubject("Reset your Mini OTA password");

        helper.setText(html, true);

        mailSender.send(message);

    }

    @Async
    public void sendPasswordChangedEmail(String to, String changedAt) throws MessagingException {

        Context context = new Context();

        context.setVariable("changedAt", changedAt);

        String html = templateEngine.process(

                "password-changed",

                context

        );

        MimeMessage message = mailSender.createMimeMessage();

        MimeMessageHelper helper =

                new MimeMessageHelper(message, true, "UTF-8");

        helper.setTo(to);

        helper.setSubject("Your Mini OTA password was changed");

        helper.setText(html, true);

        mailSender.send(message);

    }

}
