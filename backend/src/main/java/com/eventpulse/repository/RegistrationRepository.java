package com.eventpulse.repository;

import com.eventpulse.entity.Registration;
import com.eventpulse.enums.RegistrationStatus;
import com.eventpulse.enums.RegistrationType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RegistrationRepository extends JpaRepository<Registration, Long> {

    @Query("SELECT COUNT(a) FROM RegistrationAttendee a JOIN a.registration r WHERE r.event.id = :eventId AND r.status = com.eventpulse.enums.RegistrationStatus.REGISTERED")
    long countConfirmedSeatsByEventId(@Param("eventId") Long eventId);

    @Query("SELECT COUNT(a) FROM RegistrationAttendee a JOIN a.registration r WHERE r.event.id = :eventId AND r.status = com.eventpulse.enums.RegistrationStatus.WAITLISTED")
    long countWaitlistedSeatsByEventId(@Param("eventId") Long eventId);

    @Query("SELECT COUNT(r) FROM Registration r WHERE r.event.id = :eventId AND r.status = :status")
    long countByEventIdAndStatus(@Param("eventId") Long eventId, @Param("status") RegistrationStatus status);

    @EntityGraph(attributePaths = {"attendees", "user", "event"})
    @Query("SELECT r FROM Registration r WHERE r.event.id = :eventId AND r.user.id = :userId AND r.status IN :statuses")
    Optional<Registration> findActiveByEventAndUser(@Param("eventId") Long eventId,
                                                    @Param("userId") Long userId,
                                                    @Param("statuses") Collection<RegistrationStatus> statuses);

    @EntityGraph(attributePaths = {"attendees", "user"})
    @Query("SELECT r FROM Registration r WHERE r.event.id = :eventId AND r.status = com.eventpulse.enums.RegistrationStatus.WAITLISTED ORDER BY r.createdAt ASC, r.id ASC")
    List<Registration> findWaitlistQueueByEventId(@Param("eventId") Long eventId);

    @EntityGraph(attributePaths = {"attendees", "event", "event.organizer"})
    List<Registration> findByUserIdOrderByCreatedAtDesc(Long userId);

    @EntityGraph(attributePaths = {"attendees", "user", "event"})
    List<Registration> findByEventIdOrderByCreatedAtDesc(Long eventId);

    @EntityGraph(attributePaths = {"attendees", "user", "event"})
    @Query("SELECT r FROM Registration r WHERE r.event.organizer.id = :organizerId ORDER BY r.createdAt DESC")
    List<Registration> findRecentByOrganizerId(@Param("organizerId") Long organizerId);

    @Query("SELECT DISTINCT r.user.id FROM Registration r WHERE r.event.id = :eventId AND r.status IN :statuses")
    List<Long> findDistinctUserIdsByEventIdAndStatusIn(@Param("eventId") Long eventId,
                                                       @Param("statuses") Collection<RegistrationStatus> statuses);

    @Query("SELECT r FROM Registration r JOIN r.attendees a WHERE r.event.id = :eventId AND r.status IN :statuses AND LOWER(a.email) = LOWER(:email)")
    List<Registration> findActiveByEventIdAndAttendeeEmail(@Param("eventId") Long eventId,
                                                           @Param("email") String email,
                                                           @Param("statuses") Collection<RegistrationStatus> statuses);

    long countByEventOrganizerId(Long organizerId);

    long countByEventOrganizerIdAndStatus(Long organizerId, RegistrationStatus status);

    long countByEventOrganizerIdAndRegistrationType(Long organizerId, RegistrationType type);

    void deleteByEventId(Long eventId);
}
