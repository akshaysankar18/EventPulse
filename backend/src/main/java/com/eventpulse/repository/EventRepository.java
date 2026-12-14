package com.eventpulse.repository;

import com.eventpulse.entity.Event;
import com.eventpulse.enums.EventStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface EventRepository extends JpaRepository<Event, Long>, JpaSpecificationExecutor<Event> {

    Optional<Event> findBySlug(String slug);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Event e WHERE e.id = :id")
    Optional<Event> findByIdWithLock(@Param("id") Long id);

    Page<Event> findByOrganizerIdOrderByStartDateTimeDesc(Long organizerId, Pageable pageable);

    List<Event> findByOrganizerIdOrderByStartDateTimeDesc(Long organizerId);

    long countByOrganizerId(Long organizerId);

    long countByOrganizerIdAndStatus(Long organizerId, EventStatus status);

    List<Event> findTop6ByStatusAndFeaturedTrueOrderByStartDateTimeAsc(EventStatus status);
}
