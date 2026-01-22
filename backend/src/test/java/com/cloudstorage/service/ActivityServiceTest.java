package com.cloudstorage.service;

import com.cloudstorage.model.Activity;
import com.cloudstorage.repository.ActivityRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings("null")
class ActivityServiceTest {

    @Mock
    private ActivityRepository activityRepository;

    @Mock
    private HttpServletRequest httpRequest;

    @InjectMocks
    private ActivityService activityService;

    private UUID userId;
    private UUID entityId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        entityId = UUID.randomUUID();
    }

    @Test
    void logActivity_Success() {
        // Arrange
        String action = "CREATE";
        String entityType = "file";
        String details = "Created file: test.pdf";
        String ipAddress = "192.168.1.1";
        String userAgent = "Mozilla/5.0";

        when(httpRequest.getRemoteAddr()).thenReturn(ipAddress);
        when(httpRequest.getHeader("User-Agent")).thenReturn(userAgent);
        Activity savedActivity = Activity.builder()
            .id(UUID.randomUUID())
            .userId(userId)
            .build();
        when(activityRepository.save(any(Activity.class))).thenReturn(savedActivity);

        ArgumentCaptor<Activity> activityCaptor = ArgumentCaptor.forClass(Activity.class);

        // Act
        activityService.logActivity(userId, action, entityType, entityId, details, httpRequest);

        // Assert
        verify(activityRepository).save(activityCaptor.capture());
        Activity capturedActivity = activityCaptor.getValue();

        assertEquals(userId, capturedActivity.getUserId());
        assertEquals(action, capturedActivity.getAction());
        assertEquals(entityType, capturedActivity.getEntityType());
        assertEquals(entityId, capturedActivity.getEntityId());
        assertEquals(details, capturedActivity.getDetails());
        assertEquals(ipAddress, capturedActivity.getIpAddress());
        assertEquals(userAgent, capturedActivity.getUserAgent());
        assertNotNull(savedActivity.getCreatedAt());
    }

    @Test
    void logActivity_WithNullRequest_Success() {
        // Arrange
        String action = "CREATE";
        String entityType = "file";
        String details = "Created file: test.pdf";

        Activity mockActivity = Activity.builder()
            .id(UUID.randomUUID())
            .userId(userId)
            .build();
        when(activityRepository.save(any(Activity.class))).thenReturn(mockActivity);

        ArgumentCaptor<Activity> activityCaptor = ArgumentCaptor.forClass(Activity.class);

        // Act
        activityService.logActivity(userId, action, entityType, entityId, details, null);

        // Assert
        verify(activityRepository).save(activityCaptor.capture());
        Activity savedActivity = activityCaptor.getValue();

        assertEquals(userId, savedActivity.getUserId());
        assertEquals(action, savedActivity.getAction());
        assertNull(savedActivity.getIpAddress());
        assertNull(savedActivity.getUserAgent());
    }

    @Test
    void logActivity_WithXForwardedForHeader_ExtractsCorrectIp() {
        // Arrange
        String action = "DOWNLOAD";
        String entityType = "file";
        String details = "Downloaded file";
        String forwardedFor = "203.0.113.195, 70.41.3.18, 150.172.238.178";

        when(httpRequest.getHeader("X-Forwarded-For")).thenReturn(forwardedFor);
        when(httpRequest.getHeader("User-Agent")).thenReturn("Mozilla/5.0");
        Activity mockActivity = Activity.builder()
            .id(UUID.randomUUID())
            .build();
        when(activityRepository.save(any(Activity.class))).thenReturn(mockActivity);

        ArgumentCaptor<Activity> activityCaptor = ArgumentCaptor.forClass(Activity.class);

        // Act
        activityService.logActivity(userId, action, entityType, entityId, details, httpRequest);

        // Assert
        verify(activityRepository).save(activityCaptor.capture());
        Activity savedActivity = activityCaptor.getValue();

        assertEquals("203.0.113.195", savedActivity.getIpAddress());
    }

    @Test
    void logActivity_WithXRealIPHeader_ExtractsCorrectIp() {
        // Arrange
        String action = "DOWNLOAD";
        String entityType = "file";
        String details = "Downloaded file";
        String realIp = "198.51.100.42";

        when(httpRequest.getHeader("X-Forwarded-For")).thenReturn(null);
        when(httpRequest.getHeader("X-Real-IP")).thenReturn(realIp);
        when(httpRequest.getHeader("User-Agent")).thenReturn("Mozilla/5.0");
        Activity mockActivity = Activity.builder()
            .id(UUID.randomUUID())
            .build();
        when(activityRepository.save(any(Activity.class))).thenReturn(mockActivity);

        ArgumentCaptor<Activity> activityCaptor = ArgumentCaptor.forClass(Activity.class);

        // Act
        activityService.logActivity(userId, action, entityType, entityId, details, httpRequest);

        // Assert
        verify(activityRepository).save(activityCaptor.capture());
        Activity savedActivity = activityCaptor.getValue();

        assertEquals(realIp, savedActivity.getIpAddress());
    }

    @Test
    void logActivity_WithRemoteAddrOnly_ExtractsCorrectIp() {
        // Arrange
        String action = "DOWNLOAD";
        String entityType = "file";
        String details = "Downloaded file";
        String remoteAddr = "192.168.1.100";

        when(httpRequest.getHeader(anyString())).thenReturn(null);
        when(httpRequest.getRemoteAddr()).thenReturn(remoteAddr);
        Activity mockActivity = Activity.builder()
            .id(UUID.randomUUID())
            .build();
        when(activityRepository.save(any(Activity.class))).thenReturn(mockActivity);

        ArgumentCaptor<Activity> activityCaptor = ArgumentCaptor.forClass(Activity.class);

        // Act
        activityService.logActivity(userId, action, entityType, entityId, details, httpRequest);

        // Assert
        verify(activityRepository).save(activityCaptor.capture());
        Activity savedActivity = activityCaptor.getValue();

        assertEquals(remoteAddr, savedActivity.getIpAddress());
    }

    @Test
    void logActivity_WithEmptyHeader_SkipsToNextHeader() {
        // Arrange
        String action = "DOWNLOAD";
        String entityType = "file";
        String details = "Downloaded file";
        String realIp = "198.51.100.42";

        when(httpRequest.getHeader("X-Forwarded-For")).thenReturn("");
        when(httpRequest.getHeader("X-Real-IP")).thenReturn(realIp);
        when(httpRequest.getHeader("User-Agent")).thenReturn("Mozilla/5.0");
        Activity mockActivity = Activity.builder()
            .id(UUID.randomUUID())
            .build();
        when(activityRepository.save(any(Activity.class))).thenReturn(mockActivity);

        ArgumentCaptor<Activity> activityCaptor = ArgumentCaptor.forClass(Activity.class);

        // Act
        activityService.logActivity(userId, action, entityType, entityId, details, httpRequest);

        // Assert
        verify(activityRepository).save(activityCaptor.capture());
        Activity savedActivity = activityCaptor.getValue();

        assertEquals(realIp, savedActivity.getIpAddress());
    }

    @Test
    void logActivity_WithUnknownHeader_SkipsToNextHeader() {
        // Arrange
        String action = "DOWNLOAD";
        String entityType = "file";
        String details = "Downloaded file";
        String realIp = "198.51.100.42";

        when(httpRequest.getHeader("X-Forwarded-For")).thenReturn("unknown");
        when(httpRequest.getHeader("X-Real-IP")).thenReturn(realIp);
        when(httpRequest.getHeader("User-Agent")).thenReturn("Mozilla/5.0");
        Activity mockActivity = Activity.builder()
            .id(UUID.randomUUID())
            .build();
        when(activityRepository.save(any(Activity.class))).thenReturn(mockActivity);

        ArgumentCaptor<Activity> activityCaptor = ArgumentCaptor.forClass(Activity.class);

        // Act
        activityService.logActivity(userId, action, entityType, entityId, details, httpRequest);

        // Assert
        verify(activityRepository).save(activityCaptor.capture());
        Activity savedActivity = activityCaptor.getValue();

        assertEquals(realIp, savedActivity.getIpAddress());
    }

    @Test
    void logActivity_WithException_DoesNotThrow() {
        // Arrange
        String action = "CREATE";
        String entityType = "file";
        String details = "Created file: test.pdf";

        when(httpRequest.getRemoteAddr()).thenReturn("192.168.1.1");
        when(httpRequest.getHeader("User-Agent")).thenReturn("Mozilla/5.0");
        when(activityRepository.save(any())).thenThrow(new RuntimeException("Database error"));

        // Act & Assert - should not throw exception
        assertDoesNotThrow(() -> 
            activityService.logActivity(userId, action, entityType, entityId, details, httpRequest)
        );
    }

    @Test
    void logActivity_DifferentActions_SavedCorrectly() {
        // Arrange
        String[] actions = {"CREATE", "UPDATE", "DELETE", "DOWNLOAD", "SHARE", "RESTORE"};
        Activity mockActivity = Activity.builder()
            .id(UUID.randomUUID())
            .build();
        when(activityRepository.save(any(Activity.class))).thenReturn(mockActivity);

        // Act & Assert
        for (String action : actions) {
            ArgumentCaptor<Activity> activityCaptor = ArgumentCaptor.forClass(Activity.class);
            activityService.logActivity(userId, action, "file", entityId, "Test details", httpRequest);
            
            verify(activityRepository, atLeastOnce()).save(activityCaptor.capture());
            assertEquals(action, activityCaptor.getValue().getAction());
        }
    }

    @Test
    void getUserActivities_Success() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 10);
        
        Activity activity1 = new Activity();
        activity1.setId(UUID.randomUUID());
        activity1.setUserId(userId);
        activity1.setAction("CREATE");
        activity1.setEntityType("file");
        activity1.setCreatedAt(Instant.now());

        Activity activity2 = new Activity();
        activity2.setId(UUID.randomUUID());
        activity2.setUserId(userId);
        activity2.setAction("DOWNLOAD");
        activity2.setEntityType("file");
        activity2.setCreatedAt(Instant.now());

        List<Activity> activities = Arrays.asList(activity1, activity2);
        Page<Activity> activityPage = new PageImpl<>(activities, pageable, activities.size());

        when(activityRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable))
            .thenReturn(activityPage);

        // Act
        Page<Activity> result = activityService.getUserActivities(userId, pageable);

        // Assert
        assertNotNull(result);
        assertEquals(2, result.getContent().size());
        assertEquals(activity1.getId(), result.getContent().get(0).getId());
        assertEquals(activity2.getId(), result.getContent().get(1).getId());
        verify(activityRepository).findByUserIdOrderByCreatedAtDesc(userId, pageable);
    }

    @Test
    void getUserActivities_EmptyResult() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 10);
        Page<Activity> emptyPage = new PageImpl<>(Arrays.asList(), pageable, 0);

        when(activityRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable))
            .thenReturn(emptyPage);

        // Act
        Page<Activity> result = activityService.getUserActivities(userId, pageable);

        // Assert
        assertNotNull(result);
        assertTrue(result.getContent().isEmpty());
        assertEquals(0, result.getTotalElements());
    }

    @Test
    void getUserActivities_WithPagination() {
        // Arrange
        Pageable pageable = PageRequest.of(1, 5); // Second page, 5 items per page
        
        Activity activity = new Activity();
        activity.setId(UUID.randomUUID());
        activity.setUserId(userId);
        activity.setAction("CREATE");

        List<Activity> activities = Arrays.asList(activity);
        Page<Activity> activityPage = new PageImpl<>(activities, pageable, 10); // 10 total items

        when(activityRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable))
            .thenReturn(activityPage);

        // Act
        Page<Activity> result = activityService.getUserActivities(userId, pageable);

        // Assert
        assertNotNull(result);
        assertEquals(1, result.getContent().size());
        assertEquals(10, result.getTotalElements());
        assertEquals(2, result.getTotalPages());
        assertEquals(1, result.getNumber()); // Current page
    }

    @Test
    void getUserActivities_OrderedByCreatedAtDesc() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 10);
        
        Instant now = Instant.now();
        Activity olderActivity = new Activity();
        olderActivity.setId(UUID.randomUUID());
        olderActivity.setUserId(userId);
        olderActivity.setCreatedAt(now.minusSeconds(3600));

        Activity newerActivity = new Activity();
        newerActivity.setId(UUID.randomUUID());
        newerActivity.setUserId(userId);
        newerActivity.setCreatedAt(now);

        // Repository returns in descending order
        List<Activity> activities = Arrays.asList(newerActivity, olderActivity);
        Page<Activity> activityPage = new PageImpl<>(activities, pageable, activities.size());

        when(activityRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable))
            .thenReturn(activityPage);

        // Act
        Page<Activity> result = activityService.getUserActivities(userId, pageable);

        // Assert
        assertNotNull(result);
        assertEquals(2, result.getContent().size());
        // Verify the method name includes OrderByCreatedAtDesc
        verify(activityRepository).findByUserIdOrderByCreatedAtDesc(userId, pageable);
    }
}
