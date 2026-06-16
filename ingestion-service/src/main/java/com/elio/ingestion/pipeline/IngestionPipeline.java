package com.elio.ingestion.pipeline;

import com.elio.ingestion.gmail.GmailConnector;
import com.elio.ingestion.model.Chunk;
import com.elio.ingestion.model.Document;
import com.elio.ingestion.repository.ChunkRepository;
import com.elio.ingestion.repository.DocumentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class IngestionPipeline {

    private final GmailConnector gmailConnector;
    private final ChunkingService chunkingService;
    private final EmbeddingService embeddingService;
    private final QdrantStoreService qdrantStoreService;
    private final DocumentRepository documentRepository;
    private final ChunkRepository chunkRepository;

    @Async
    public void ingest(String userId, String accessToken) {
        log.info("Starting Gmail ingestion for user {}", userId);
        UUID userUUID = UUID.fromString(userId);

        List<GmailConnector.EmailData> emails = gmailConnector.fetchEmails(accessToken);
        int newDocs = 0;
        int newChunks = 0;

        for (GmailConnector.EmailData email : emails) {
            if (documentRepository.existsByUserIdAndSourceAndExternalId(userUUID, "gmail", email.messageId())) {
                continue;
            }

            try {
                Document doc = saveDocument(userUUID, email);
                int chunkCount = processChunks(userUUID, doc, email);
                newDocs++;
                newChunks += chunkCount;
            } catch (Exception e) {
                log.warn("Failed to process email {}: {}", email.messageId(), e.getMessage());
            }
        }

        log.info("Ingestion complete for user {}: {} new documents, {} new chunks", userId, newDocs, newChunks);
    }

    @Transactional
    protected Document saveDocument(UUID userId, GmailConnector.EmailData email) {
        Document doc = Document.builder()
                .userId(userId)
                .source("gmail")
                .externalId(email.messageId())
                .subject(email.subject())
                .sender(email.sender())
                .receivedAt(email.receivedAt())
                .rawText(email.bodyText())
                .build();
        return documentRepository.save(doc);
    }

    @Transactional
    protected int processChunks(UUID userId, Document doc, GmailConnector.EmailData email) {
        List<String> chunks = chunkingService.chunk(email.bodyText());
        int count = 0;

        for (int i = 0; i < chunks.size(); i++) {
            String chunkText = chunks.get(i);

            List<Float> vector = embeddingService.embed(chunkText);

            String receivedAtStr = email.receivedAt() != null ? email.receivedAt().toString() : "";
            String pointId = qdrantStoreService.upsertChunk(
                    userId.toString(),
                    doc.getId().toString(),
                    email.subject(),
                    email.sender(),
                    receivedAtStr,
                    chunkText,
                    vector
            );

            Chunk chunk = Chunk.builder()
                    .documentId(doc.getId())
                    .userId(userId)
                    .chunkIndex(i)
                    .chunkText(chunkText)
                    .qdrantPointId(pointId)
                    .build();
            chunkRepository.save(chunk);
            count++;
        }

        return count;
    }
}
