package com.elio.gateway.service;

import com.elio.gateway.model.User;
import com.elio.gateway.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    @Transactional
    public User upsertUser(String email, String name, String accessToken, String refreshToken) {
        return userRepository.findByEmail(email)
                .map(existing -> {
                    existing.setName(name);
                    existing.setGoogleAccessToken(accessToken);
                    if (refreshToken != null) {
                        existing.setGoogleRefreshToken(refreshToken);
                    }
                    return userRepository.save(existing);
                })
                .orElseGet(() -> userRepository.save(
                        User.builder()
                                .email(email)
                                .name(name)
                                .googleAccessToken(accessToken)
                                .googleRefreshToken(refreshToken)
                                .build()
                ));
    }

    public User findByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found: " + email));
    }
}
