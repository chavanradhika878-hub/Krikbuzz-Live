package com.krikbuzz.backend.controller;

import java.util.List;
import java.util.Map;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.transaction.annotation.Transactional;

import com.krikbuzz.backend.dto.BallResponse;
import com.krikbuzz.backend.dto.ScoreboardResponse;
import com.krikbuzz.backend.entity.Ball;
import com.krikbuzz.backend.entity.Match;
import com.krikbuzz.backend.repository.BallRepository;
import com.krikbuzz.backend.repository.MatchRepository;
import com.krikbuzz.backend.service.MatchSimulatorService;
import com.krikbuzz.backend.service.ScoreboardService;

@RestController
@RequestMapping("/api/matches")
public class MatchController {
    private final MatchRepository matchRepository;
    private final BallRepository ballRepository;
    private final ScoreboardService scoreboardService;
    private final MatchSimulatorService simulatorService;

    public MatchController(
            MatchRepository matchRepository,
            BallRepository ballRepository,
            ScoreboardService scoreboardService,
            MatchSimulatorService simulatorService) {
        this.matchRepository = matchRepository;
        this.ballRepository = ballRepository;
        this.scoreboardService = scoreboardService;
        this.simulatorService = simulatorService;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<Match> matches() {
        return matchRepository.findAll();
    }

    @GetMapping("/{id}")
    public ScoreboardResponse scoreboard(@PathVariable String id) {
        return scoreboardService.calculate(id);
    }

    @GetMapping("/{id}/balls")
    @Transactional(readOnly = true)
    public Map<String, List<BallResponse>> balls(
            @PathVariable String id,
            @RequestParam(defaultValue = "0") long since) {
        List<BallResponse> balls = ballRepository
            .findByMatchIdAndSeqGreaterThanOrderBySeqAsc(id, since)
            .stream()
            .map(this::toResponse)
            .toList();
        return Map.of("balls", balls);
    }

    @PostMapping("/{id}/simulate")
    @PreAuthorize("hasRole('ADMIN')")
    public BallResponse simulate(@PathVariable String id) {
        return simulatorService.generateDelivery(id);
    }

    @PostMapping("/{id}/simulator/start")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> startSimulator(@PathVariable String id) {
        if (!"demo".equals(id)) {
            throw new IllegalArgumentException("Simulator is available only for the demo match");
        }
        simulatorService.start();
        return Map.of("matchId", id, "running", true);
    }

    @PostMapping("/{id}/simulator/stop")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> stopSimulator(@PathVariable String id) {
        if (!"demo".equals(id)) {
            throw new IllegalArgumentException("Simulator is available only for the demo match");
        }
        simulatorService.stop();
        return Map.of("matchId", id, "running", false);
    }

    private BallResponse toResponse(Ball ball) {
        return new BallResponse(
            "ball",
            ball.getMatch().getId(),
            ball.getSeq(),
            ball.getInnings().getInningsNumber(),
            ball.getOverNumber(),
            ball.getBallInOver(),
            ball.getRuns(),
            ball.getWicket(),
            ball.getLegalDelivery(),
            ball.getExtraType(),
            ball.getCommentary(),
            ball.getCreatedAt());
    }
}
