package com.zi.phoneguard;
import java.io.File;
import java.util.Properties;
import javax.activation.DataHandler;
import javax.activation.FileDataSource;
import javax.mail.*;
import javax.mail.internet.*;
public class MailSender {
    public static void send(String email, String appPassword, int attempts, File... photos) throws Exception {
        Properties p = new Properties();
        p.put("mail.smtp.host", "smtp.gmail.com");
        p.put("mail.smtp.port", "587");
        p.put("mail.smtp.auth", "true");
        p.put("mail.smtp.starttls.enable", "true");
        Session session = Session.getInstance(p, new Authenticator() {
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(email, appPassword);
            }
        });
        MimeMessage msg = new MimeMessage(session);
        msg.setFrom(new InternetAddress(email));
        msg.setRecipients(Message.RecipientType.TO, InternetAddress.parse(email));
        msg.setSubject("Zi Phone Guard: wrong unlock attempt (" + attempts + ")");
        MimeMultipart mp = new MimeMultipart();
        MimeBodyPart text = new MimeBodyPart();
        text.setText("Someone tried to unlock your phone with a wrong PIN/password " + attempts +
            " times. Front and back camera photos are attached.\nTime: " + new java.util.Date());
        mp.addBodyPart(text);
        for (File f : photos) {
            if (f != null && f.exists()) {
                MimeBodyPart part = new MimeBodyPart();
                part.setDataHandler(new DataHandler(new FileDataSource(f)));
                part.setFileName(f.getName());
                mp.addBodyPart(part);
            }
        }
        msg.setContent(mp);
        Transport.send(msg);
    }
}
