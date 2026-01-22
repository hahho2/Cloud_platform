package com.cloudstorage.repository;

import com.cloudstorage.model.Folder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface FolderRepository extends JpaRepository<Folder, UUID> {
    
    List<Folder> findByOwnerIdAndIsDeleted(UUID ownerId, Boolean isDeleted);
    
    List<Folder> findByParentIdAndIsDeleted(UUID parentId, Boolean isDeleted);
    
    Optional<Folder> findByIdAndOwnerId(UUID id, UUID ownerId);
    
    List<Folder> findByOwnerIdAndParentIdIsNullAndIsDeleted(UUID ownerId, Boolean isDeleted);
    
    List<Folder> findByNameContainingIgnoreCaseAndOwnerIdAndIsDeleted(String name, UUID ownerId, Boolean isDeleted);
    
    List<Folder> findByOwnerIdAndDeletedAtIsNotNull(UUID ownerId);
    
    boolean existsByOwnerIdAndNameAndParentIdAndDeletedAtIsNull(UUID ownerId, String name, UUID parentId);
    
    List<Folder> findByOwnerIdAndParentIdAndDeletedAtIsNull(UUID ownerId, UUID parentId);
    
    List<Folder> findByOwnerIdAndNameContainingIgnoreCaseAndDeletedAtIsNull(UUID ownerId, String query);
}
