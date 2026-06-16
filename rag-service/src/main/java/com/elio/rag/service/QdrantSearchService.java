package com.elio.rag.service;

import com.elio.rag.dto.ChunkResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class QdrantSearchService {

    private final WebClient webClient;
    private final String collection;
    private final int topK;

    public QdrantSearchService(
            @Value("${qdrant.host}") String host,
            @Value("${qdrant.port}") int port,
            @Value("${qdrant.collection}") String collection,
            @Value("${qdrant.top-k}") int topK) {
        this.collection = collection;
        this.topK = topK;
        this.webClient = WebClient.builder()
                .baseUrl("http://" + host + ":" + port)
                .build();
    }

    @SuppressWarnings("unchecked")
    public List<ChunkResult> search(String userId, List<Float> queryVector) {
        Map<String, Object> requestBody = Map.of(
                "vector", queryVector,
                "limit", topK,
                "filter", Map.of(
                        "must", List.of(
                                Map.of("key", "user_id", "match", Map.of("value", userId))
                        )
                ),
                "with_payload", true
        );

        Map<String, Object> response = webClient.post()
                .uri("/collections/" + collection + "/points/search")
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(Map.class)
                .block();

        List<Map<String, Object>> results = (List<Map<String, Object>>) response.get("result");
        List<ChunkResult> chunks = new ArrayList<>();

        if (results != null) {
            for (Map<String, Object> point : results) {
                Map<String, Object> payload = (Map<String, Object>) point.get("payload");
                double score = ((Number) point.get("score")).doubleValue();

                String chunkText = (String) payload.getOrDefault("chunk_text", "");
                String excerpt = chunkText.length() > 300 ? chunkText.substring(0, 300) + "..." : chunkText;

                chunks.add(ChunkResult.builder()
                        .chunkId(String.valueOf(point.get("id")))
                        .documentId((String) payload.getOrDefault("document_id", ""))
                        .subject((String) payload.getOrDefault("subject", "No Subject"))
                        .sender((String) payload.getOrDefault("sender", "Unknown"))
                        .receivedAt((String) payload.getOrDefault("received_at", ""))
                        .excerpt(excerpt)
                        .score(score)
                        .build());
            }
        }

        return chunks;
    }
}
