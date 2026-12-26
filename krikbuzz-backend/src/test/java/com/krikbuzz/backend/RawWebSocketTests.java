package com.krikbuzz.backend;

import java.net.URI;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.backend.dto.BallResponse;
import com.krikbuzz.backend.entity.Ball;
import com.krikbuzz.backend.entity.Innings;
import com.krikbuzz.backend.entity.Match;
import com.krikbuzz.backend.repository.BallRepository;
import com.krikbuzz.backend.repository.InningsRepository;
import com.krikbuzz.backend.repository.MatchRepository;
import com.krikbuzz.backend.websocket.RawMatchWebSocketHandler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
class RawWebSocketTests {
    @Autowired
    private MatchRepository matchRepository;

    @Autowired
    private InningsRepository inningsRepository;

    @Autowired
    private BallRepository ballRepository;

    @Autowired
    private RawMatchWebSocketHandler webSocketHandler;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void resetBalls() {
        ballRepository.deleteAll();
    }

    @Test
    void missedMessagesAreSentBeforeLiveMessagesInSequenceOrder() throws Exception {
        Match match = matchRepository.findById("demo").orElseThrow();
        Innings innings = inningsRepository
            .findByMatchIdAndInningsNumber("demo", 1)
            .orElseThrow();

        addBall(match, innings, 1);
        addBall(match, innings, 2);
        addBall(match, innings, 3);

        List<TextMessage> sent = new ArrayList<>();
        WebSocketSession session = mock(WebSocketSession.class);
        when(session.getId()).thenReturn("test-session");
        when(session.isOpen()).thenReturn(true);
        when(session.getUri()).thenReturn(URI.create("/ws?matchId=demo&since=1"));
        org.mockito.Mockito.doAnswer(invocation -> {
            sent.add(invocation.getArgument(0));
            return null;
        }).when(session).sendMessage(any());

        webSocketHandler.afterConnectionEstablished(session);

        webSocketHandler.broadcast(new BallResponse(
            "ball", "demo", 4L, 1, 0, 4, 4, false, true, null,
            "Boundary", Instant.now()));

        List<Long> sequence = new ArrayList<>();
        for (TextMessage message : sent) {
            JsonNode node = objectMapper.readTree(message.getPayload());
            sequence.add(node.get("seq").longValue());
            assertEquals("ball", node.get("type").textValue());
        }

        assertEquals(List.of(2L, 3L, 4L), sequence);
    }

    private void addBall(Match match, Innings innings, long seq) {
        Ball ball = new Ball();
        ball.setMatch(match);
        ball.setInnings(innings);
        ball.setSeq(seq);
        ball.setOverNumber(0);
        ball.setBallInOver((int) seq);
        ball.setRuns(1);
        ball.setWicket(false);
        ball.setLegalDelivery(true);
        ball.setCommentary("Delivery " + seq);
        ballRepository.save(ball);
    }
}
