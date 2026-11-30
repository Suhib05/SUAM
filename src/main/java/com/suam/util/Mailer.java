package com.suam.util;

import com.suam.config.AppConfig;
import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

import java.util.Date;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Sends account emails (password reset, approval, new-request notices).
 *
 * <ul>
 *   <li><b>SMTP configured</b> (SUAM_SMTP_HOST …): sends a real email over STARTTLS.</li>
 *   <li><b>Not configured</b> (local development): prints the email, including its link, to the
 *       server console so the flow can be tested without a mail server. Never use this mode in
 *       production — anyone who can read the logs could use the link.</li>
 * </ul>
 * Mail goes out on a background thread, so a request takes the same time whether or not an
 * email was sent (this keeps "forgot password" from revealing which emails have accounts).
 */
public final class Mailer {

    private static final Logger LOG = Logger.getLogger(Mailer.class.getName());
    private static final ExecutorService POOL = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "suam-mailer");
        t.setDaemon(true);
        return t;
    });

    private final AppConfig config;

    public Mailer(AppConfig config) {
        this.config = config;
    }

    public void send(String to, String subject, String body) {
        POOL.submit(() -> deliver(to, subject, body));
    }

    private void deliver(String to, String subject, String body) {
        if (!config.mailConfigured()) {
            String line = "=".repeat(72);
            System.out.println("\n" + line
                    + "\n SUAM DEV MAIL (no SMTP configured — this email was NOT sent)"
                    + "\n To:      " + to
                    + "\n Subject: " + subject
                    + "\n" + line + "\n" + body + "\n" + line + "\n");
            return;
        }
        try {
            Properties props = new Properties();
            props.put("mail.smtp.host", config.smtpHost());
            props.put("mail.smtp.port", String.valueOf(config.smtpPort()));
            props.put("mail.smtp.auth", String.valueOf(config.smtpUser() != null));
            props.put("mail.smtp.starttls.enable", String.valueOf(config.smtpTls()));
            props.put("mail.smtp.starttls.required", String.valueOf(config.smtpTls()));
            props.put("mail.smtp.connectiontimeout", "10000");
            props.put("mail.smtp.timeout", "10000");
            props.put("mail.smtp.writetimeout", "10000");

            Session session = config.smtpUser() == null ? Session.getInstance(props) : Session.getInstance(props,
                    new Authenticator() {
                        @Override
                        protected PasswordAuthentication getPasswordAuthentication() {
                            return new PasswordAuthentication(config.smtpUser(), config.smtpPassword());
                        }
                    });

            MimeMessage msg = new MimeMessage(session);
            msg.setFrom(new InternetAddress(config.mailFrom()));
            msg.setRecipient(Message.RecipientType.TO, new InternetAddress(to));
            msg.setSubject(subject, "UTF-8");
            msg.setText(body, "UTF-8");
            msg.setSentDate(new Date());
            Transport.send(msg);
        } catch (MessagingException | RuntimeException e) {
            // Log the failure, never the message body (it may contain a reset link).
            LOG.log(Level.SEVERE, "Could not send email \"" + subject + "\": " + e.getClass().getSimpleName(), e);
        }
    }

    public static void shutdown() {
        POOL.shutdown();
        try {
            POOL.awaitTermination(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
