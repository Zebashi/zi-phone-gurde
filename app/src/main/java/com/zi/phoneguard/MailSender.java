package com.zi.phoneguard;
import android.util.Base64;
import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

// Sends email through Gmail SMTP directly, with no external mail library.
public class MailSender {
    public static void send(String email, String appPassword, int attempts, File... photos) throws Exception {
        String boundary = "----ZiPhoneGuard" + System.currentTimeMillis();
        try (Socket plain = new Socket("smtp.gmail.com", 587)) {
            plain.setSoTimeout(30000);
            BufferedReader in = reader(plain);
            BufferedWriter out = writer(plain);
            expect(in, 220);
            cmd(out, in, "EHLO localhost", 250);
            cmd(out, in, "STARTTLS", 220);
            SSLSocketFactory factory = (SSLSocketFactory) SSLSocketFactory.getDefault();
            try (SSLSocket ssl = (SSLSocket) factory.createSocket(plain, "smtp.gmail.com", 587, true)) {
                ssl.setSoTimeout(30000);
                ssl.startHandshake();
                BufferedReader sin = reader(ssl);
                BufferedWriter sout = writer(ssl);
                cmd(sout, sin, "EHLO localhost", 250);
                cmd(sout, sin, "AUTH LOGIN", 334);
                cmd(sout, sin, b64(email), 334);
                cmd(sout, sin, b64(appPassword), 235);
                cmd(sout, sin, "MAIL FROM:<" + email + ">", 250);
                cmd(sout, sin, "RCPT TO:<" + email + ">", 250);
                cmd(sout, sin, "DATA", 354);
                StringBuilder msg = new StringBuilder();
                msg.append("From: ").append(email).append("\r\n");
                msg.append("To: ").append(email).append("\r\n");
                msg.append("Subject: Zi Phone Guard: wrong unlock attempt (").append(attempts).append(")\r\n");
                msg.append("MIME-Version: 1.0\r\n");
                msg.append("Content-Type: multipart/mixed; boundary=\"").append(boundary).append("\"\r\n\r\n");
                msg.append("--").append(boundary).append("\r\n");
                msg.append("Content-Type: text/plain; charset=UTF-8\r\n\r\n");
                msg.append("Someone tried to unlock your phone with a wrong PIN/password ")
                   .append(attempts).append(" times. Front and back camera photos are attached.\r\n");
                msg.append("Time: ").append(new java.util.Date()).append("\r\n");
                for (File photo : photos) {
                    if (photo != null && photo.exists()) {
                        msg.append("--").append(boundary).append("\r\n");
                        msg.append("Content-Type: image/jpeg; name=\"").append(photo.getName()).append("\"\r\n");
                        msg.append("Content-Transfer-Encoding: base64\r\n");
                        msg.append("Content-Disposition: attachment; filename=\"").append(photo.getName()).append("\"\r\n\r\n");
                        msg.append(wrap(Base64.encodeToString(Files.readAllBytes(photo.toPath()), Base64.NO_WRAP))).append("\r\n");
                    }
                }
                msg.append("--").append(boundary).append("--\r\n");
                sout.write(msg.toString());
                sout.write(".\r\n");
                sout.flush();
                expect(sin, 250);
                cmd(sout, sin, "QUIT", 221);
            }
        }
    }
    private static BufferedReader reader(Socket s) throws IOException {
        return new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
    }
    private static BufferedWriter writer(Socket s) throws IOException {
        return new BufferedWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8));
    }
    private static String b64(String s) {
        return Base64.encodeToString(s.getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);
    }
    private static String wrap(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i += 76) {
            if (i > 0) sb.append("\r\n");
            sb.append(s, i, Math.min(i + 76, s.length()));
        }
        return sb.toString();
    }
    private static void cmd(BufferedWriter out, BufferedReader in, String command, int code) throws IOException {
        out.write(command + "\r\n");
        out.flush();
        expect(in, code);
    }
    private static void expect(BufferedReader in, int code) throws IOException {
        String line;
        StringBuilder resp = new StringBuilder();
        while ((line = in.readLine()) != null) {
            resp.append(line).append('\n');
            if (line.length() >= 4 && line.charAt(3) == ' ') break;
            if (line.length() == 3) break;
        }
        String r = resp.toString().trim();
        if (!r.startsWith(String.valueOf(code))) throw new IOException("SMTP error: " + r);
    }
}
