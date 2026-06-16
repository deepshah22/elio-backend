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
@RequestMapping("/ingest")
@RequiredArgsConstructor
public class IngestController {

    private final UserService userService;

    @Qualifier("ingestionWebClient")
    private final WebClient ingestionWebClient;

    @PostMapping("/gmail")
    public Map<String, Object> ingestGmail(@AuthenticationPrincipal OAuth2User principal) {
        User user = userService.findByEmail(principal.getAttribute("email"));

        ingestionWebClient.post()
                .uri("/internal/ingest")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of(
                        "userId", user.getId().toString(),
                        "accessToken", user.getGoogleAccessToken()
                ))
                .retrieve()
                .bodyToMono(Void.class)
                .subscribe();

        return Map.of("status", "started", "message", "Gmail ingestion started in background");
    }

    @GetMapping("/status")
    public Map<String, Object> status(@AuthenticationPrincipal OAuth2User principal) {
        User user = userService.findByEmail(principal.getAttribute("email"));

        return ingestionWebClient.get()
                .uri("/internal/status?userId=" + user.getId())
                .retrieve()
                .bodyToMono(Map.class)
                .block();
    }
}
