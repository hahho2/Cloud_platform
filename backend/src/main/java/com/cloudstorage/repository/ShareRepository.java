package com.cloudstorage.repository;

import com.cloudstorage.model.Share;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ShareRepository extends JpaRepository<Share, UUID> {
    
    List<Share> findBySharedWithId(UUID sharedWithId);
    
    List<Share> findByFileId(UUID fileId);
    
    List<Share> findByFolderId(UUID folderId);
    
    Optional<Share> findByFileIdAndSharedWithId(UUID fileId, UUID sharedWithId);
    
    Optional<Share> findByFolderIdAndSharedWithId(UUID folderId, UUID sharedWithId);
    
    void deleteByFileIdAndSharedWithId(UUID fileId, UUID sharedWithId);
    
    void deleteByFolderIdAndSharedWithId(UUID folderId, UUID sharedWithId);
    
    boolean existsByFileIdAndSharedWithId(UUID fileId, UUID sharedWithId);
    
    boolean existsByFolderIdAndSharedWithId(UUID folderId, UUID sharedWithId);
}
