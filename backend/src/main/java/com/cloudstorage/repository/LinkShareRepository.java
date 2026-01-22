package com.cloudstorage.repository;

import com.cloudstorage.model.LinkShare;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface LinkShareRepository extends JpaRepository<LinkShare, UUID> {
    
    Optional<LinkShare> findByToken(String token);
    
    Optional<LinkShare> findByTokenAndExpiresAtAfter(String token, Instant now);
    
    List<LinkShare> findByFileId(UUID fileId);
    
    List<LinkShare> findByFolderId(UUID folderId);
    
    List<LinkShare> findByCreatedById(UUID createdById);
}
