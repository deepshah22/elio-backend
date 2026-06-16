package com.elio.rag.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class AskResponse {
    private String answer;
    private List<SourceDto> sources;

    @Data
    @Builder
    public static class SourceDto {
        private String subject;
        private String sender;
        private String date;
        private String excerpt;
        private double score;
    }
}
