package com.elio.ingestion.pipeline;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Slf4j
public class QdrantStoreService {

    private final WebClient webClient;
    private final String collection;

    private static final int VECTOR_SIZE = 1536;

    public QdrantStoreService(
            @Value("${qdrant.host}") String host,
            @Value("${qdrant.port}") int port,
            @Value("${qdrant.collection}") String collection) {
        this.collection = collection;
        this.webClient = WebClient.builder()
                .baseUrl("http://" + host + ":" + port)
                .build();
    }

    @PostConstruct
    public void ensureCollection() {
        try {
            Map<String, Object> body = Map.of(
                    "vectors", Map.of(
                            "size", VECTOR_SIZE,
                            "distance", "Cosine"
                    )
            );

            webClient.put()
                    .uri("/collections/" + collection)
                    .bodyValue(body)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, response -> Mono.empty())
                    .bodyToMono(Void.class)
                    .block();

            log.info("Qdrant collection '{}' ready", collection);
        } catch (Exception e) {
            log.warn("Could not ensure Qdrant collection (Qdrant may not be running yet): {}", e.getMessage());
        }
    }

    public String upsertChunk(String userId, String documentId, String subject, String sender,
                               String receivedAt, String chunkText, List<Float> vector) {
        String pointId = UUID.randomUUID().toString();
        String excerpt = chunkText.length() > 500 ? chunkText.substring(0, 500) : chunkText;

        Map<String, Object> point = Map.of(
                "id", pointId,
                "vector", vector,
                "payload", Map.of(
                        "user_id", userId,
                        "document_id", documentId,
                        "source", "gmail",
                        "subject", subject != null ? subject : "",
                        "sender", sender != null ? sender : "",
                        "received_at", receivedAt != null ? receivedAt : "",
                        "chunk_text", chunkText,
                        "excerpt", excerpt
                )
        );

        webClient.put()
                .uri("/collections/" + collection + "/points")
                .bodyValue(Map.of("points", List.of(point)))
                .retrieve()
                .bodyToMono(Void.class)
                .block();

        return pointId;
    }
}
