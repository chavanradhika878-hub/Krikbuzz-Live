package com.krikbuzz.backend;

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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.backend.entity.User;
import com.krikbuzz.backend.repository.UserRepository;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthApiTests {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void clearUsers() {
        userRepository.deleteAll();
    }

    @Test
    void signupReturnsJwtAndFanUser() throws Exception {
        mockMvc.perform(post("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email":"fan@example.com","password":"password123","name":"Fan"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").isNotEmpty())
            .andExpect(jsonPath("$.user.email").value("fan@example.com"))
            .andExpect(jsonPath("$.user.role").value("FAN"));
    }

    @Test
    void duplicateSignupIsConflict() throws Exception {
        String body = """
            {"email":"fan@example.com","password":"password123","name":"Fan"}
            """;
        mockMvc.perform(post("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isConflict());
    }

    @Test
    void loginRejectsWrongPassword() throws Exception {
        mockMvc.perform(post("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email":"fan@example.com","password":"password123","name":"Fan"}
                    """))
            .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email":"fan@example.com","password":"wrong-password"}
                    """))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void adminEndpointAcceptsAdminAndRejectsFan() throws Exception {
        User fan = new User();
        fan.setEmail("fan@example.com");
        fan.setName("Fan");
        fan.setPasswordHash(passwordEncoder.encode("password123"));
        fan.setRole(User.Role.FAN);
        userRepository.save(fan);

        User admin = new User();
        admin.setEmail("admin@example.com");
        admin.setName("Admin");
        admin.setPasswordHash(passwordEncoder.encode("password123"));
        admin.setRole(User.Role.ADMIN);
        userRepository.save(admin);

        String fanToken = loginToken("fan@example.com");
        mockMvc.perform(post("/api/matches/demo/simulate")
                .header("Authorization", "Bearer " + fanToken))
            .andExpect(status().isForbidden());

        String adminToken = loginToken("admin@example.com");
        mockMvc.perform(post("/api/matches/demo/simulate")
                .header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.type").value("ball"))
            .andExpect(jsonPath("$.matchId").value("demo"));
    }

    private String loginToken(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.createObjectNode()
                    .put("email", email)
                    .put("password", "password123")
                    .toString()))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return body.get("token").textValue();
    }
}
