package com.telemedicina.MioMed.service;

import com.telemedicina.MioMed.config.VaultManager;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.stereotype.Service;

import java.util.Properties;

@Service
public class EmailService {

    public void sendEmail(String to, String subject, String text) {
        try {
            JavaMailSenderImpl sender = new JavaMailSenderImpl();
            sender.setHost("smtp.gmail.com");
            sender.setPort(587);

            sender.setUsername("miomedsaos@gmail.com");
            sender.setPassword(VaultManager.getInstance().getSecret("data", "Gmail"));

            Properties props = sender.getJavaMailProperties();
            props.put("mail.transport.protocol", "smtp");
            props.put("mail.smtp.auth", "true");
            props.put("mail.smtp.starttls.enable", "true");
            props.put("mail.debug", "true");

            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom("miomedsaos@gmail.com");
            message.setTo(to);
            message.setSubject(subject);
            message.setText(text);

            sender.send(message);
            System.out.println("Email inviata con successo!");

        } catch (Exception e) {
            System.err.println("Errore durante l'invio dell'email: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Invio email fallito", e);
        }
    }
}