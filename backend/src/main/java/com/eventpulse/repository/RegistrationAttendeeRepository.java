package com.eventpulse.repository;

import com.eventpulse.entity.RegistrationAttendee;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface RegistrationAttendeeRepository extends JpaRepository<RegistrationAttendee, Long> {

    @EntityGraph(attributePaths = {"registration", "registration.event", "registration.event.organizer", "registration.user"})
    Optional<RegistrationAttendee> findByTicketCode(String ticketCode);

    @EntityGraph(attributePaths = {"registration", "registration.event"})
    @Query("SELECT a FROM RegistrationAttendee a WHERE a.registration.user.id = :userId AND a.registration.status = com.eventpulse.enums.RegistrationStatus.REGISTERED ORDER BY a.registration.event.startDateTime ASC, a.id ASC")
    List<RegistrationAttendee> findTicketsByUserId(@Param("userId") Long userId);

    @Query("SELECT COUNT(a) FROM RegistrationAttendee a WHERE a.registration.event.id = :eventId AND a.registration.status = com.eventpulse.enums.RegistrationStatus.REGISTERED AND a.checkedInAt IS NOT NULL")
    long countCheckedInByEventId(@Param("eventId") Long eventId);

    @Query("SELECT COUNT(a) FROM RegistrationAttendee a WHERE a.registration.event.organizer.id = :organizerId AND a.registration.status = com.eventpulse.enums.RegistrationStatus.REGISTERED AND a.checkedInAt IS NOT NULL")
    long countCheckedInByOrganizerId(@Param("organizerId") Long organizerId);

    @Query("SELECT COUNT(a) FROM RegistrationAttendee a WHERE a.registration.event.organizer.id = :organizerId AND a.registration.status = com.eventpulse.enums.RegistrationStatus.REGISTERED")
    long countConfirmedAttendeesByOrganizerId(@Param("organizerId") Long organizerId);

    @Query("SELECT COUNT(a) FROM RegistrationAttendee a WHERE a.registration.event.organizer.id = :organizerId AND a.registration.status = com.eventpulse.enums.RegistrationStatus.WAITLISTED")
    long countWaitlistedAttendeesByOrganizerId(@Param("organizerId") Long organizerId);

    boolean existsByTicketCode(String ticketCode);
}
