package com.elio.rag.service;

import com.elio.rag.dto.AskResponse;
import com.elio.rag.dto.ChunkResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Slf4j
public class LlmService {

    private final WebClient webClient;
    private final String model;

    private static final String SYSTEM_PROMPT = """
            You are Elio, a personal knowledge assistant. Your job is to help users rediscover \
            and understand information from their own emails and documents.

            Answer the user's question using ONLY the email context provided below. \
            For each piece of information you use, cite the email's subject and sender in parentheses.

            If the context does not contain relevant information, say so honestly — \
            do not make up information.

            Be concise, helpful, and warm in tone.
            """;

    public LlmService(
            @Value("${openai.api-key}") String apiKey,
            @Value("${openai.chat-model}") String model,
            @Value("${openai.base-url}") String baseUrl) {
        this.model = model;
        this.webClient = WebClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("Authorization", "Bearer " + apiKey)
                .defaultHeader("Content-Type", "application/json")
                .build();
    }

    @SuppressWarnings("unchecked")
    public AskResponse ask(String query, List<ChunkResult> context) {
        String contextBlock = buildContextBlock(context);
        String userMessage = contextBlock + "\n\nQuestion: " + query;

        Map<String, Object> requestBody = Map.of(
                "model", model,
                "messages", List.of(
                        Map.of("role", "system", "content", SYSTEM_PROMPT),
                        Map.of("role", "user", "content", userMessage)
                ),
                "temperature", 0.3
        );

        Map<String, Object> response = webClient.post()
                .uri("/chat/completions")
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(Map.class)
                .block();

        List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");
        Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
        String answer = (String) message.get("content");

        List<AskResponse.SourceDto> sources = context.stream()
                .map(chunk -> AskResponse.SourceDto.builder()
                        .subject(chunk.getSubject())
                        .sender(chunk.getSender())
                        .date(chunk.getReceivedAt())
                        .excerpt(chunk.getExcerpt())
                        .score(chunk.getScore())
                        .build())
                .collect(Collectors.toList());

        return AskResponse.builder()
                .answer(answer)
                .sources(sources)
                .build();
    }

    private String buildContextBlock(List<ChunkResult> chunks) {
        if (chunks.isEmpty()) {
            return "No relevant emails found in context.";
        }

        StringBuilder sb = new StringBuilder("Email context:\n\n");
        for (int i = 0; i < chunks.size(); i++) {
            ChunkResult chunk = chunks.get(i);
            sb.append(String.format("[%d] Subject: %s\n", i + 1, chunk.getSubject()));
            sb.append(String.format("    From: %s\n", chunk.getSender()));
            sb.append(String.format("    Date: %s\n", chunk.getReceivedAt()));
            sb.append(String.format("    Content: %s\n\n", chunk.getExcerpt()));
        }
        return sb.toString();
    }
}
