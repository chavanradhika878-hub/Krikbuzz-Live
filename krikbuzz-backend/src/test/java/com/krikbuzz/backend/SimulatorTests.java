package com.krikbuzz.backend;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.krikbuzz.backend.dto.ScoreboardResponse;
import com.krikbuzz.backend.entity.Ball;
import com.krikbuzz.backend.entity.Innings;
import com.krikbuzz.backend.entity.Match;
import com.krikbuzz.backend.repository.BallRepository;
import com.krikbuzz.backend.repository.InningsRepository;
import com.krikbuzz.backend.repository.MatchRepository;
import com.krikbuzz.backend.service.MatchSimulatorService;
import com.krikbuzz.backend.service.ScoreboardService;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class SimulatorTests {
    @Autowired
    private MatchRepository matchRepository;

    @Autowired
    private InningsRepository inningsRepository;

    @Autowired
    private BallRepository ballRepository;

    @Autowired
    private ScoreboardService scoreboardService;

    @Autowired
    private MatchSimulatorService simulatorService;

    @BeforeEach
    void resetDemoBalls() {
        Match match = matchRepository.findById("demo").orElseThrow();
        ballRepository.deleteAll();
        match.setStatus(Match.Status.LIVE);
        match.setStartedAt(Instant.now());
        match.setCompletedAt(null);
        matchRepository.save(match);
    }

    @Test
    void scoreboardCountsLegalBallsExtrasAndWickets() {
        Match match = matchRepository.findById("demo").orElseThrow();
        Innings innings = inningsRepository
            .findByMatchIdAndInningsNumber("demo", 1)
            .orElseThrow();

        addBall(match, innings, 1, 0, 1, 4, true, false, null);
        addBall(match, innings, 2, 0, 2, 1, true, false, null);
        addBall(match, innings, 3, 0, 3, 1, false, false, "wide");
        addBall(match, innings, 4, 0, 3, 6, true, false, null);
        addBall(match, innings, 5, 0, 4, 0, true, true, null);
        addBall(match, innings, 6, 0, 5, 2, true, false, null);

        ScoreboardResponse score = scoreboardService.calculate("demo");

        assertEquals(14, score.runs());
        assertEquals(1, score.wickets());
        assertEquals(0, score.overs());
        assertEquals(5, score.ballsInOver());
        assertEquals("0.5", score.oversDisplay());
        assertEquals(16.8, score.runRate());
    }

    @Test
    void generatedDeliveryHasValidSequenceAndStoredExtraState() {
        var ball = simulatorService.generateDelivery("demo");

        assertTrue(ball.seq() >= 1);
        assertEquals("ball", ball.type());
        assertEquals("demo", ball.matchId());
        assertTrue(ball.runs() >= 0);
        assertFalse(ball.legalDelivery() == null);
    }

    private void addBall(
            Match match,
            Innings innings,
            long seq,
            int over,
            int ballInOver,
            int runs,
            boolean legal,
            boolean wicket,
            String extraType) {
        Ball ball = new Ball();
        ball.setMatch(match);
        ball.setInnings(innings);
        ball.setSeq(seq);
        ball.setOverNumber(over);
        ball.setBallInOver(ballInOver);
        ball.setRuns(runs);
        ball.setLegalDelivery(legal);
        ball.setWicket(wicket);
        ball.setExtraType(extraType);
        ball.setCommentary("Test delivery");
        ballRepository.save(ball);
    }
}
