package com.eventpulse;

import com.eventpulse.dto.request.IndividualRegistrationRequest;
import com.eventpulse.dto.request.TeamRegistrationRequest;
import com.eventpulse.entity.Event;
import com.eventpulse.entity.User;
import com.eventpulse.enums.*;
import com.eventpulse.repository.*;
import com.eventpulse.security.JwtService;
import com.eventpulse.security.UserPrincipal;
import com.fasterxml.jackson.databind.JsonNode;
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
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RegistrationAndWaitlistIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private EventRepository eventRepository;
    @Autowired private RegistrationRepository registrationRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtService jwtService;

    private User organizer;
    private User p1, p2, p3, p4;
    private String t1, t2, t3, t4;

    @BeforeEach
    void setup() {
        notificationRepository.deleteAll();
        registrationRepository.deleteAll();
        eventRepository.deleteAll();
        userRepository.deleteAll();

        organizer = saveUser("Organizer", "org@test.io", UserRole.ORGANIZER);
        p1 = saveUser("User One", "u1@test.io", UserRole.PARTICIPANT);
        p2 = saveUser("User Two", "u2@test.io", UserRole.PARTICIPANT);
        p3 = saveUser("User Three", "u3@test.io", UserRole.PARTICIPANT);
        p4 = saveUser("User Four", "u4@test.io", UserRole.PARTICIPANT);

        t1 = jwtService.generateToken(new UserPrincipal(p1));
        t2 = jwtService.generateToken(new UserPrincipal(p2));
        t3 = jwtService.generateToken(new UserPrincipal(p3));
        t4 = jwtService.generateToken(new UserPrincipal(p4));
    }

    private User saveUser(String name, String email, UserRole role) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode("Pass@1234"));
        u.setRole(role);
        return userRepository.save(u);
    }

    private Event createEvent(int maxParticipants, EventStatus status, Instant deadline,
                              boolean allowInd, boolean allowTeam, int minTeam, int maxTeam) {
        Event e = new Event();
        e.setOrganizer(organizer);
        e.setName("Test Event " + System.nanoTime());
        e.setSlug("test-event-" + System.nanoTime());
        e.setDescription("Integration test event description.");
        e.setCategory(EventCategory.HACKATHONS);
        e.setStartDateTime(Instant.now().plus(5, ChronoUnit.DAYS));
        e.setEndDateTime(Instant.now().plus(6, ChronoUnit.DAYS));
        e.setRegistrationDeadline(deadline);
        e.setVenue("Main Hall");
        e.setEventMode(EventMode.OFFLINE);
        e.setMaxParticipants(maxParticipants);
        e.setAllowIndividual(allowInd);
        e.setAllowTeam(allowTeam);
        e.setMinTeamSize(minTeam);
        e.setMaxTeamSize(maxTeam);
        e.setStatus(status);
        return eventRepository.save(e);
    }

    @Test
    void individualAndTeamRegistrationValidationAndDuplicatePrevention() throws Exception {
        Event ev = createEvent(10, EventStatus.PUBLISHED, Instant.now().plus(3, ChronoUnit.DAYS), true, true, 2, 4);

        // Individual registration succeeds
        mockMvc.perform(post("/api/registrations/individual")
                .header("Authorization", "Bearer " + t1)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new IndividualRegistrationRequest(ev.getId(), null, null, false))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status", is("REGISTERED")))
            .andExpect(jsonPath("$.attendees", hasSize(1)))
            .andExpect(jsonPath("$.attendees[0].ticketCode").isNotEmpty());

        // Duplicate registration prevented -> 409
        mockMvc.perform(post("/api/registrations/individual")
                .header("Authorization", "Bearer " + t1)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new IndividualRegistrationRequest(ev.getId(), null, null, false))))
            .andExpect(status().isConflict());

        // Invalid team size (1 member when min is 2) -> 400
        TeamRegistrationRequest invalidTeam = new TeamRegistrationRequest(
            ev.getId(), "SoloTeam",
            List.of(new TeamRegistrationRequest.TeamMemberRequest("User Two", "u2@test.io")),
            false
        );
        mockMvc.perform(post("/api/registrations/team")
                .header("Authorization", "Bearer " + t2)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidTeam)))
            .andExpect(status().isBadRequest());

        // Valid team of 3 generates 3 unique tickets and consumes 3 seats
        TeamRegistrationRequest validTeam = new TeamRegistrationRequest(
            ev.getId(), "PulseSquad",
            List.of(
                new TeamRegistrationRequest.TeamMemberRequest("User Two", "u2@test.io"),
                new TeamRegistrationRequest.TeamMemberRequest("Member B", "mb@test.io"),
                new TeamRegistrationRequest.TeamMemberRequest("Member C", "mc@test.io")
            ),
            false
        );
        mockMvc.perform(post("/api/registrations/team")
                .header("Authorization", "Bearer " + t2)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validTeam)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status", is("REGISTERED")))
            .andExpect(jsonPath("$.seatCount", is(3)))
            .andExpect(jsonPath("$.attendees", hasSize(3)));

        assertEquals(4L, registrationRepository.countConfirmedSeatsByEventId(ev.getId()));
    }

    @Test
    void closedRegistrationAndExpiredDeadlineRejected() throws Exception {
        Event closed = createEvent(10, EventStatus.REGISTRATION_CLOSED, Instant.now().plus(2, ChronoUnit.DAYS), true, false, 2, 4);
        mockMvc.perform(post("/api/registrations/individual")
                .header("Authorization", "Bearer " + t1)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new IndividualRegistrationRequest(closed.getId(), null, null, false))))
            .andExpect(status().isConflict());

        Event expired = createEvent(10, EventStatus.PUBLISHED, Instant.now().minus(1, ChronoUnit.HOURS), true, false, 2, 4);
        mockMvc.perform(post("/api/registrations/individual")
                .header("Authorization", "Bearer " + t1)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new IndividualRegistrationRequest(expired.getId(), null, null, false))))
            .andExpect(status().isConflict());
    }

    @Test
    void strictFifoWaitlistPromotionPreservesTeamOrderWithoutBypass() throws Exception {
        // Capacity = 3 seats.
        // 1) p1 takes 2 seats (team of 2) + p2 takes 1 seat = 3/3 full.
        // 2) p3 joins waitlist as Team of 2 seats -> position #1.
        // 3) p4 joins waitlist as Individual (1 seat) -> position #2.
        // 4) p2 cancels (1 seat freed). Only 1 seat available: head of queue (p3's 2-seat team) does NOT fit,
        //    so p4 MUST NOT silently bypass p3!
        // 5) p1 cancels (2 more seats freed -> 3 seats available). Now p3 (2 seats) AND p4 (1 seat) both fit in FIFO order and get promoted!
        Event ev = createEvent(3, EventStatus.PUBLISHED, Instant.now().plus(3, ChronoUnit.DAYS), true, true, 2, 4);

        MvcResult r1 = mockMvc.perform(post("/api/registrations/team")
                .header("Authorization", "Bearer " + t1)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new TeamRegistrationRequest(
                    ev.getId(), "TeamOne",
                    List.of(
                        new TeamRegistrationRequest.TeamMemberRequest("User One", "u1@test.io"),
                        new TeamRegistrationRequest.TeamMemberRequest("Helper One", "h1@test.io")
                    ), false
                ))))
            .andExpect(status().isCreated())
            .andReturn();
        long reg1Id = objectMapper.readTree(r1.getResponse().getContentAsString()).get("id").asLong();

        MvcResult r2 = mockMvc.perform(post("/api/registrations/individual")
                .header("Authorization", "Bearer " + t2)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new IndividualRegistrationRequest(ev.getId(), null, null, false))))
            .andExpect(status().isCreated())
            .andReturn();
        long reg2Id = objectMapper.readTree(r2.getResponse().getContentAsString()).get("id").asLong();

        // Full capacity rejects direct registration when joinWaitlist = false
        mockMvc.perform(post("/api/registrations/individual")
                .header("Authorization", "Bearer " + t3)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new IndividualRegistrationRequest(ev.getId(), null, null, false))))
            .andExpect(status().isConflict());

        // p3 joins waitlist with Team of 2
        MvcResult r3 = mockMvc.perform(post("/api/registrations/team")
                .header("Authorization", "Bearer " + t3)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new TeamRegistrationRequest(
                    ev.getId(), "WaitingTeam",
                    List.of(
                        new TeamRegistrationRequest.TeamMemberRequest("User Three", "u3@test.io"),
                        new TeamRegistrationRequest.TeamMemberRequest("Helper Three", "h3@test.io")
                    ), true
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status", is("WAITLISTED")))
            .andExpect(jsonPath("$.waitlistPosition", is(1)))
            .andReturn();
        long reg3Id = objectMapper.readTree(r3.getResponse().getContentAsString()).get("id").asLong();

        // p4 joins waitlist as Individual
        MvcResult r4 = mockMvc.perform(post("/api/registrations/individual")
                .header("Authorization", "Bearer " + t4)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new IndividualRegistrationRequest(ev.getId(), null, null, true))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status", is("WAITLISTED")))
            .andExpect(jsonPath("$.waitlistPosition", is(2)))
            .andReturn();
        long reg4Id = objectMapper.readTree(r4.getResponse().getContentAsString()).get("id").asLong();

        // Cancel p2 (releases 1 seat). p3 needs 2 seats, so neither p3 nor p4 is promoted.
        mockMvc.perform(post("/api/registrations/" + reg2Id + "/cancel")
                .header("Authorization", "Bearer " + t2))
            .andExpect(status().isOk());

        assertEquals(RegistrationStatus.WAITLISTED, registrationRepository.findById(reg3Id).orElseThrow().getStatus());
        assertEquals(RegistrationStatus.WAITLISTED, registrationRepository.findById(reg4Id).orElseThrow().getStatus());

        // Cancel p1 (releases 2 seats -> total 3 seats open). Both p3 (2 seats) and p4 (1 seat) get promoted!
        mockMvc.perform(post("/api/registrations/" + reg1Id + "/cancel")
                .header("Authorization", "Bearer " + t1))
            .andExpect(status().isOk());

        var promotedTeam = registrationRepository.findById(reg3Id).orElseThrow();
        var promotedInd = registrationRepository.findById(reg4Id).orElseThrow();
        assertEquals(RegistrationStatus.REGISTERED, promotedTeam.getStatus());
        assertEquals(RegistrationStatus.REGISTERED, promotedInd.getStatus());

        // Promoted team members now have valid tickets
        mockMvc.perform(get("/api/tickets/my").header("Authorization", "Bearer " + t3))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)));
    }
}
