package com.eventpulse;

import com.eventpulse.dto.request.IndividualRegistrationRequest;
import com.eventpulse.entity.Event;
import com.eventpulse.entity.User;
import com.eventpulse.enums.*;
import com.eventpulse.repository.*;
import com.eventpulse.service.RegistrationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ActiveProfiles("test")
class ConcurrencyCapacityTest {

    @Autowired private RegistrationService registrationService;
    @Autowired private UserRepository userRepository;
    @Autowired private EventRepository eventRepository;
    @Autowired private RegistrationRepository registrationRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private Event limitedEvent;
    private List<User> participants;

    @BeforeEach
    void setup() {
        notificationRepository.deleteAll();
        registrationRepository.deleteAll();
        eventRepository.deleteAll();
        userRepository.deleteAll();

        User organizer = new User();
        organizer.setFullName("Concurrency Org");
        organizer.setEmail("conc-org@test.io");
        organizer.setPasswordHash(passwordEncoder.encode("Pass@1234"));
        organizer.setRole(UserRole.ORGANIZER);
        organizer = userRepository.save(organizer);

        limitedEvent = new Event();
        limitedEvent.setOrganizer(organizer);
        limitedEvent.setName("Limited 4-Seat Lab");
        limitedEvent.setSlug("limited-lab");
        limitedEvent.setDescription("Concurrency stress test event.");
        limitedEvent.setCategory(EventCategory.WORKSHOPS);
        limitedEvent.setStartDateTime(Instant.now().plus(2, ChronoUnit.DAYS));
        limitedEvent.setEndDateTime(Instant.now().plus(3, ChronoUnit.DAYS));
        limitedEvent.setRegistrationDeadline(Instant.now().plus(1, ChronoUnit.DAYS));
        limitedEvent.setVenue("Lab 1");
        limitedEvent.setEventMode(EventMode.OFFLINE);
        limitedEvent.setMaxParticipants(4);
        limitedEvent.setAllowIndividual(true);
        limitedEvent.setStatus(EventStatus.PUBLISHED);
        limitedEvent = eventRepository.save(limitedEvent);

        participants = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            User u = new User();
            u.setFullName("Concurrent User " + i);
            u.setEmail("cu" + i + "@test.io");
            u.setPasswordHash(passwordEncoder.encode("Pass@1234"));
            u.setRole(UserRole.PARTICIPANT);
            participants.add(userRepository.save(u));
        }
    }

    @Test
    void concurrentRegistrationsNeverExceedCapacity() throws Exception {
        int threads = participants.size();
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch startGate = new CountDownLatch(1);
        List<Future<Boolean>> futures = new ArrayList<>();

        for (User u : participants) {
            futures.add(pool.submit(() -> {
                startGate.await();
                try {
                    registrationService.registerIndividual(
                        u.getId(),
                        new IndividualRegistrationRequest(limitedEvent.getId(), null, null, false)
                    );
                    return true;
                } catch (Exception ex) {
                    return false;
                }
            }));
        }

        startGate.countDown();
        int succeeded = 0;
        for (Future<Boolean> f : futures) {
            if (f.get(15, TimeUnit.SECONDS)) {
                succeeded++;
            }
        }
        pool.shutdown();

        long confirmedSeats = registrationRepository.countConfirmedSeatsByEventId(limitedEvent.getId());
        assertEquals(4, succeeded);
        assertEquals(4L, confirmedSeats);
    }
}
