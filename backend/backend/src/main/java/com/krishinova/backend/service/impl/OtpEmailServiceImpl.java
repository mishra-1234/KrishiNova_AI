package com.krishinova.backend.service.impl;

import com.krishinova.backend.exception.ServiceUnavailableException;
import com.krishinova.backend.service.OtpEmailService;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.nio.charset.StandardCharsets;

/**
 * Sends password-reset OTP emails over Gmail SMTP without logging OTPs or credentials.
 */
@Service
public class OtpEmailServiceImpl implements OtpEmailService {

    private static final Logger log = LoggerFactory.getLogger(OtpEmailServiceImpl.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final String mailUsername;
    private final String mailPassword;

    public OtpEmailServiceImpl(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${spring.mail.username:}") String mailUsername,
            @Value("${spring.mail.password:}") String mailPassword) {
        this.mailSenderProvider = mailSenderProvider;
        this.mailUsername = mailUsername == null ? "" : mailUsername.trim();
        this.mailPassword = mailPassword == null ? "" : mailPassword.trim();
    }

    @Override
    public void sendPasswordResetOtp(String recipientEmail, String recipientName, String otp) {
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null || mailUsername.isBlank() || mailPassword.isBlank()) {
            throw new ServiceUnavailableException(
                    "Email service is not configured. Please set MAIL_USERNAME and MAIL_PASSWORD environment variables.");
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(mailUsername);
            helper.setTo(recipientEmail);
            helper.setSubject("KrishiNova AI - Password Reset OTP");
            helper.setText(buildHtmlBody(recipientName, otp), true);

            mailSender.send(message);
            log.info("Dispatched password reset OTP email to recipient={}", recipientEmail);
        } catch (MessagingException | MailException ex) {
            log.error("Failed to send password reset email via SMTP for recipient={}: {}",
                    recipientEmail, ex.getMessage());
            throw new ServiceUnavailableException("Unable to send verification email at this time. Please try again shortly.");
        }
    }

    private String buildHtmlBody(String recipientName, String otp) {
        String safeName = (recipientName == null || recipientName.isBlank())
                ? "Farmer"
                : HtmlUtils.htmlEscape(recipientName.trim());
        String safeOtp = HtmlUtils.htmlEscape(otp);

        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8" />
                  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                  <title>KrishiNova AI Password Reset</title>
                </head>
                <body style="margin:0;padding:24px;background-color:#E8DCC4;font-family:Arial,Helvetica,sans-serif;color:#373B32;">
                  <table role="presentation" cellpadding="0" cellspacing="0" width="100%%" style="max-width:560px;margin:0 auto;background-color:#F2E9D6;border:1px solid #C5AE82;border-radius:16px;overflow:hidden;">
                    <tr>
                      <td style="background-color:#164E4A;padding:24px 28px;color:#FAF4E8;">
                        <p style="margin:0;font-size:11px;letter-spacing:1.4px;text-transform:uppercase;color:#D8C39A;font-weight:bold;">
                          KrishiNova AI
                        </p>
                        <h1 style="margin:6px 0 0 0;font-size:22px;line-height:1.3;color:#FAF4E8;">
                          Password Reset Verification Code
                        </h1>
                        <p style="margin:4px 0 0 0;font-size:12px;color:#E8DCC4;">
                          Grow Smarter. Harvest Better.
                        </p>
                      </td>
                    </tr>
                    <tr>
                      <td style="padding:26px 28px;">
                        <p style="margin:0 0 14px 0;font-size:15px;line-height:1.5;color:#164E4A;">
                          Namaste <strong>%s</strong>,
                        </p>
                        <p style="margin:0 0 18px 0;font-size:14px;line-height:1.6;color:#373B32;">
                          We received a request to reset the password for your KrishiNova AI account. Enter the 6-digit One-Time Password (OTP) below to verify your identity:
                        </p>
                        <div style="margin:20px 0;padding:18px;background-color:#E8DCC4;border:2px dashed #C47752;border-radius:12px;text-align:center;">
                          <span style="display:inline-block;font-size:32px;font-weight:bold;letter-spacing:8px;color:#164E4A;font-family:'Courier New',Courier,monospace;">
                            %s
                          </span>
                        </div>
                        <div style="margin:18px 0;padding:12px 14px;background-color:#FFF7E8;border-left:4px solid #C47752;border-radius:6px;font-size:13px;line-height:1.5;color:#373B32;">
                          <strong>Expiry Notice:</strong> This OTP is valid for <strong>5 minutes</strong> and allows up to 5 verification attempts.
                        </div>
                        <p style="margin:16px 0 0 0;font-size:12px;line-height:1.6;color:#657C52;">
                          <strong>Security Warning:</strong> Never share this OTP with anyone, including anyone claiming to represent KrishiNova AI support. If you did not request a password reset, please ignore this email and ensure your account remains secure.
                        </p>
                      </td>
                    </tr>
                    <tr>
                      <td style="padding:14px 28px;background-color:#D8C39A;font-size:11px;color:#373B32;text-align:center;">
                        Sent by KrishiNova AI Account Security
                      </td>
                    </tr>
                  </table>
                </body>
                </html>
                """.formatted(safeName, safeOtp);
    }
}
