package com.cloudstorage.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "link_shares")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LinkShare {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(columnDefinition = "CHAR(36)")
    private UUID id;
    
    @Column(nullable = false, unique = true)
    private String token;
    
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "file_id", columnDefinition = "CHAR(36)")
    private UUID fileId;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "file_id", insertable = false, updatable = false)
    private File file;
    
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "folder_id", columnDefinition = "CHAR(36)")
    private UUID folderId;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "folder_id", insertable = false, updatable = false)
    private Folder folder;
    
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "created_by_id", nullable = false, columnDefinition = "CHAR(36)")
    private UUID createdById;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_id", insertable = false, updatable = false)
    private User createdBy;
    
    @Column(name = "password_hash")
    private String passwordHash;
    
    @Column(name = "expires_at")
    private Instant expiresAt;
    
    @Column(name = "access_count")
    @lombok.Builder.Default
    private Long accessCount = 0L;
    
    @Column(name = "max_access_count")
    private Long maxAccessCount;
    
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
