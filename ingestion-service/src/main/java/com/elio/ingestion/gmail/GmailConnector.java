package com.elio.ingestion.gmail;

import com.google.api.client.googleapis.auth.oauth2.GoogleCredential;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.gmail.Gmail;
import com.google.api.services.gmail.model.ListMessagesResponse;
import com.google.api.services.gmail.model.Message;
import com.google.api.services.gmail.model.MessagePart;
import com.google.api.services.gmail.model.MessagePartHeader;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.List;

@Service
@Slf4j
public class GmailConnector {

    @Value("${gmail.max-emails}")
    private int maxEmails;

    public List<EmailData> fetchEmails(String accessToken) {
        try {
            Gmail gmail = buildGmailService(accessToken);
            List<EmailData> emails = new ArrayList<>();

            ListMessagesResponse listResponse = gmail.users().messages()
                    .list("me")
                    .setMaxResults((long) maxEmails)
                    .execute();

            if (listResponse.getMessages() == null) {
                return Collections.emptyList();
            }

            for (com.google.api.services.gmail.model.Message msg : listResponse.getMessages()) {
                try {
                    Message fullMessage = gmail.users().messages()
                            .get("me", msg.getId())
                            .setFormat("full")
                            .execute();

                    EmailData emailData = parseMessage(fullMessage);
                    if (emailData != null) {
                        emails.add(emailData);
                    }
                } catch (Exception e) {
                    log.warn("Failed to fetch message {}: {}", msg.getId(), e.getMessage());
                }
            }

            log.info("Fetched {} emails from Gmail", emails.size());
            return emails;

        } catch (IOException | GeneralSecurityException e) {
            log.error("Failed to connect to Gmail API: {}", e.getMessage());
            throw new RuntimeException("Gmail API error", e);
        }
    }

    private Gmail buildGmailService(String accessToken) throws GeneralSecurityException, IOException {
        GoogleCredential credential = new GoogleCredential().setAccessToken(accessToken);
        return new Gmail.Builder(
                GoogleNetHttpTransport.newTrustedTransport(),
                GsonFactory.getDefaultInstance(),
                credential
        ).setApplicationName("Elio").build();
    }

    private EmailData parseMessage(Message message) {
        if (message.getPayload() == null) return null;

        String subject = "";
        String sender = "";
        LocalDateTime receivedAt = LocalDateTime.now();

        List<MessagePartHeader> headers = message.getPayload().getHeaders();
        if (headers != null) {
            for (MessagePartHeader header : headers) {
                switch (header.getName()) {
                    case "Subject" -> subject = header.getValue();
                    case "From" -> sender = header.getValue();
                    case "Date" -> {
                        try {
                            long internalDate = message.getInternalDate() != null
                                    ? message.getInternalDate()
                                    : System.currentTimeMillis();
                            receivedAt = LocalDateTime.ofInstant(
                                    Instant.ofEpochMilli(internalDate), ZoneOffset.UTC);
                        } catch (Exception ignored) {}
                    }
                }
            }
        }

        String bodyText = extractPlainText(message.getPayload());
        if (bodyText == null || bodyText.isBlank()) return null;

        return new EmailData(message.getId(), subject, sender, receivedAt, bodyText);
    }

    private String extractPlainText(MessagePart part) {
        if (part == null) return null;

        if ("text/plain".equals(part.getMimeType()) && part.getBody() != null
                && part.getBody().getData() != null) {
            byte[] decoded = Base64.getUrlDecoder().decode(part.getBody().getData());
            return new String(decoded, StandardCharsets.UTF_8);
        }

        if (part.getParts() != null) {
            for (MessagePart child : part.getParts()) {
                String text = extractPlainText(child);
                if (text != null && !text.isBlank()) {
                    return text;
                }
            }
        }

        return null;
    }

    public record EmailData(
            String messageId,
            String subject,
            String sender,
            LocalDateTime receivedAt,
            String bodyText
    ) {}
}
