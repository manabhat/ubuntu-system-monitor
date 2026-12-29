
package com.monitor;

import java.util.Properties;

import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

public class GmailReportSender {

    public static void sendReport(
            String recipient,
            String reportUrl
    ) throws Exception {

        String username = System.getenv("GMAIL_USERNAME");
        String appPassword = System.getenv("GMAIL_APP_PASSWORD");

        if (username == null || username.isBlank()
                || appPassword == null || appPassword.isBlank()) {

            throw new IllegalStateException(
                    "Gmail credentials are not configured."
            );
        }

        final String gmailUsername = username.trim();
        final String gmailPassword =
                appPassword.replaceAll("\\s", "");

        Properties properties = new Properties();

        properties.put("mail.smtp.host", "smtp.gmail.com");
        properties.put("mail.smtp.port", "465");
        properties.put("mail.smtp.auth", "true");
        properties.put("mail.smtp.ssl.enable", "true");
        properties.put("mail.smtp.ssl.trust", "smtp.gmail.com");

        Session session = Session.getInstance(
                properties,
                new Authenticator() {

                    @Override
                    protected PasswordAuthentication
                    getPasswordAuthentication() {

                        return new PasswordAuthentication(
                                gmailUsername,
                                gmailPassword
                        );
                    }
                }
        );

        Message message = new MimeMessage(session);

        message.setFrom(
                new InternetAddress(gmailUsername)
        );

        message.setRecipients(
                Message.RecipientType.TO,
                InternetAddress.parse(recipient)
        );

        message.setSubject(
                "Ubuntu System Monitor - System Health Report"
        );

        String emailBody = """
                Hello,

                Your Ubuntu System Monitor HTML report has been generated.

                You can view your report using the link below:

                %s

                Regards,
                Ubuntu System Monitor
                """.formatted(reportUrl);

        message.setText(emailBody);

        Transport.send(message);
    }
}
