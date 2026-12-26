package com.krikbuzz.backend.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.krikbuzz.backend.dto.ScoreboardResponse;
import com.krikbuzz.backend.entity.Ball;
import com.krikbuzz.backend.entity.Innings;
import com.krikbuzz.backend.entity.Match;
import com.krikbuzz.backend.repository.BallRepository;
import com.krikbuzz.backend.repository.InningsRepository;
import com.krikbuzz.backend.repository.MatchRepository;

@Service
public class ScoreboardService {
    private final MatchRepository matchRepository;
    private final InningsRepository inningsRepository;
    private final BallRepository ballRepository;

    public ScoreboardService(
            MatchRepository matchRepository,
            InningsRepository inningsRepository,
            BallRepository ballRepository) {
        this.matchRepository = matchRepository;
        this.inningsRepository = inningsRepository;
        this.ballRepository = ballRepository;
    }

    @Transactional(readOnly = true)
    public ScoreboardResponse calculate(String matchId) {
        Match match = matchRepository.findById(matchId)
            .orElseThrow(() -> new IllegalArgumentException("Match not found: " + matchId));

        List<Innings> inningsList = inningsRepository.findByMatchIdOrderByInningsNumberAsc(matchId);
        if (inningsList.isEmpty()) {
            throw new IllegalArgumentException("Match has no innings");
        }

        Innings current = inningsList.stream()
            .filter(innings -> innings.getInningsNumber().equals(matchStatusInnings(match)))
            .findFirst()
            .orElse(inningsList.get(inningsList.size() - 1));

        List<Ball> balls = ballRepository.findByMatchIdAndInningsIdOrderBySeqAsc(
            matchId, current.getId());

        int runs = balls.stream().mapToInt(Ball::getRuns).sum();
        int wickets = (int) balls.stream().filter(Ball::getWicket).count();
        long legalBalls = balls.stream().filter(Ball::getLegalDelivery).count();
        int overs = (int) (legalBalls / 6);
        int ballsInOver = (int) (legalBalls % 6);
        double runRate = legalBalls == 0 ? 0.0 : runs * 6.0 / legalBalls;

        Integer target = null;
        Integer runsRequired = null;
        if (inningsList.size() > 1) {
            Innings first = inningsList.stream()
                .filter(innings -> innings.getInningsNumber() == 1)
                .findFirst()
                .orElseThrow();
            int firstRuns = ballRepository
                .findByMatchIdAndInningsIdOrderBySeqAsc(matchId, first.getId())
                .stream()
                .mapToInt(Ball::getRuns)
                .sum();
            target = firstRuns + 1;
            runsRequired = Math.max(0, target - runs);
        }

        return new ScoreboardResponse(
            matchId,
            match.getStatus().name(),
            current.getInningsNumber(),
            current.getBattingTeam().getName(),
            current.getBowlingTeam().getName(),
            runs,
            wickets,
            overs,
            ballsInOver,
            overs + "." + ballsInOver,
            Math.round(runRate * 100.0) / 100.0,
            Math.max(0, 120 - (int) legalBalls),
            target,
            runsRequired);
    }

    private int matchStatusInnings(Match match) {
        if (match.getStatus() == Match.Status.COMPLETED) {
            return 2;
        }
        List<Innings> innings = inningsRepository.findByMatchIdOrderByInningsNumberAsc(match.getId());
        if (innings.size() < 2) {
            return 1;
        }
        boolean secondInningsStarted = !ballRepository
            .findByMatchIdAndInningsIdOrderBySeqAsc(match.getId(), innings.get(1).getId())
            .isEmpty();
        return secondInningsStarted ? 2 : 1;
    }
}
