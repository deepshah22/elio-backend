package com.elio.rag.controller;

import com.elio.rag.dto.AskRequest;
import com.elio.rag.dto.AskResponse;
import com.elio.rag.dto.ChunkResult;
import com.elio.rag.service.EmbeddingService;
import com.elio.rag.service.LlmService;
import com.elio.rag.service.QdrantSearchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/internal")
@RequiredArgsConstructor
@Slf4j
public class RagController {

    private final EmbeddingService embeddingService;
    private final QdrantSearchService qdrantSearchService;
    private final LlmService llmService;

    @PostMapping("/ask")
    public AskResponse ask(@RequestBody AskRequest request) {
        log.info("RAG query for user={}: {}", request.getUserId(), request.getQuery());

        List<Float> queryVector = embeddingService.embed(request.getQuery());
        List<ChunkResult> context = qdrantSearchService.search(request.getUserId(), queryVector);

        log.info("Retrieved {} chunks from Qdrant", context.size());

        return llmService.ask(request.getQuery(), context);
    }
}
