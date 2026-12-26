package com.krikbuzz.backend.service;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.krikbuzz.backend.dto.BallResponse;
import com.krikbuzz.backend.entity.Ball;
import com.krikbuzz.backend.entity.Innings;
import com.krikbuzz.backend.entity.Match;
import com.krikbuzz.backend.entity.Team;
import com.krikbuzz.backend.repository.BallRepository;
import com.krikbuzz.backend.repository.InningsRepository;
import com.krikbuzz.backend.repository.MatchRepository;
import com.krikbuzz.backend.repository.TeamRepository;
import com.krikbuzz.backend.websocket.RawMatchWebSocketHandler;
import com.krikbuzz.backend.service.AsyncCommentaryService;

import jakarta.annotation.PostConstruct;

@Service
public class MatchSimulatorService {
    private static final String DEMO_MATCH_ID = "demo";

    private final MatchRepository matchRepository;
    private final TeamRepository teamRepository;
    private final InningsRepository inningsRepository;
    private final BallRepository ballRepository;
    private final RawMatchWebSocketHandler webSocketHandler;
    private final PredictionService predictionService;
    private final AsyncCommentaryService asyncCommentaryService;
    private final SecureRandom random = new SecureRandom();
    private final AtomicBoolean running = new AtomicBoolean(true);

    @Value("${simulator.enabled:true}")
    private boolean enabled;

    public MatchSimulatorService(
            MatchRepository matchRepository,
            TeamRepository teamRepository,
            InningsRepository inningsRepository,
            BallRepository ballRepository,
            RawMatchWebSocketHandler webSocketHandler,
            PredictionService predictionService,
            AsyncCommentaryService asyncCommentaryService) {
        this.matchRepository = matchRepository;
        this.teamRepository = teamRepository;
        this.inningsRepository = inningsRepository;
        this.ballRepository = ballRepository;
        this.webSocketHandler = webSocketHandler;
        this.predictionService = predictionService;
        this.asyncCommentaryService = asyncCommentaryService;
    }

    @PostConstruct
    @Transactional
    public void initializeDemoMatch() {
        if (matchRepository.existsById(DEMO_MATCH_ID)) {
            Match demo = matchRepository.findById(DEMO_MATCH_ID).orElseThrow();
            for (Ball ball : ballRepository.findByMatchIdAndSeqGreaterThanOrderBySeqAsc(DEMO_MATCH_ID, 0L)) {
                ballRepository.delete(ball);
            }
            demo.setStatus(Match.Status.LIVE);
            demo.setStartedAt(Instant.now());
            demo.setCompletedAt(null);
            matchRepository.save(demo);
            return;
        }

        Team india = findOrCreateTeam("India", "IND");
        Team australia = findOrCreateTeam("Australia", "AUS");

        Match match = new Match();
        match.setId(DEMO_MATCH_ID);
        match.setTitle("India vs Australia - Live Demo");
        match.setTeamA(india);
        match.setTeamB(australia);
        match.setStatus(Match.Status.LIVE);
        match.setStartedAt(Instant.now());
        matchRepository.save(match);

        Innings first = createInnings(match, 1, india, australia);
        createInnings(match, 2, australia, india);
        inningsRepository.save(first);
    }

    private Team findOrCreateTeam(String name, String shortName) {
        return teamRepository.findAll().stream()
            .filter(team -> team.getName().equals(name))
            .findFirst()
            .orElseGet(() -> {
                Team team = new Team();
                team.setName(name);
                team.setShortName(shortName);
                return teamRepository.save(team);
            });
    }

    private Innings createInnings(Match match, int number, Team batting, Team bowling) {
        Innings innings = new Innings();
        innings.setMatch(match);
        innings.setInningsNumber(number);
        innings.setBattingTeam(batting);
        innings.setBowlingTeam(bowling);
        return inningsRepository.save(innings);
    }

    @Scheduled(fixedDelayString = "${simulator.interval-ms:3000}")
    public void scheduledDelivery() {
        if (enabled && running.get()) {
            generateDelivery(DEMO_MATCH_ID);
        }
    }

    @Transactional
    public BallResponse generateDelivery(String matchId) {
        Match match = matchRepository.findById(matchId)
            .orElseThrow(() -> new IllegalArgumentException("Match not found: " + matchId));
        if (match.getStatus() == Match.Status.COMPLETED) {
            throw new IllegalStateException("Match has completed");
        }

        Innings current = getCurrentInnings(match);
        List<Ball> existing = ballRepository.findByMatchIdAndInningsIdOrderBySeqAsc(
            matchId, current.getId());
        long legalBalls = existing.stream().filter(Ball::getLegalDelivery).count();
        int wicketCount = (int) existing.stream().filter(Ball::getWicket).count();

        if (legalBalls >= 120 || wicketCount >= 10) {
            if (current.getInningsNumber() == 1) {
                matchRepository.save(match);
                return generateForInnings(matchRepository.findById(matchId).orElseThrow(), 2);
            }
            match.setStatus(Match.Status.COMPLETED);
            match.setCompletedAt(Instant.now());
            matchRepository.save(match);
            throw new IllegalStateException("Match has completed");
        }

        int overNumber = (int) (legalBalls / 6);
        int ballInOver = (int) (legalBalls % 6) + 1;

        double roll = random.nextDouble();
        boolean extra = roll < 0.08;
        boolean wide = extra && random.nextBoolean();
        boolean wicket = !extra && roll > 0.91;

        int runs;
        String extraType = null;
        boolean legal = true;
        if (extra) {
            runs = 1;
            legal = false;
            extraType = wide ? "wide" : "no-ball";
            ballInOver = Math.max(1, ballInOver);
        } else {
            List<Integer> outcomes = List.of(0, 0, 1, 1, 1, 2, 3, 4, 6);
            runs = outcomes.get(random.nextInt(outcomes.size()));
        }

        Long seq = ballRepository.findTopByMatchIdOrderBySeqDesc(matchId)
            .map(Ball::getSeq)
            .orElse(0L) + 1;

        Ball ball = new Ball();
        ball.setMatch(match);
        ball.setInnings(current);
        ball.setSeq(seq);
        ball.setOverNumber(overNumber);
        ball.setBallInOver(ballInOver);
        ball.setRuns(runs);
        ball.setWicket(wicket);
        ball.setLegalDelivery(legal);
        ball.setExtraType(extraType);
        ball.setCommentary(createCommentary(runs, wicket, extraType));
        ballRepository.save(ball);
        if (ball.getId() != null) {
            asyncCommentaryService.generate(ball.getId());
        }
        webSocketHandler.broadcast(toBallResponse(ball));
        predictionService.scoreCompletedOvers(matchId);

        existing = ballRepository.findByMatchIdAndInningsIdOrderBySeqAsc(matchId, current.getId());
        long updatedLegal = existing.stream().filter(Ball::getLegalDelivery).count();
        long updatedWickets = existing.stream().filter(Ball::getWicket).count();
        if (current.getInningsNumber() == 1 && (updatedLegal >= 120 || updatedWickets >= 10)) {
            return toBallResponse(ball);
        }
        if (current.getInningsNumber() == 2
                && (updatedLegal >= 120 || updatedWickets >= 10 || hasSecondInningsTarget(match, existing))) {
            match.setStatus(Match.Status.COMPLETED);
            match.setCompletedAt(Instant.now());
            matchRepository.save(match);
        }

        return toBallResponse(ball);
    }

    private BallResponse generateForInnings(Match match, int inningsNumber) {
        return generateDelivery(match.getId());
    }

    private boolean hasSecondInningsTarget(Match match, List<Ball> secondBalls) {
        Innings first = inningsRepository.findByMatchIdAndInningsNumber(match.getId(), 1)
            .orElseThrow();
        int firstRuns = ballRepository.findByMatchIdAndInningsIdOrderBySeqAsc(
            match.getId(), first.getId()).stream().mapToInt(Ball::getRuns).sum();
        int secondRuns = secondBalls.stream().mapToInt(Ball::getRuns).sum();
        return secondRuns >= firstRuns + 1;
    }

    private Innings getCurrentInnings(Match match) {
        List<Innings> innings = inningsRepository.findByMatchIdOrderByInningsNumberAsc(match.getId());
        if (innings.isEmpty()) {
            throw new IllegalStateException("Match has no innings");
        }
        if (innings.size() == 1) {
            return innings.get(0);
        }

        Innings first = innings.get(0);
        long legal = ballRepository.findByMatchIdAndInningsIdOrderBySeqAsc(
            match.getId(), first.getId()).stream().filter(Ball::getLegalDelivery).count();
        long wickets = ballRepository.findByMatchIdAndInningsIdOrderBySeqAsc(
            match.getId(), first.getId()).stream().filter(Ball::getWicket).count();

        if (legal >= 120 || wickets >= 10) {
            return innings.get(1);
        }
        return first;
    }

    private String createCommentary(int runs, boolean wicket, String extraType) {
        if (wicket) {
            return "The bowler strikes! A wicket falls.";
        }
        if ("wide".equals(extraType)) {
            return "A wide costs the bowling side an extra run.";
        }
        if ("no-ball".equals(extraType)) {
            return "No ball! The batter and batting team get a free-hit opportunity.";
        }
        if (runs == 4) {
            return "A beautiful boundary through the covers!";
        }
        if (runs == 6) {
            return "That has been launched over the boundary for six!";
        }
        if (runs == 0) {
            return "Dot ball. The batter finds no run.";
        }
        return "A quick " + runs + "-run shot keeps the scoreboard moving.";
    }

    private BallResponse toBallResponse(Ball ball) {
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

    public void stop() {
        running.set(false);
    }

    public void start() {
        running.set(true);
    }

    public boolean isRunning() {
        return running.get();
    }
}
