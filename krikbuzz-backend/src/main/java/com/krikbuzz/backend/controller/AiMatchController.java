package com.krikbuzz.backend.controller;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.krikbuzz.backend.dto.AskRequest;
import com.krikbuzz.backend.dto.AskResponse;
import com.krikbuzz.backend.service.AiMatchService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/matches")
public class AiMatchController {
    private final AiMatchService aiMatchService;

    public AiMatchController(AiMatchService aiMatchService) {
        this.aiMatchService = aiMatchService;
    }

    @PostMapping("/{id}/ask")
    public AskResponse ask(
            @PathVariable String id,
            @Valid @RequestBody AskRequest request) {
        return new AskResponse(aiMatchService.ask(id, request.question()));
    }
}
