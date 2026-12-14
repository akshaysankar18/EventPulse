package com.eventpulse;

import com.eventpulse.dto.request.CheckInVerifyRequest;
import com.eventpulse.dto.request.IndividualRegistrationRequest;
import com.eventpulse.entity.Event;
import com.eventpulse.entity.User;
import com.eventpulse.enums.*;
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
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CheckInIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private EventRepository eventRepository;
    @Autowired private RegistrationRepository registrationRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtService jwtService;

    private String organizerToken;
    private String otherOrganizerToken;
    private String ticketCode;
    private Long eventId;

    @BeforeEach
    void setup() throws Exception {
        notificationRepository.deleteAll();
        registrationRepository.deleteAll();
        eventRepository.deleteAll();
        userRepository.deleteAll();

        User org1 = saveUser("Org One", "org1@test.io", UserRole.ORGANIZER);
        User org2 = saveUser("Org Two", "org2@test.io", UserRole.ORGANIZER);
        User participant = saveUser("Attendee", "att@test.io", UserRole.PARTICIPANT);

        organizerToken = jwtService.generateToken(new UserPrincipal(org1));
        otherOrganizerToken = jwtService.generateToken(new UserPrincipal(org2));
        String partToken = jwtService.generateToken(new UserPrincipal(participant));

        Event e = new Event();
        e.setOrganizer(org1);
        e.setName("CheckIn Summit");
        e.setSlug("checkin-summit");
        e.setDescription("Testing QR check-in validation.");
        e.setCategory(EventCategory.CONFERENCES);
        e.setStartDateTime(Instant.now().plus(1, ChronoUnit.DAYS));
        e.setEndDateTime(Instant.now().plus(2, ChronoUnit.DAYS));
        e.setRegistrationDeadline(Instant.now().plus(12, ChronoUnit.HOURS));
        e.setVenue("Room 101");
        e.setEventMode(EventMode.OFFLINE);
        e.setMaxParticipants(50);
        e.setAllowIndividual(true);
        e.setStatus(EventStatus.PUBLISHED);
        e = eventRepository.save(e);
        eventId = e.getId();

        MvcResult regRes = mockMvc.perform(post("/api/registrations/individual")
                .header("Authorization", "Bearer " + partToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new IndividualRegistrationRequest(eventId, null, null, false))))
            .andExpect(status().isCreated())
            .andReturn();

        ticketCode = objectMapper.readTree(regRes.getResponse().getContentAsString())
            .get("attendees").get(0).get("ticketCode").asText();
    }

    private User saveUser(String name, String email, UserRole role) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode("Pass@1234"));
        u.setRole(role);
        return userRepository.save(u);
    }

    @Test
    void validInvalidDuplicateAndUnauthorizedCheckIn() throws Exception {
        // 1. Unauthorized organizer -> 403
        mockMvc.perform(post("/api/organizer/check-in/" + ticketCode)
                .header("Authorization", "Bearer " + otherOrganizerToken))
            .andExpect(status().isForbidden());

        // 2. Invalid ticket -> 404
        mockMvc.perform(post("/api/organizer/check-in/EP-INVALID-CODE")
                .header("Authorization", "Bearer " + organizerToken))
            .andExpect(status().isNotFound());

        // 3. Verify ticket before check-in -> 200 valid=true, alreadyCheckedIn=false
        mockMvc.perform(post("/api/organizer/check-in/verify")
                .header("Authorization", "Bearer " + organizerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CheckInVerifyRequest(ticketCode, eventId))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.valid", is(true)))
            .andExpect(jsonPath("$.alreadyCheckedIn", is(false)));

        // 4. Valid check-in -> 200
        mockMvc.perform(post("/api/organizer/check-in/" + ticketCode + "?eventId=" + eventId)
                .header("Authorization", "Bearer " + organizerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.valid", is(true)))
            .andExpect(jsonPath("$.totalCheckedInAttendees", is(1)));

        // 5. Duplicate check-in -> 409 Conflict
        mockMvc.perform(post("/api/organizer/check-in/" + ticketCode)
                .header("Authorization", "Bearer " + organizerToken))
            .andExpect(status().isConflict());
    }
}
