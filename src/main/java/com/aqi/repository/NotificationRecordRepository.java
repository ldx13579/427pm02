package com.aqi.repository;

import com.aqi.model.NotificationRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface NotificationRecordRepository extends JpaRepository<NotificationRecord, Long> {

    Optional<NotificationRecord> findByNotificationCode(String notificationCode);

    List<NotificationRecord> findByUserId(String userId);

    Page<NotificationRecord> findByUserIdOrderByCreatedAtDesc(String userId, Pageable pageable);

    List<NotificationRecord> findByRegionCode(String regionCode);

    Page<NotificationRecord> findByRegionCodeOrderByCreatedAtDesc(String regionCode, Pageable pageable);

    List<NotificationRecord> findByStatus(NotificationRecord.NotificationStatus status);

    List<NotificationRecord> findByStatusAndTriggerDateBetween(
            NotificationRecord.NotificationStatus status,
            LocalDate startDate,
            LocalDate endDate
    );

    @Query("SELECT n FROM NotificationRecord n WHERE " +
           "n.userId = :userId AND " +
           "n.createdAt BETWEEN :startTime AND :endTime " +
           "ORDER BY n.createdAt DESC")
    List<NotificationRecord> findByUserIdAndTimeRange(
            @Param("userId") String userId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );

    @Query("SELECT n FROM NotificationRecord n WHERE " +
           "n.regionCode = :regionCode AND " +
           "n.status = :status AND " +
           "n.triggerDate BETWEEN :startDate AND :endDate " +
           "ORDER BY n.createdAt DESC")
    List<NotificationRecord> findPendingNotifications(
            @Param("regionCode") String regionCode,
            @Param("status") NotificationRecord.NotificationStatus status,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("SELECT COUNT(n) FROM NotificationRecord n WHERE " +
           "n.regionCode = :regionCode AND " +
           "n.triggerDate BETWEEN :startDate AND :endDate AND " +
           "n.status = :status")
    long countByRegionCodeAndDateRangeAndStatus(
            @Param("regionCode") String regionCode,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("status") NotificationRecord.NotificationStatus status
    );

    @Query("SELECT COUNT(n) FROM NotificationRecord n WHERE " +
           "n.userId = :userId AND " +
           "n.createdAt BETWEEN :startTime AND :endTime AND " +
           "n.status IN :statuses")
    long countByUserIdAndStatus(
            @Param("userId") String userId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            @Param("statuses") List<NotificationRecord.NotificationStatus> statuses
    );

    @Query("SELECT n FROM NotificationRecord n WHERE " +
           "n.channel = :channel AND " +
           "n.status = :status " +
           "ORDER BY n.createdAt ASC")
    List<NotificationRecord> findByChannelAndStatus(
            @Param("channel") NotificationRecord.NotificationChannel channel,
            @Param("status") NotificationRecord.NotificationStatus status
    );

    boolean existsByNotificationCode(String notificationCode);
}
