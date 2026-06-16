package com.elio.ingestion.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UuidGenerator;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "documents")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Document {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private String source;

    @Column(nullable = false)
    private String externalId;

    private String subject;
    private String sender;
    private LocalDateTime receivedAt;

    @Column(columnDefinition = "TEXT")
    private String rawText;

    private LocalDateTime ingestedAt;

    @PrePersist
    void prePersist() {
        ingestedAt = LocalDateTime.now();
    }
}
