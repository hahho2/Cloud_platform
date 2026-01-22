package com.cloudstorage.repository;

import com.cloudstorage.model.File;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface FileRepository extends JpaRepository<File, UUID> {
    
    List<File> findByOwnerIdAndIsDeleted(UUID ownerId, Boolean isDeleted);
    
    List<File> findByFolderIdAndIsDeleted(UUID folderId, Boolean isDeleted);
    
    Optional<File> findByIdAndOwnerId(UUID id, UUID ownerId);
    
    List<File> findByNameContainingIgnoreCaseAndOwnerIdAndIsDeleted(String name, UUID ownerId, Boolean isDeleted);
    
    @Query("SELECT f FROM File f WHERE f.ownerId = :ownerId AND f.isDeleted = :isDeleted AND " +
           "(LOWER(f.name) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(f.mimeType) LIKE LOWER(CONCAT('%', :query, '%')))")
    List<File> searchFiles(@Param("query") String query, @Param("ownerId") UUID ownerId, @Param("isDeleted") Boolean isDeleted);
    
    List<File> findByOwnerIdAndDeletedAtIsNotNull(UUID ownerId);
    
    List<File> findByOwnerIdAndNameContainingIgnoreCaseAndDeletedAtIsNull(UUID ownerId, String query);
    
    List<File> findByFolderIdAndDeletedAtIsNull(UUID folderId);
}
