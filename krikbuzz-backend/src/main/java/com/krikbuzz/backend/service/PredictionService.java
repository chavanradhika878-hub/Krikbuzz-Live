package com.krikbuzz.backend.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.krikbuzz.backend.dto.LeaderboardResponse;
import com.krikbuzz.backend.dto.PredictionRequest;
import com.krikbuzz.backend.dto.PredictionResponse;
import com.krikbuzz.backend.entity.Ball;
import com.krikbuzz.backend.entity.Innings;
import com.krikbuzz.backend.entity.LeaderboardEntry;
import com.krikbuzz.backend.entity.Prediction;
import com.krikbuzz.backend.entity.User;
import com.krikbuzz.backend.repository.BallRepository;
import com.krikbuzz.backend.repository.InningsRepository;
import com.krikbuzz.backend.repository.LeaderboardEntryRepository;
import com.krikbuzz.backend.repository.MatchRepository;
import com.krikbuzz.backend.repository.PredictionRepository;
import com.krikbuzz.backend.repository.UserRepository;

@Service
public class PredictionService {
    private final MatchRepository matchRepository;
    private final InningsRepository inningsRepository;
    private final BallRepository ballRepository;
    private final PredictionRepository predictionRepository;
    private final LeaderboardEntryRepository leaderboardRepository;
    private final UserRepository userRepository;

    public PredictionService(
            MatchRepository matchRepository,
            InningsRepository inningsRepository,
            BallRepository ballRepository,
            PredictionRepository predictionRepository,
            LeaderboardEntryRepository leaderboardRepository,
            UserRepository userRepository) {
        this.matchRepository = matchRepository;
        this.inningsRepository = inningsRepository;
        this.ballRepository = ballRepository;
        this.predictionRepository = predictionRepository;
        this.leaderboardRepository = leaderboardRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public PredictionResponse submit(String matchId, String email, PredictionRequest request) {
        if (!matchRepository.existsById(matchId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Match not found");
        }

        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));

        Innings innings = inningsRepository
            .findByMatchIdAndInningsNumber(matchId, request.innings())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Innings not found"));

        boolean overStarted = !ballRepository
            .findByMatchIdAndInningsIdAndOverNumberOrderBySeqAsc(
                matchId, innings.getId(), request.over())
            .isEmpty();

        if (overStarted) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Predictions are locked once the over starts");
        }

        if (predictionRepository.findByUserIdAndMatchIdAndInningsAndOverNumber(
                user.getId(), matchId, request.innings(), request.over()).isPresent()) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "One prediction is allowed per over");
        }

        Prediction prediction = new Prediction();
        prediction.setUser(user);
        prediction.setMatch(matchRepository.findById(matchId).orElseThrow());
        prediction.setInnings(request.innings());
        prediction.setOverNumber(request.over());
        prediction.setBucket(request.bucket());
        predictionRepository.save(prediction);

        return toResponse(prediction);
    }

    @Transactional(readOnly = true)
    public List<PredictionResponse> history(String matchId, String email) {
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));

        return predictionRepository
            .findByUserIdAndMatchIdOrderByInningsAscOverNumberAsc(user.getId(), matchId)
            .stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional
    public void scoreCompletedOvers(String matchId) {
        for (Innings innings : inningsRepository.findByMatchIdOrderByInningsNumberAsc(matchId)) {
            for (int over = 0; over < 20; over++) {
                List<Prediction> predictions = predictionRepository
                    .findByMatchIdAndInningsAndOverNumber(matchId, innings.getInningsNumber(), over);
                if (predictions.isEmpty()) {
                    continue;
                }

                boolean alreadyScored = predictions.stream()
                    .anyMatch(prediction -> prediction.getPointsAwarded() != null);
                if (alreadyScored) {
                    continue;
                }

                List<Ball> overBalls = ballRepository
                    .findByMatchIdAndInningsIdAndOverNumberOrderBySeqAsc(
                        matchId, innings.getId(), over);
                long legalBalls = overBalls.stream()
                    .filter(Ball::getLegalDelivery)
                    .count();
                if (legalBalls < 6) {
                    continue;
                }

                int runs = overBalls.stream().mapToInt(Ball::getRuns).sum();
                int actualIndex = bucketIndex(runs);

                for (Prediction prediction : predictions) {
                    int predictedIndex = bucketIndex(prediction.getBucket());
                    int distance = Math.abs(actualIndex - predictedIndex);
                    int points = distance == 0 ? 10 : distance == 1 ? 3 : 0;
                    prediction.setPointsAwarded(points);
                    predictionRepository.save(prediction);

                    if (points > 0) {
                        LeaderboardEntry entry = leaderboardRepository
                            .findById(prediction.getUser().getId())
                            .orElseGet(() -> {
                                LeaderboardEntry newEntry = new LeaderboardEntry();
                                newEntry.setUser(prediction.getUser());
                                newEntry.setPoints(0);
                                return newEntry;
                            });
                        entry.addPoints(points);
                        leaderboardRepository.save(entry);
                    }
                }
            }
        }
    }

    public int bucketIndex(String bucket) {
        return switch (bucket) {
            case "0-5" -> 0;
            case "6-10" -> 1;
            case "11+" -> 2;
            default -> throw new IllegalArgumentException("Unknown prediction bucket");
        };
    }

    public int bucketIndex(int runs) {
        if (runs <= 5) {
            return 0;
        }
        if (runs <= 10) {
            return 1;
        }
        return 2;
    }

    @Transactional(readOnly = true)
    public List<LeaderboardResponse> leaderboard(String matchId) {
        List<LeaderboardEntry> entries = leaderboardRepository
            .findAllByOrderByPointsDesc();
        List<LeaderboardResponse> response = new ArrayList<>();
        int rank = 1;
        for (LeaderboardEntry entry : entries) {
            response.add(new LeaderboardResponse(
                rank++,
                entry.getUser().getId(),
                entry.getUser().getName(),
                entry.getUser().getEmail(),
                entry.getPoints()));
        }
        return response;
    }

    private PredictionResponse toResponse(Prediction prediction) {
        return new PredictionResponse(
            prediction.getId(),
            prediction.getInnings(),
            prediction.getOverNumber(),
            prediction.getBucket(),
            prediction.getPointsAwarded(),
            prediction.getCreatedAt());
    }
}
