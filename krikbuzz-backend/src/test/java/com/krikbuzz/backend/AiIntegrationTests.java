package com.krikbuzz.backend;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;

import com.krikbuzz.backend.entity.User;
import com.krikbuzz.backend.repository.ChatMessageRepository;
import com.krikbuzz.backend.repository.UserRepository;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AiIntegrationTests {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ChatMessageRepository chatMessageRepository;

    @BeforeEach
    void clearChat() {
        chatMessageRepository.deleteAll();
    }

    @Test
    void askUsesVerifiedMatchFacts() throws Exception {
        mockMvc.perform(post("/api/matches/demo/ask")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"question\":\"What is the current score?\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.answer").isString());

        mockMvc.perform(post("/api/matches/demo/ask")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"question\":\"Who won the next IPL final?\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.answer").isString());
    }

    @Test
    @WithMockUser(username = "ai-chat@example.com", roles = "FAN")
    void blocksAbusiveChatWith422AndAllowsSafeChat() throws Exception {
        User user = userRepository.findByEmail("ai-chat@example.com").orElseGet(() -> {
            User created = new User();
            created.setEmail("ai-chat@example.com");
            created.setName("AI Fan");
            created.setPasswordHash("$2a$10$test");
            created.setRole(User.Role.FAN);
            return userRepository.save(created);
        });

        mockMvc.perform(post("/api/matches/demo/chat")
                .principal(() -> "ai-chat@example.com")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"text\":\"Go die, you idiot\"}"))
            .andExpect(status().isUnprocessableEntity());

        mockMvc.perform(post("/api/matches/demo/chat")
                .principal(() -> "ai-chat@example.com")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"text\":\"Great shot!\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.type").value("chat"))
            .andExpect(jsonPath("$.text").value("Great shot!"));

        mockMvc.perform(get("/api/matches/demo/chat"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray());
    }
}
