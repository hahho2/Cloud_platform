package com.cloudstorage.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "shares")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Share {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(columnDefinition = "CHAR(36)")
    private UUID id;
    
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
    @Column(name = "shared_by_id", nullable = false, columnDefinition = "CHAR(36)")
    private UUID sharedById;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shared_by_id", insertable = false, updatable = false)
    private User sharedBy;
    
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "shared_with_id", nullable = false, columnDefinition = "CHAR(36)")
    private UUID sharedWithId;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shared_with_id", insertable = false, updatable = false)
    private User sharedWith;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Permission permission;
    
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    
    public enum Permission {
        OWNER, EDITOR, VIEWER
    }
}
