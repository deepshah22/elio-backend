package com.elio.ingestion.pipeline;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class ChunkingService {

    private static final int DEFAULT_CHUNK_WORDS = 500;
    private static final int DEFAULT_OVERLAP_WORDS = 50;

    public List<String> chunk(String text) {
        return chunk(text, DEFAULT_CHUNK_WORDS, DEFAULT_OVERLAP_WORDS);
    }

    public List<String> chunk(String text, int chunkSize, int overlap) {
        if (text == null || text.isBlank()) {
            return List.of();
        }

        String[] words = text.trim().split("\\s+");
        List<String> chunks = new ArrayList<>();

        int start = 0;
        while (start < words.length) {
            int end = Math.min(start + chunkSize, words.length);
            String chunk = String.join(" ", java.util.Arrays.copyOfRange(words, start, end));
            chunks.add(chunk);

            if (end == words.length) break;
            start = end - overlap;
        }

        return chunks;
    }
}
