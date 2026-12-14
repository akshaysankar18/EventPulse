package com.eventpulse.repository;

import com.eventpulse.entity.EventSession;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EventSessionRepository extends JpaRepository<EventSession, Long> {
    List<EventSession> findByEventIdOrderByStartTimeAsc(Long eventId);
    void deleteByEventId(Long eventId);
}
