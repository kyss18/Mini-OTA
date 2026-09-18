package com.Mini_OTA.rebuild.controller;

import com.Mini_OTA.rebuild.service.EmailService;
import jakarta.mail.MessagingException;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class SendEmailController {
    private final EmailService emailService;
    @GetMapping("/send-email")
    public void sendmail() throws MessagingException {
        this.emailService.sendSimpleEmail("tranhoangthong345@gmail.com","Test","Hello");
    }
}
