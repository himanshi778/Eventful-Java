package com.addonshareware.eventful.service;

import com.addonshareware.eventful.model.Registration;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class ConfirmationEmailService {
    private final ObjectProvider<JavaMailSender> mailSender;
    @Value("${app.mail-from:events@example.com}") private String from;
    @Value("${app.base-url:http://localhost:8080}") private String baseUrl;
    @Value("${spring.mail.host:}") private String smtpHost;
    public ConfirmationEmailService(ObjectProvider<JavaMailSender> mailSender) { this.mailSender=mailSender; }
    public void send(Registration registration) {
        try {
            JavaMailSender sender=mailSender.getIfAvailable();
            if (sender==null||smtpHost.isBlank()) { System.out.printf("[email preview] to=%s registration=%s event=%s%n",registration.attendeeEmail,registration.code,registration.event.name); return; }
            SimpleMailMessage message=new SimpleMailMessage(); message.setFrom(from); message.setTo(registration.attendeeEmail);
            message.setSubject("Registration confirmed: "+registration.event.name);
            message.setText("You are registered for "+registration.event.name+" on "+registration.event.eventDate+".\nRegistration ID: "+registration.code+"\nEvent page: "+baseUrl+"/event/"+registration.event.slug);
            sender.send(message);
        } catch (Exception ex) { System.err.println("Confirmation email could not be sent: "+ex.getMessage()); }
    }
}
