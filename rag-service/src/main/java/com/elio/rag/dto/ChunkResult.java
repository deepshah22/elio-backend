package com.elio.rag.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ChunkResult {
    private String chunkId;
    private String documentId;
    private String subject;
    private String sender;
    private String receivedAt;
    private String excerpt;
    private double score;
}
