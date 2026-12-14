package com.eventpulse;

import com.eventpulse.dto.request.CancelEventRequest;
import com.eventpulse.dto.request.IndividualRegistrationRequest;
import com.eventpulse.entity.Event;
import com.eventpulse.entity.Payment;
import com.eventpulse.entity.Registration;
import com.eventpulse.entity.RegistrationAttendee;
import com.eventpulse.entity.User;
import com.eventpulse.enums.*;
import com.eventpulse.repository.*;
import com.eventpulse.security.JwtService;
import com.eventpulse.security.UserPrincipal;
import com.eventpulse.util.TicketCodeGenerator;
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
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EventCancellationAndRefundIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private EventRepository eventRepository;
    @Autowired private RegistrationRepository registrationRepository;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtService jwtService;

    private User owner;
    private User otherOrg;
    private User p1, p2, p3;
    private String ownerToken, otherOrgToken, p1Token, p2Token, p3Token;

    @BeforeEach
    void setup() {
        notificationRepository.deleteAll();
        paymentRepository.deleteAll();
        registrationRepository.deleteAll();
        eventRepository.deleteAll();
        userRepository.deleteAll();

        owner = saveUser("Owner Org", "owner@test.io", UserRole.ORGANIZER);
        otherOrg = saveUser("Other Org", "other@test.io", UserRole.ORGANIZER);
        p1 = saveUser("Participant One", "p1@test.io", UserRole.PARTICIPANT);
        p2 = saveUser("Participant Two", "p2@test.io", UserRole.PARTICIPANT);
        p3 = saveUser("Participant Three", "p3@test.io", UserRole.PARTICIPANT);

        ownerToken = jwtService.generateToken(new UserPrincipal(owner));
        otherOrgToken = jwtService.generateToken(new UserPrincipal(otherOrg));
        p1Token = jwtService.generateToken(new UserPrincipal(p1));
        p2Token = jwtService.generateToken(new UserPrincipal(p2));
        p3Token = jwtService.generateToken(new UserPrincipal(p3));
    }

    private User saveUser(String name, String email, UserRole role) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode("Pass@1234"));
        u.setRole(role);
        u.setOrganization("EventPulse Org");
        return userRepository.save(u);
    }

    private Event createPublishedEvent(int capacity, boolean paid, int pricePaise) {
        Event e = new Event();
        e.setOrganizer(owner);
        e.setName("Cancel Flow Event " + System.nanoTime());
        e.setSlug("cancel-flow-" + System.nanoTime());
        e.setDescription("Event to verify cancellation and refund tracking.");
        e.setCategory(EventCategory.WORKSHOPS);
        e.setStartDateTime(Instant.now().plus(4, ChronoUnit.DAYS));
        e.setEndDateTime(Instant.now().plus(5, ChronoUnit.DAYS));
        e.setRegistrationDeadline(Instant.now().plus(3, ChronoUnit.DAYS));
        e.setVenue("Auditorium");
        e.setEventMode(EventMode.OFFLINE);
        e.setMaxParticipants(capacity);
        e.setAllowIndividual(true);
        e.setStatus(EventStatus.PUBLISHED);
        e.setRegistrationType(paid ? EventRegistrationType.PAID : EventRegistrationType.FREE);
        e.setRegistrationFee(BigDecimal.valueOf(pricePaise).divide(BigDecimal.valueOf(100)));
        return eventRepository.save(e);
    }

    @Test
    void freeEventCancellationFlowUpdatesRegistrationsNotifiesAndBlocksDuplicates() throws Exception {
        Event freeEvent = createPublishedEvent(1, false, 0);

        // p1 registers (confirmed), p2 joins waitlist
        mockMvc.perform(post("/api/registrations/individual")
                .header("Authorization", "Bearer " + p1Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new IndividualRegistrationRequest(freeEvent.getId(), null, null, false))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status", is("REGISTERED")));

        mockMvc.perform(post("/api/registrations/individual")
                .header("Authorization", "Bearer " + p2Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new IndividualRegistrationRequest(freeEvent.getId(), null, null, true))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status", is("WAITLISTED")));

        // Mandatory cancellation reason enforced -> 400
        mockMvc.perform(post("/api/organizer/events/" + freeEvent.getId() + "/cancel")
                .header("Authorization", "Bearer " + ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CancelEventRequest("No"))))
            .andExpect(status().isBadRequest());

        // Non-owner cannot cancel event -> 403
        mockMvc.perform(post("/api/organizer/events/" + freeEvent.getId() + "/cancel")
                .header("Authorization", "Bearer " + otherOrgToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CancelEventRequest("Unauthorized attempt"))))
            .andExpect(status().isForbidden());

        // Owner cancels free event with reason -> 200
        String reason = "Main auditorium HVAC maintenance conflict.";
        mockMvc.perform(post("/api/organizer/events/" + freeEvent.getId() + "/cancel")
                .header("Authorization", "Bearer " + ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CancelEventRequest(reason))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status", is("CANCELLED")))
            .andExpect(jsonPath("$.cancellationReason", is(reason)))
            .andExpect(jsonPath("$.cancelledAt").isNotEmpty());

        // Duplicate cancellation rejected -> 409
        mockMvc.perform(post("/api/organizer/events/" + freeEvent.getId() + "/cancel")
                .header("Authorization", "Bearer " + ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CancelEventRequest("Duplicate cancel attempt"))))
            .andExpect(status().isConflict());

        // Cancelled event cannot accept new registrations -> 409
        mockMvc.perform(post("/api/registrations/individual")
                .header("Authorization", "Bearer " + p3Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new IndividualRegistrationRequest(freeEvent.getId(), null, null, false))))
            .andExpect(status().isConflict());

        // Both p1 and p2 registrations are CANCELLED with refundStatus = NOT_REQUIRED
        mockMvc.perform(get("/api/registrations/my").header("Authorization", "Bearer " + p1Token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].status", is("CANCELLED")))
            .andExpect(jsonPath("$[0].cancellationSource", is("EVENT_CANCELLED")))
            .andExpect(jsonPath("$[0].refundStatus", is("NOT_REQUIRED")))
            .andExpect(jsonPath("$[0].refundAmountPaise", is(0)));

        mockMvc.perform(get("/api/registrations/my").header("Authorization", "Bearer " + p2Token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].status", is("CANCELLED")))
            .andExpect(jsonPath("$[0].refundStatus", is("NOT_REQUIRED")));

        // Duplicate participant cancellation rejected -> 409
        long p1RegId = registrationRepository.findByUserIdOrderByCreatedAtDesc(p1.getId()).get(0).getId();
        mockMvc.perform(post("/api/registrations/" + p1RegId + "/cancel")
                .header("Authorization", "Bearer " + p1Token))
            .andExpect(status().isConflict());

        // Both participants received EVENT_CANCELLED notifications
        mockMvc.perform(get("/api/notifications").header("Authorization", "Bearer " + p1Token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].type", is("EVENT_CANCELLED")))
            .andExpect(jsonPath("$[0].message", containsString(reason)));

        mockMvc.perform(get("/api/notifications").header("Authorization", "Bearer " + p2Token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].type", is("EVENT_CANCELLED")));

        // Organizer overview reflects cancellation & refund summary
        mockMvc.perform(get("/api/organizer/overview").header("Authorization", "Bearer " + ownerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.cancelledEvents", is(1)))
            .andExpect(jsonPath("$.cancellationSummary.cancelledEventsCount", is(1)))
            .andExpect(jsonPath("$.cancellationSummary.cancelledRegistrationsCount", is(2)))
            .andExpect(jsonPath("$.cancellationSummary.refundsNotRequiredCount", is(2)))
            .andExpect(jsonPath("$.cancellationSummary.refundsPendingCount", is(0)));
    }

    @Test
    void paidEventSetsRefundPendingOnlyWhenCapturedPaymentRecordExists() throws Exception {
        Event paidEvent = createPublishedEvent(5, true, 50000);

        // Simulate existing paid registration with CAPTURED payment vs unpaid registration in DB
        Registration p1Reg = createDirectRegistration(paidEvent, p1, RegistrationStatus.REGISTERED);
        Registration p2Reg = createDirectRegistration(paidEvent, p2, RegistrationStatus.WAITLISTED);

        Payment payment = new Payment();
        payment.setRegistration(p1Reg);
        payment.setEvent(paidEvent);
        payment.setUser(p1);
        payment.setGateway("RAZORPAY");
        payment.setGatewayOrderId("order_future_1");
        payment.setGatewayPaymentId("pay_future_1");
        payment.setAmountPaise(50000L);
        payment.setCurrency("INR");
        payment.setStatus(PaymentStatus.CAPTURED);
        payment.setPaidAt(Instant.now());
        paymentRepository.save(payment);

        mockMvc.perform(post("/api/organizer/events/" + paidEvent.getId() + "/cancel")
                .header("Authorization", "Bearer " + ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CancelEventRequest("Speaker travel cancellation"))))
            .andExpect(status().isOk());

        Registration p1After = registrationRepository.findById(p1Reg.getId()).orElseThrow();
        Registration p2After = registrationRepository.findById(p2Reg.getId()).orElseThrow();

        assertEquals(RefundStatus.PENDING, p1After.getRefundStatus());
        assertEquals(50000L, p1After.getRefundAmountPaise());
        assertEquals(RefundStatus.NOT_REQUIRED, p2After.getRefundStatus());
        assertEquals(0L, p2After.getRefundAmountPaise());
    }

    private Registration createDirectRegistration(Event event, User user, RegistrationStatus status) {
        Registration r = new Registration();
        r.setEvent(event);
        r.setUser(user);
        r.setRegistrationType(RegistrationType.INDIVIDUAL);
        r.setStatus(status);
        RegistrationAttendee a = new RegistrationAttendee();
        a.setFullName(user.getFullName());
        a.setEmail(user.getEmail());
        a.setTicketCode(status == RegistrationStatus.REGISTERED ? TicketCodeGenerator.generate() : null);
        r.addAttendee(a);
        return registrationRepository.save(r);
    }
}
