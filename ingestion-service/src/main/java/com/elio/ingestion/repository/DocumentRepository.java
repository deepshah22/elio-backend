package com.elio.ingestion.repository;

import com.elio.ingestion.model.Document;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface DocumentRepository extends JpaRepository<Document, UUID> {
    boolean existsByUserIdAndSourceAndExternalId(UUID userId, String source, String externalId);
    long countByUserId(UUID userId);
}
