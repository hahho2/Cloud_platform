package com.cloudstorage.repository;

import com.cloudstorage.model.Activity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ActivityRepository extends JpaRepository<Activity, UUID> {
    
    Page<Activity> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);
    
    List<Activity> findByEntityTypeAndEntityId(String entityType, UUID entityId);
}
