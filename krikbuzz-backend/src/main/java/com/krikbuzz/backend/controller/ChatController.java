package com.krikbuzz.backend.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.krikbuzz.backend.dto.ChatRequest;
import com.krikbuzz.backend.dto.ChatResponse;
import com.krikbuzz.backend.service.ChatService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/matches")
public class ChatController {
    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping("/{id}/chat")
    public ChatResponse post(
            @PathVariable String id,
            @Valid @RequestBody ChatRequest request,
            Principal principal) {
        return chatService.post(id, principal, request.text());
    }

    @GetMapping("/{id}/chat")
    public List<ChatResponse> history(@PathVariable String id) {
        return chatService.history(id);
    }
}
