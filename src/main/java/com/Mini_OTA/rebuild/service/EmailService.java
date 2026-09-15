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

}
