package com.elio.ingestion.repository;

import com.elio.ingestion.model.Chunk;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ChunkRepository extends JpaRepository<Chunk, UUID> {
    long countByUserId(UUID userId);
}
