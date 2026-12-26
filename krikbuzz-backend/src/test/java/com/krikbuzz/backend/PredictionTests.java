package com.krikbuzz.backend;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import com.krikbuzz.backend.entity.Ball;
import com.krikbuzz.backend.entity.Innings;
import com.krikbuzz.backend.entity.Match;
import com.krikbuzz.backend.entity.Prediction;
import com.krikbuzz.backend.entity.User;
import com.krikbuzz.backend.repository.BallRepository;
import com.krikbuzz.backend.repository.InningsRepository;
import com.krikbuzz.backend.repository.LeaderboardEntryRepository;
import com.krikbuzz.backend.repository.MatchRepository;
import com.krikbuzz.backend.repository.PredictionRepository;
import com.krikbuzz.backend.repository.UserRepository;
import com.krikbuzz.backend.service.PredictionService;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("test")
class PredictionTests {
    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MatchRepository matchRepository;

    @Autowired
    private InningsRepository inningsRepository;

    @Autowired
    private BallRepository ballRepository;

    @Autowired
    private PredictionRepository predictionRepository;

    @Autowired
    private LeaderboardEntryRepository leaderboardRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private PredictionService predictionService;

    private Match match;
    private Innings innings;
    private User exactUser;
    private User adjacentUser;

    @BeforeEach
    void setup() {
        leaderboardRepository.deleteAll();
        predictionRepository.deleteAll();
        ballRepository.deleteAll();
        match = matchRepository.findById("demo").orElseThrow();
        innings = inningsRepository.findByMatchIdAndInningsNumber("demo", 1).orElseThrow();

        exactUser = createUser("exact@example.com");
        adjacentUser = createUser("adjacent@example.com");
    }

    @Test
    void scoresExactAndAdjacentBuckets() {
        Prediction exact = createPrediction(exactUser, "6-10");
        Prediction adjacent = createPrediction(adjacentUser, "11+");

        addOver(1, 2, 1, 1, 1, 2);

        predictionService.scoreCompletedOvers("demo");

        assertEquals(10, predictionRepository.findById(exact.getId()).orElseThrow()
            .getPointsAwarded());
        assertEquals(3, predictionRepository.findById(adjacent.getId()).orElseThrow()
            .getPointsAwarded());

        assertEquals(10, leaderboardRepository.findById(exactUser.getId()).orElseThrow()
            .getPoints());
        assertEquals(3, leaderboardRepository.findById(adjacentUser.getId()).orElseThrow()
            .getPoints());
    }

    @Test
    void allowsPredictionForOverZeroBeforeFirstDelivery() {
        var response = predictionService.submit(
            "demo",
            exactUser.getEmail(),
            new com.krikbuzz.backend.dto.PredictionRequest(1, 0, "6-10"));

        assertEquals(0, response.over());
        assertEquals("6-10", response.bucket());
        assertEquals(null, response.pointsAwarded());
    }

    @Test
    void rejectsDuplicatePredictionAndStartedOver() {
        Prediction exact = createPrediction(exactUser, "6-10");
        assertEquals("6-10", exact.getBucket());

        assertThrows(Exception.class, () ->
            predictionService.submit("demo", exactUser.getEmail(),
                new com.krikbuzz.backend.dto.PredictionRequest(1, 0, "6-10")));

        addOver(1, 1, 1, 1, 1, 1);
        assertThrows(Exception.class, () ->
            predictionService.submit("demo", adjacentUser.getEmail(),
                new com.krikbuzz.backend.dto.PredictionRequest(1, 0, "0-5")));
    }

    private User createUser(String email) {
        return userRepository.findByEmail(email).orElseGet(() -> {
            User user = new User();
            user.setEmail(email);
            user.setName(email);
            user.setPasswordHash(passwordEncoder.encode("password123"));
            user.setRole(User.Role.FAN);
            return userRepository.save(user);
        });
    }

    private Prediction createPrediction(User user, String bucket) {
        Prediction prediction = new Prediction();
        prediction.setUser(user);
        prediction.setMatch(match);
        prediction.setInnings(1);
        prediction.setOverNumber(0);
        prediction.setBucket(bucket);
        return predictionRepository.save(prediction);
    }

    private void addOver(int... runs) {
        long seq = ballRepository.findTopByMatchIdOrderBySeqDesc("demo")
            .map(Ball::getSeq)
            .orElse(0L);

        for (int index = 0; index < runs.length; index++) {
            Ball ball = new Ball();
            ball.setMatch(match);
            ball.setInnings(innings);
            ball.setSeq(++seq);
            ball.setOverNumber(0);
            ball.setBallInOver(index + 1);
            ball.setRuns(runs[index]);
            ball.setWicket(false);
            ball.setLegalDelivery(true);
            ballRepository.save(ball);
        }
    }
}
