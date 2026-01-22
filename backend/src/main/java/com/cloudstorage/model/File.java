package com.cloudstorage.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "files")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class File {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(columnDefinition = "CHAR(36)")
    private UUID id;
    
    @Column(nullable = false)
    private String name;
    
    @Column(name = "s3_key", nullable = false, length = 1024)
    private String s3Key;
    
    @Column(name = "size_bytes", nullable = false)
    private Long sizeBytes;
    
    @Column(name = "mime_type")
    private String mimeType;
    
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "folder_id", columnDefinition = "CHAR(36)")
    private UUID folderId;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "folder_id", insertable = false, updatable = false)
    private Folder folder;
    
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "owner_id", nullable = false, columnDefinition = "CHAR(36)")
    private UUID ownerId;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", insertable = false, updatable = false)
    private User owner;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "upload_status")
    @lombok.Builder.Default
    private UploadStatus uploadStatus = UploadStatus.INITIATED;
    
    @Column(name = "is_deleted")
    @lombok.Builder.Default
    private Boolean isDeleted = false;
    
    @Column(name = "deleted_at")
    private Instant deletedAt;
    
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    
    @UpdateTimestamp
    @Column(name = "updated_at")
    private Instant updatedAt;
    
    public enum UploadStatus {
        INITIATED, COMPLETED, FAILED
    }
}
