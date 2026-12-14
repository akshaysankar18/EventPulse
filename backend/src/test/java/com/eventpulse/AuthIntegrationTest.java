package com.eventpulse;

import com.eventpulse.dto.request.LoginRequest;
import com.eventpulse.dto.request.RegisterRequest;
import com.eventpulse.enums.UserRole;
import com.eventpulse.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;

    @BeforeEach
    void setup() {
        userRepository.deleteAll();
    }

    @Test
    void registerLoginAndRoleProtectionFlow() throws Exception {
        // 1. Participant registration assigns PARTICIPANT role (including raw frontend JSON shape without phone/bio/role)
        String rawParticipantJson = """
            {"fullName":"Alice Dev","email":"alice@test.io","password":"Secret@123","organization":"CS Dept"}
            """;
        MvcResult regRes = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(rawParticipantJson))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.user.role", is("PARTICIPANT")))
            .andExpect(jsonPath("$.accessToken").isNotEmpty())
            .andReturn();

        String participantToken = objectMapper.readTree(regRes.getResponse().getContentAsString())
            .get("accessToken").asText();

        // 2. Successful participant login
        LoginRequest loginReq = new LoginRequest("alice@test.io", "Secret@123");
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginReq)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.user.email", is("alice@test.io")))
            .andExpect(jsonPath("$.user.role", is("PARTICIPANT")));

        // 3. Invalid credentials -> 401
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new LoginRequest("alice@test.io", "WrongPass"))))
            .andExpect(status().isUnauthorized());

        // 4. Protected endpoints without token -> 401
        mockMvc.perform(get("/api/auth/me"))
            .andExpect(status().isUnauthorized());

        // 5. Participant accessing organizer endpoint -> 403
        mockMvc.perform(get("/api/organizer/overview")
                .header("Authorization", "Bearer " + participantToken))
            .andExpect(status().isForbidden());

        // 6. Organizer registration without organization name -> 400
        RegisterRequest invalidOrgReq = new RegisterRequest(
            "Org Lead", "org-missing@test.io", "OrgPass@123", "  ", null, null, UserRole.ORGANIZER
        );
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidOrgReq)))
            .andExpect(status().isBadRequest());

        // 7. Organizer registration with exact frontend JSON payload (no phone/bio, role=ORGANIZER) -> 201 ORGANIZER role
        String rawOrganizerJson = """
            {"fullName":"Org Lead","email":"org@test.io","password":"OrgPass@123","organization":"ACM Tech Guild","role":"ORGANIZER"}
            """;
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(rawOrganizerJson))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.user.role", is("ORGANIZER")))
            .andExpect(jsonPath("$.user.organization", is("ACM Tech Guild")));

        // 8. Organizer login and access to organizer dashboard API -> 200
        MvcResult orgLogin = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new LoginRequest("org@test.io", "OrgPass@123"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.user.role", is("ORGANIZER")))
            .andReturn();
        String orgToken = objectMapper.readTree(orgLogin.getResponse().getContentAsString())
            .get("accessToken").asText();

        mockMvc.perform(get("/api/organizer/overview")
                .header("Authorization", "Bearer " + orgToken))
            .andExpect(status().isOk());
    }
}
