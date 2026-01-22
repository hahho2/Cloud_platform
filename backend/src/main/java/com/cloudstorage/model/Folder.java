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
@Table(name = "folders")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Folder {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(columnDefinition = "CHAR(36)")
    private UUID id;
    
    @Column(nullable = false)
    private String name;
    
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "parent_id", columnDefinition = "CHAR(36)")
    private UUID parentId;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id", insertable = false, updatable = false)
    private Folder parent;
    
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "owner_id", nullable = false, columnDefinition = "CHAR(36)")
    private UUID ownerId;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", insertable = false, updatable = false)
    private User owner;
    
    @Column(columnDefinition = "TEXT")
    private String path;
    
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
}
