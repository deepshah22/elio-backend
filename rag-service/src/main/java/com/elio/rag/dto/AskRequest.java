package com.elio.rag.dto;

import lombok.Data;

@Data
public class AskRequest {
    private String userId;
    private String query;
}
