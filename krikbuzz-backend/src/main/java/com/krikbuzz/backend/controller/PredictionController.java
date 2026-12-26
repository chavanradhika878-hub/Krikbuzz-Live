package com.krikbuzz.backend.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.krikbuzz.backend.dto.LeaderboardResponse;
import com.krikbuzz.backend.dto.PredictionRequest;
import com.krikbuzz.backend.dto.PredictionResponse;
import com.krikbuzz.backend.service.PredictionService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/matches/{matchId}")
public class PredictionController {
    private final PredictionService predictionService;

    public PredictionController(PredictionService predictionService) {
        this.predictionService = predictionService;
    }

    @PostMapping("/predictions")
    public PredictionResponse submit(
            @PathVariable String matchId,
            @Valid @RequestBody PredictionRequest request,
            Principal principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Login required");
        }
        return predictionService.submit(matchId, principal.getName(), request);
    }

    @GetMapping("/predictions")
    public List<PredictionResponse> history(
            @PathVariable String matchId,
            Principal principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Login required");
        }
        return predictionService.history(matchId, principal.getName());
    }

    @GetMapping("/leaderboard")
    public List<LeaderboardResponse> leaderboard(@PathVariable String matchId) {
        predictionService.scoreCompletedOvers(matchId);
        return predictionService.leaderboard(matchId);
    }
}
