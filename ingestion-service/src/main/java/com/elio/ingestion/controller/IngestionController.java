package com.elio.ingestion.controller;

import com.elio.ingestion.pipeline.IngestionPipeline;
import com.elio.ingestion.repository.ChunkRepository;
import com.elio.ingestion.repository.DocumentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/internal")
@RequiredArgsConstructor
@Slf4j
public class IngestionController {

    private final IngestionPipeline ingestionPipeline;
    private final DocumentRepository documentRepository;
    private final ChunkRepository chunkRepository;

    @PostMapping("/ingest")
    public Map<String, Object> ingest(@RequestBody Map<String, String> body) {
        String userId = body.get("userId");
        String accessToken = body.get("accessToken");

        ingestionPipeline.ingest(userId, accessToken);

        return Map.of(
                "status", "started",
                "message", "Gmail ingestion started in background for user " + userId
        );
    }

    @GetMapping("/status")
    public Map<String, Object> status(@RequestParam String userId) {
        UUID userUUID = UUID.fromString(userId);
        long documentCount = documentRepository.countByUserId(userUUID);
        long chunkCount = chunkRepository.countByUserId(userUUID);

        return Map.of(
                "userId", userId,
                "documentCount", documentCount,
                "chunkCount", chunkCount
        );
    }
}
