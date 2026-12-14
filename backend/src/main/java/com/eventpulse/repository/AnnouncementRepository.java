package com.eventpulse.repository;

import com.eventpulse.entity.Announcement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {
    List<Announcement> findByEventIdAndPublishedTrueOrderByPublishedAtDesc(Long eventId);
    List<Announcement> findByEventIdOrderByCreatedAtDesc(Long eventId);

    @Query("SELECT a FROM Announcement a WHERE a.published = true AND a.event.id IN (SELECT r.event.id FROM Registration r WHERE r.user.id = :userId AND r.status <> com.eventpulse.enums.RegistrationStatus.CANCELLED) ORDER BY a.publishedAt DESC")
    List<Announcement> findRecentPublishedForParticipant(@Param("userId") Long userId);

    void deleteByEventId(Long eventId);
}
