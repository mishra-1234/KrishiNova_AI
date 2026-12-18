package com.krishinova.backend.service.impl;

import com.krishinova.backend.exception.ServiceUnavailableException;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OtpEmailServiceImplTest {

    @SuppressWarnings("unchecked")
    private ObjectProvider<JavaMailSender> providerOf(JavaMailSender sender) {
        ObjectProvider<JavaMailSender> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(sender);
        return provider;
    }

    @Test
    void sendPasswordResetOtp_buildsBrandedHtmlEmailAndSendsViaMailSender() throws Exception {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        OtpEmailServiceImpl service = new OtpEmailServiceImpl(
                providerOf(mailSender),
                "noreply.krishinova@gmail.com",
                "app-password-placeholder"
        );

        service.sendPasswordResetOtp("farmer@example.com", "Ramesh Naik", "654321");

        verify(mailSender).send(mimeMessage);
        assertEquals("KrishiNova AI - Password Reset OTP", mimeMessage.getSubject());
        assertEquals("noreply.krishinova@gmail.com", mimeMessage.getFrom()[0].toString());
        assertEquals("farmer@example.com", mimeMessage.getAllRecipients()[0].toString());

        String rawContent = extractText(mimeMessage.getContent());
        assertTrue(rawContent.contains("KrishiNova AI"));
        assertTrue(rawContent.contains("654321"));
        assertTrue(rawContent.contains("5 minutes"));
        assertTrue(rawContent.contains("Never share this OTP"));
    }

    @Test
    void sendPasswordResetOtp_throwsServiceUnavailableWhenCredentialsMissing() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        OtpEmailServiceImpl service = new OtpEmailServiceImpl(providerOf(mailSender), "", "");

        assertThrows(ServiceUnavailableException.class,
                () -> service.sendPasswordResetOtp("farmer@example.com", "Ramesh", "123456"));
    }

    private String extractText(Object content) throws Exception {
        if (content instanceof String str) {
            return str;
        }
        if (content instanceof jakarta.mail.Multipart multipart) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < multipart.getCount(); i++) {
                sb.append(extractText(multipart.getBodyPart(i).getContent()));
            }
            return sb.toString();
        }
        return String.valueOf(content);
    }
}
