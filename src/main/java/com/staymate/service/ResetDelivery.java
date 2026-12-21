package com.staymate.service;

import jakarta.mail.*;
import jakarta.mail.internet.*;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Properties;
import java.util.logging.Logger;

public final class ResetDelivery {
    public static String mode() {
        String value = System.getenv("STAYMATE_MAIL_MODE");
        if ("local".equals(value)) return "local";
        if ("smtp".equals(value)) {
            for (String key : new String[]{"HOST","USER","PASSWORD","FROM"}) {
                String setting = System.getenv("STAYMATE_SMTP_" + key);
                if (setting == null || setting.isBlank()) return "off";
            }
            return "smtp";
        }
        return "off";
    }

    public static void send(String email, String token) {
        String body = "Enter this code on the StayMate reset page within 15 minutes.\n\n"
                + token + "\n\nIgnore this message if you did not request a password change.";
        try {
            if (mode().equals("local")) {
                Path folder = Path.of(System.getProperty("user.home"), ".staymate", "outbox");
                Files.createDirectories(folder);
                if (Files.getFileStore(folder).supportsFileAttributeView("posix"))
                    Files.setPosixFilePermissions(folder, PosixFilePermissions.fromString("rwx------"));
                Path message = Files.createTempFile(folder,"reset-",".txt");
                Files.writeString(message,"To: " + email + "\n" + body);
            } else if (mode().equals("smtp")) {
                var p = new Properties();
                p.setProperty("mail.smtp.host",System.getenv("STAYMATE_SMTP_HOST"));
                p.setProperty("mail.smtp.port","587");
                for (String key : new String[]{"auth","starttls.enable","starttls.required","ssl.checkserveridentity"})
                    p.setProperty("mail.smtp."+key,"true");
                for (String key : new String[]{"connectiontimeout","timeout","writetimeout"})
                    p.setProperty("mail.smtp."+key,"8000");
                MimeMessage mail = new MimeMessage(Session.getInstance(p));
                mail.setFrom(new InternetAddress(System.getenv("STAYMATE_SMTP_FROM"),true));
                mail.setRecipient(Message.RecipientType.TO,new InternetAddress(email,true));
                mail.setSubject("StayMate password reset");
                mail.setText(body,"UTF-8");
                Transport.send(mail,System.getenv("STAYMATE_SMTP_USER"),System.getenv("STAYMATE_SMTP_PASSWORD"));
            }
        } catch (Exception e) {
            Logger.getLogger("StayMate").warning("Reset delivery failed. Check mail configuration and permissions.");
        }
    }
}
