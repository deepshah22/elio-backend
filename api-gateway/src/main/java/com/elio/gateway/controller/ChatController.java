package com.elio.gateway.controller;

import com.elio.gateway.model.User;
import com.elio.gateway.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Map;

@RestController
@RequiredArgsConstructor
public class ChatController {

    private final UserService userService;

    @Qualifier("ragWebClient")
    private final WebClient ragWebClient;

    @PostMapping("/chat")
    public Map<String, Object> chat(
            @AuthenticationPrincipal OAuth2User principal,
            @RequestBody Map<String, String> body) {

        User user = userService.findByEmail(principal.getAttribute("email"));
        String query = body.get("query");

        return ragWebClient.post()
                .uri("/internal/ask")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("userId", user.getId().toString(), "query", query))
                .retrieve()
                .bodyToMono(Map.class)
                .block();
    }
}
