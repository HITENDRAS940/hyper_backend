package com.hitendra.turf_booking_backend.service;

import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.extensions.java6.auth.oauth2.AuthorizationCodeInstalledApp;
import com.google.api.client.extensions.jetty.auth.oauth2.LocalServerReceiver;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow;
import com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.util.store.FileDataStoreFactory;
import com.google.api.services.gmail.Gmail;
import com.google.api.services.gmail.model.Message;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Base64;
import java.util.List;
import java.util.Properties;

@Service
@Slf4j
public class GmailService {

    private static final String APPLICATION_NAME = "Hyper Backend";
    private static final JsonFactory JSON_FACTORY = GsonFactory.getDefaultInstance();
    private static final List<String> SCOPES =
            List.of("https://www.googleapis.com/auth/gmail.send");

    private Gmail gmail;

    @PostConstruct
    public void init() throws Exception {
        log.info("Initializing Gmail Service...");

        InputStream in = getClass()
                .getClassLoader()
                .getResourceAsStream("credentials.json");

        if (in == null) {
            log.error("credentials.json not found in resources folder");
            throw new RuntimeException("credentials.json not found. Please add it to src/main/resources/");
        }

        GoogleClientSecrets clientSecrets =
                GoogleClientSecrets.load(JSON_FACTORY, new InputStreamReader(in));

        GoogleAuthorizationCodeFlow flow =
                new GoogleAuthorizationCodeFlow.Builder(
                        GoogleNetHttpTransport.newTrustedTransport(),
                        JSON_FACTORY,
                        clientSecrets,
                        SCOPES)
                        .setDataStoreFactory(
                                new FileDataStoreFactory(new File(".tokens")))
                        .setAccessType("offline")
                        .build();

        // Use port 8080 instead of 8888 to avoid conflicts
        LocalServerReceiver receiver = new LocalServerReceiver.Builder()
                .setHost("localhost")
                .setPort(8080)
                .build();

        Credential credential = new AuthorizationCodeInstalledApp(
                flow,
                receiver
        ).authorize("user");

        gmail = new Gmail.Builder(
                GoogleNetHttpTransport.newTrustedTransport(),
                JSON_FACTORY,
                credential)
                .setApplicationName(APPLICATION_NAME)
                .build();

        log.info("Gmail Service initialized successfully");
    }

    public void sendEmail(String to, String subject, String body) throws Exception {
        log.info("Sending email to: {} with subject: {}", to, subject);

        Properties props = new Properties();
        Session session = Session.getDefaultInstance(props, null);

        MimeMessage email = new MimeMessage(session);
        email.setFrom(new InternetAddress("gethyperindia@gmail.com", "Hyper India"));
        email.addRecipient(jakarta.mail.Message.RecipientType.TO, new InternetAddress(to));
        email.setSubject(subject);
        email.setContent(body, "text/html; charset=utf-8");

        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        email.writeTo(buffer);

        Message message = new Message();
        message.setRaw(
                Base64.getUrlEncoder().encodeToString(buffer.toByteArray())
        );

        gmail.users().messages().send("me", message).execute();

        log.info("Email sent successfully to: {}", to);
    }
}
