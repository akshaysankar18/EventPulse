package com.eventpulse;

import com.eventpulse.dto.request.AnnouncementRequest;
import com.eventpulse.dto.request.EventSessionRequest;
import com.eventpulse.dto.request.EventStatusUpdateRequest;
import com.eventpulse.dto.request.EventUpsertRequest;
import com.eventpulse.entity.User;
import com.eventpulse.enums.EventCategory;
import com.eventpulse.enums.EventMode;
import com.eventpulse.enums.EventRegistrationType;
import com.eventpulse.enums.EventStatus;
import com.eventpulse.enums.UserRole;
import com.eventpulse.repository.*;
import com.eventpulse.security.JwtService;
import com.eventpulse.security.UserPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OrganizerLifecycleIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private EventRepository eventRepository;
    @Autowired private RegistrationRepository registrationRepository;
    @Autowired private EventSessionRepository sessionRepository;
    @Autowired private AnnouncementRepository announcementRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtService jwtService;

    private String organizerToken;
    private String otherOrganizerToken;

    @BeforeEach
    void setup() {
        notificationRepository.deleteAll();
        announcementRepository.deleteAll();
        sessionRepository.deleteAll();
        registrationRepository.deleteAll();
        eventRepository.deleteAll();
        userRepository.deleteAll();

        User organizer = new User();
        organizer.setFullName("Lifecycle Org");
        organizer.setEmail("life-org@test.io");
        organizer.setPasswordHash(passwordEncoder.encode("Pass@1234"));
        organizer.setRole(UserRole.ORGANIZER);
        organizer.setOrganization("Tech Guild");
        organizer = userRepository.save(organizer);
        organizerToken = jwtService.generateToken(new UserPrincipal(organizer));

        User otherOrg = new User();
        otherOrg.setFullName("Other Org");
        otherOrg.setEmail("other-org@test.io");
        otherOrg.setPasswordHash(passwordEncoder.encode("Pass@1234"));
        otherOrg.setRole(UserRole.ORGANIZER);
        otherOrg.setOrganization("Other Club");
        otherOrg = userRepository.save(otherOrg);
        otherOrganizerToken = jwtService.generateToken(new UserPrincipal(otherOrg));
    }

    @Test
    void createPublishDiscoverEditAndDeleteOwnedEventFlow() throws Exception {
        Instant start = Instant.now().plus(3, ChronoUnit.DAYS);
        Instant end = start.plus(6, ChronoUnit.HOURS);
        Instant deadline = start.minus(1, ChronoUnit.DAYS);

        EventUpsertRequest createReq = new EventUpsertRequest(
            "Spring Cloud Workshop",
            "Hands-on workshop on Spring Boot and cloud architecture.",
            EventCategory.WORKSHOPS,
            "https://images.unsplash.com/photo-1517245386807-bb43f82c33c4",
            start,
            end,
            "Lab 101",
            EventMode.OFFLINE,
            30,
            deadline,
            true,
            false,
            2,
            4,
            false,
            EventRegistrationType.FREE,
            BigDecimal.ZERO,
            List.of(),
            List.of(),
            List.of(),
            List.of()
        );

        MvcResult created = mockMvc.perform(post("/api/organizer/events")
                .header("Authorization", "Bearer " + organizerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createReq)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status", is("DRAFT")))
            .andReturn();

        long eventId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        // Draft event is hidden from public discovery
        mockMvc.perform(get("/api/events"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(0)));

        // Another organizer cannot edit or delete someone else's event -> 403
        mockMvc.perform(patch("/api/organizer/events/" + eventId + "/status")
                .header("Authorization", "Bearer " + otherOrganizerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new EventStatusUpdateRequest(EventStatus.PUBLISHED, null))))
            .andExpect(status().isForbidden());

        // Publish event -> becomes visible in public discovery
        mockMvc.perform(patch("/api/organizer/events/" + eventId + "/status")
                .header("Authorization", "Bearer " + organizerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new EventStatusUpdateRequest(EventStatus.PUBLISHED, null))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status", is("PUBLISHED")));

        mockMvc.perform(get("/api/events"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(1)))
            .andExpect(jsonPath("$.content[0].name", is("Spring Cloud Workshop")));

        // Edit event title
        EventUpsertRequest editReq = new EventUpsertRequest(
            "Spring Cloud Workshop v2",
            createReq.description(),
            createReq.category(),
            createReq.bannerUrl(),
            start,
            end,
            "Hall B",
            createReq.eventMode(),
            40,
            deadline,
            true,
            false,
            2,
            4,
            false,
            EventRegistrationType.FREE,
            BigDecimal.ZERO,
            List.of(),
            List.of(),
            List.of(),
            List.of()
        );
        mockMvc.perform(put("/api/organizer/events/" + eventId)
                .header("Authorization", "Bearer " + organizerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(editReq)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name", is("Spring Cloud Workshop v2")))
            .andExpect(jsonPath("$.maxParticipants", is(40)));

        // Add session & announcement, then delete owned event (0 active registrations) -> 204
        EventSessionRequest validSession = new EventSessionRequest(
            "Opening Lab", "Setup", "Coach", start.plus(30, ChronoUnit.MINUTES), start.plus(90, ChronoUnit.MINUTES), "Hall B", "General"
        );
        mockMvc.perform(post("/api/organizer/events/" + eventId + "/sessions")
                .header("Authorization", "Bearer " + organizerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validSession)))
            .andExpect(status().isCreated());

        // Session outside event bounds rejected -> 400
        EventSessionRequest invalidSession = new EventSessionRequest(
            "Too Late", "After end", "Coach", end.plus(1, ChronoUnit.HOURS), end.plus(2, ChronoUnit.HOURS), "Hall B", "General"
        );
        mockMvc.perform(post("/api/organizer/events/" + eventId + "/sessions")
                .header("Authorization", "Bearer " + organizerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidSession)))
            .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/organizer/events/" + eventId + "/announcements")
                .header("Authorization", "Bearer " + organizerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new AnnouncementRequest("Prep", "Install Java 17+", false))))
            .andExpect(status().isCreated());

        mockMvc.perform(delete("/api/organizer/events/" + eventId)
                .header("Authorization", "Bearer " + organizerToken))
            .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/events"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    void freeAndPaidEventCreationValidationAndPaidRegistrationGuard() throws Exception {
        Instant start = Instant.now().plus(4, ChronoUnit.DAYS);
        Instant end = start.plus(4, ChronoUnit.HOURS);
        Instant deadline = start.minus(1, ChronoUnit.DAYS);

        // 1. Free event stores FREE and 0.00
        EventUpsertRequest freeReq = new EventUpsertRequest(
            "Free Tech Talk",
            "Open community talk with free admission.",
            EventCategory.TECHNOLOGY,
            null,
            start,
            end,
            "Seminar Hall",
            EventMode.OFFLINE,
            100,
            deadline,
            true,
            false,
            2,
            4,
            false,
            EventRegistrationType.FREE,
            BigDecimal.ZERO,
            List.of(),
            List.of(),
            List.of(),
            List.of()
        );
        mockMvc.perform(post("/api/organizer/events")
                .header("Authorization", "Bearer " + organizerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(freeReq)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.registrationType", is("FREE")))
            .andExpect(jsonPath("$.registrationFee", is(0.0)));

        // 2. Paid event with 0 fee is rejected -> 400
        EventUpsertRequest invalidPaidReq = new EventUpsertRequest(
            "Invalid Paid Workshop",
            "Paid workshop missing positive fee.",
            EventCategory.WORKSHOPS,
            null,
            start,
            end,
            "Lab 2",
            EventMode.OFFLINE,
            50,
            deadline,
            true,
            false,
            2,
            4,
            false,
            EventRegistrationType.PAID,
            BigDecimal.ZERO,
            List.of(),
            List.of(),
            List.of(),
            List.of()
        );
        mockMvc.perform(post("/api/organizer/events")
                .header("Authorization", "Bearer " + organizerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidPaidReq)))
            .andExpect(status().isBadRequest());

        // 3. Paid event with valid positive INR fee succeeds
        EventUpsertRequest validPaidReq = new EventUpsertRequest(
            "Pro Systems Bootcamp",
            "Full-day paid intensive bootcamp.",
            EventCategory.WORKSHOPS,
            null,
            start,
            end,
            "Lab 2",
            EventMode.OFFLINE,
            50,
            deadline,
            true,
            false,
            2,
            4,
            false,
            EventRegistrationType.PAID,
            new BigDecimal("499.00"),
            List.of(),
            List.of(),
            List.of(),
            List.of()
        );
        MvcResult paidRes = mockMvc.perform(post("/api/organizer/events")
                .header("Authorization", "Bearer " + organizerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validPaidReq)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.registrationType", is("PAID")))
            .andExpect(jsonPath("$.registrationFee", is(499.0)))
            .andExpect(jsonPath("$.currency", is("INR")))
            .andReturn();

        long paidEventId = objectMapper.readTree(paidRes.getResponse().getContentAsString()).get("id").asLong();
        mockMvc.perform(patch("/api/organizer/events/" + paidEventId + "/status")
                .header("Authorization", "Bearer " + organizerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new EventStatusUpdateRequest(EventStatus.PUBLISHED, null))))
            .andExpect(status().isOk());

        // 4. Fake paid registration is blocked without payment gateway -> 409
        User participant = new User();
        participant.setFullName("Paid Tester");
        participant.setEmail("paid-tester@test.io");
        participant.setPasswordHash(passwordEncoder.encode("Pass@1234"));
        participant.setRole(UserRole.PARTICIPANT);
        participant = userRepository.save(participant);
        String participantToken = jwtService.generateToken(new UserPrincipal(participant));

        mockMvc.perform(post("/api/registrations/individual")
                .header("Authorization", "Bearer " + participantToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"eventId\":" + paidEventId + ",\"joinWaitlist\":false}"))
            .andExpect(status().isConflict());
    }
}
