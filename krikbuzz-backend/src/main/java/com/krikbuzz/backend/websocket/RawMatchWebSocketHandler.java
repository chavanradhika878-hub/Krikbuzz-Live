package com.krikbuzz.backend.websocket;

import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.backend.dto.BallResponse;
import com.krikbuzz.backend.dto.ChatResponse;
import com.krikbuzz.backend.entity.Ball;
import com.krikbuzz.backend.repository.BallRepository;

@Component
public class RawMatchWebSocketHandler extends TextWebSocketHandler {
    private final BallRepository ballRepository;
    private final ObjectMapper objectMapper;
    private final Map<String, Map<String, WebSocketSession>> sessionsByMatch =
        new ConcurrentHashMap<>();
    private final Map<String, Object> matchLocks = new ConcurrentHashMap<>();
    private final Map<String, String> matchBySession = new ConcurrentHashMap<>();

    public RawMatchWebSocketHandler(BallRepository ballRepository, ObjectMapper objectMapper) {
        this.ballRepository = ballRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String matchId = queryParameter(session.getUri(), "matchId");
        long since = parseSince(queryParameter(session.getUri(), "since"));
        if (matchId == null || matchId.isBlank()) {
            matchId = "demo";
        }

        Object lock = matchLocks.computeIfAbsent(matchId, ignored -> new Object());
        synchronized (lock) {
            sessionsByMatch
                .computeIfAbsent(matchId, ignored -> new ConcurrentHashMap<>())
                .put(session.getId(), session);
            matchBySession.put(session.getId(), matchId);

            for (Ball ball : ballRepository
                    .findByMatchIdAndSeqGreaterThanOrderBySeqAsc(matchId, since)) {
                if (session.isOpen()) {
                    send(session, toResponse(ball));
                }
            }
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        String matchId = matchBySession.remove(session.getId());
        if (matchId != null) {
            Map<String, WebSocketSession> sessions = sessionsByMatch.get(matchId);
            if (sessions != null) {
                sessions.remove(session.getId());
            }
        }
    }

    public void broadcast(BallResponse response) {
        if (response == null) {
            return;
        }

        String matchId = response.matchId();
        Object lock = matchLocks.computeIfAbsent(matchId, ignored -> new Object());
        synchronized (lock) {
            Map<String, WebSocketSession> sessions = sessionsByMatch.get(matchId);
            if (sessions == null) {
                return;
            }

            List<String> closed = new ArrayList<>();
            for (Map.Entry<String, WebSocketSession> entry : sessions.entrySet()) {
                WebSocketSession session = entry.getValue();
                if (!session.isOpen()) {
                    closed.add(entry.getKey());
                    continue;
                }
                try {
                    send(session, response);
                } catch (Exception exception) {
                    closed.add(entry.getKey());
                }
            }

            closed.forEach(sessionId -> {
                sessions.remove(sessionId);
                matchBySession.remove(sessionId);
            });
        }
    }

    public int connectedSessionCount(String matchId) {
        Map<String, WebSocketSession> sessions = sessionsByMatch.get(matchId);
        return sessions == null ? 0 : sessions.size();
    }

    public void broadcastChat(ChatResponse response) {
        if (response == null) {
            return;
        }
        Map<String, WebSocketSession> sessions = sessionsByMatch.get(response.matchId());
        if (sessions == null) {
            return;
        }
        for (WebSocketSession session : sessions.values()) {
            if (!session.isOpen()) {
                continue;
            }
            try {
                Map<String, Object> message = new HashMap<>();
                message.put("type", "chat");
                message.put("seq", 0L);
                message.put("matchId", response.matchId());
                message.put("id", response.id());
                message.put("userId", response.userId());
                message.put("userName", response.userName());
                message.put("text", response.text());
                message.put("timestamp", response.timestamp());
                session.sendMessage(new TextMessage(objectMapper.writeValueAsString(message)));
            } catch (Exception ignored) {
                // The next heartbeat or reconnect removes stale sessions.
            }
        }
    }

    private void send(WebSocketSession session, BallResponse response) throws Exception {
        Map<String, Object> message = new HashMap<>();
        message.put("type", "ball");
        message.put("seq", response.seq());
        message.put("matchId", response.matchId());
        message.put("innings", response.innings());
        message.put("over", response.over());
        message.put("ball", response.ball());
        message.put("runs", response.runs());
        message.put("wicket", response.wicket());
        message.put("legalDelivery", response.legalDelivery());
        message.put("extraType", response.extraType());
        message.put("commentary", response.commentary());
        message.put("timestamp", response.timestamp());
        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(message)));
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

    private String queryParameter(URI uri, String name) {
        if (uri == null || uri.getRawQuery() == null) {
            return null;
        }
        for (String part : uri.getRawQuery().split("&")) {
            String[] pair = part.split("=", 2);
            if (pair.length == 2 && pair[0].equals(name)) {
                return pair[1];
            }
        }
        return null;
    }

    private long parseSince(String since) {
        if (since == null) {
            return 0;
        }
        try {
            return Long.parseLong(since);
        } catch (NumberFormatException exception) {
            return 0;
        }
    }
}
