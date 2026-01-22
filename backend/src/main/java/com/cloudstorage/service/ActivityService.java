package com.cloudstorage.service;

import com.cloudstorage.model.Activity;
import com.cloudstorage.repository.ActivityRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ActivityService {

    private final ActivityRepository activityRepository;

    @Transactional
    public void logActivity(UUID userId, String action, String entityType, UUID entityId, 
                           String details, HttpServletRequest request) {
        try {
            Activity activity = new Activity();
            activity.setUserId(userId);
            activity.setAction(action);
            activity.setEntityType(entityType);
            activity.setEntityId(entityId);
            activity.setDetails(details);
            
            if (request != null) {
                activity.setIpAddress(getClientIpAddress(request));
                activity.setUserAgent(request.getHeader("User-Agent"));
            }
            
            activity.setCreatedAt(Instant.now());
            
            activityRepository.save(activity);
            log.debug("Activity logged: {} {} by user {}", action, entityType, userId);
        } catch (Exception e) {
            log.error("Failed to log activity: {} {} for user {}", action, entityType, userId, e);
        }
    }

    @Transactional(readOnly = true)
    public Page<Activity> getUserActivities(UUID userId, Pageable pageable) {
        return activityRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
    }

    private String getClientIpAddress(HttpServletRequest request) {
        String[] headers = {
            "X-Forwarded-For",
            "X-Real-IP",
            "Proxy-Client-IP",
            "WL-Proxy-Client-IP",
            "HTTP_X_FORWARDED_FOR",
            "HTTP_X_FORWARDED",
            "HTTP_X_CLUSTER_CLIENT_IP",
            "HTTP_CLIENT_IP",
            "HTTP_FORWARDED_FOR",
            "HTTP_FORWARDED",
            "HTTP_VIA",
            "REMOTE_ADDR"
        };

        for (String header : headers) {
            String ip = request.getHeader(header);
            if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
                return ip.split(",")[0].trim();
            }
        }

        return request.getRemoteAddr();
    }
}
