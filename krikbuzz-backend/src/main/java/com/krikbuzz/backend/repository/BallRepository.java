package com.krikbuzz.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.krikbuzz.backend.entity.Ball;

public interface BallRepository extends JpaRepository<Ball, Long> {
    List<Ball> findByMatchIdAndSeqGreaterThanOrderBySeqAsc(String matchId, Long since);
    Optional<Ball> findTopByMatchIdOrderBySeqDesc(String matchId);
    List<Ball> findByMatchIdAndInningsIdOrderBySeqAsc(String matchId, Long inningsId);
    List<Ball> findByMatchIdAndInningsIdAndOverNumberOrderBySeqAsc(
        String matchId, Long inningsId, Integer overNumber);
}
