package com.krikbuzz.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.krikbuzz.backend.entity.Prediction;

public interface PredictionRepository extends JpaRepository<Prediction, Long> {
    Optional<Prediction> findByUserIdAndMatchIdAndInningsAndOverNumber(
        Long userId, String matchId, Integer innings, Integer overNumber);
    List<Prediction> findByMatchId(String matchId);
    List<Prediction> findByUserIdAndMatchIdOrderByInningsAscOverNumberAsc(Long userId, String matchId);
    List<Prediction> findByMatchIdAndInningsAndOverNumber(
        String matchId, Integer innings, Integer overNumber);
}
