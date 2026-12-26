package com.krikbuzz.backend.service;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.krikbuzz.backend.entity.Ball;
import com.krikbuzz.backend.repository.BallRepository;

@Service
public class AsyncCommentaryService {
    private final BallRepository ballRepository;
    private final GeminiAiService geminiAiService;

    public AsyncCommentaryService(
            BallRepository ballRepository,
            GeminiAiService geminiAiService) {
        this.ballRepository = ballRepository;
        this.geminiAiService = geminiAiService;
    }

    @Async
    @Transactional
    public void generate(Long ballId) {
        ballRepository.findById(ballId).ifPresent(ball -> {
            String facts = "Delivery: "
                + ball.getRuns() + " runs"
                + (ball.getWicket() ? ", wicket" : "")
                + (ball.getExtraType() != null ? ", extra " + ball.getExtraType() : "")
                + ", innings " + ball.getInnings().getInningsNumber();

            String aiLine = geminiAiService.generateCommentary(facts);
            if (aiLine != null && aiLine.length() <= 500) {
                ball.setCommentary(aiLine.strip());
                ballRepository.save(ball);
            }
        });
    }
}
