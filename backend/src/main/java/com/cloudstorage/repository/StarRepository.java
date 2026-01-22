package com.cloudstorage.repository;

import com.cloudstorage.model.Star;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface StarRepository extends JpaRepository<Star, UUID> {
    
    List<Star> findByUserId(UUID userId);
    
    Optional<Star> findByUserIdAndFileId(UUID userId, UUID fileId);
    
    Optional<Star> findByUserIdAndFolderId(UUID userId, UUID folderId);
    
    void deleteByUserIdAndFileId(UUID userId, UUID fileId);
    
    void deleteByUserIdAndFolderId(UUID userId, UUID folderId);
}
