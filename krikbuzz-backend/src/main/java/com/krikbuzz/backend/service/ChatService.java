package com.krikbuzz.backend.service;

import java.security.Principal;
import java.time.Instant;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.krikbuzz.backend.dto.ChatResponse;
import com.krikbuzz.backend.entity.ChatMessage;
import com.krikbuzz.backend.entity.Match;
import com.krikbuzz.backend.entity.User;
import com.krikbuzz.backend.repository.ChatMessageRepository;
import com.krikbuzz.backend.repository.MatchRepository;
import com.krikbuzz.backend.repository.UserRepository;
import com.krikbuzz.backend.websocket.RawMatchWebSocketHandler;

@Service
public class ChatService {
    private final ChatMessageRepository chatRepository;
    private final MatchRepository matchRepository;
    private final UserRepository userRepository;
    private final GeminiAiService geminiAiService;
    private final RawMatchWebSocketHandler webSocketHandler;

    public ChatService(
            ChatMessageRepository chatRepository,
            MatchRepository matchRepository,
            UserRepository userRepository,
            GeminiAiService geminiAiService,
            RawMatchWebSocketHandler webSocketHandler) {
        this.chatRepository = chatRepository;
        this.matchRepository = matchRepository;
        this.userRepository = userRepository;
        this.geminiAiService = geminiAiService;
        this.webSocketHandler = webSocketHandler;
    }

    @Transactional
    public ChatResponse post(String matchId, Principal principal, String text) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Login required");
        }

        Match match = matchRepository.findById(matchId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Match not found"));
        User user = userRepository.findByEmail(principal.getName())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));

        long recent = chatRepository.countByUserIdAndCreatedAtAfter(
            user.getId(), Instant.now().minusSeconds(10));
        if (recent >= 5) {
            throw new ResponseStatusException(
                HttpStatus.TOO_MANY_REQUESTS,
                "Maximum 5 chat messages per 10 seconds");
        }

        if (isBlockedLocally(text) || geminiAiService.isExplicitlyAbusive(text)) {
            throw new ResponseStatusException(
                HttpStatus.UNPROCESSABLE_ENTITY,
                "Message blocked by chat moderation");
        }

        ChatMessage message = new ChatMessage();
        message.setMatch(match);
        message.setUser(user);
        message.setText(text.trim());
        chatRepository.save(message);

        ChatResponse response = new ChatResponse(
            message.getId(),
            matchId,
            user.getId(),
            user.getName(),
            message.getText(),
            "chat",
            message.getCreatedAt());
        webSocketHandler.broadcastChat(response);
        return response;
    }

    @Transactional(readOnly = true)
    public List<ChatResponse> history(String matchId) {
        if (!matchRepository.existsById(matchId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Match not found");
        }
        return chatRepository.findByMatchIdOrderByCreatedAtAsc(matchId)
            .stream()
            .map(message -> new ChatResponse(
                message.getId(),
                matchId,
                message.getUser().getId(),
                message.getUser().getName(),
                message.getText(),
                "chat",
                message.getCreatedAt()))
            .toList();
    }

    private boolean isBlockedLocally(String text) {
        String normalized = text.toLowerCase(java.util.Locale.ROOT);
        return normalized.matches(".*\\b(fuck|shit|bitch|asshole|bastard|slut|whore|idiot)\\b.*")
            || normalized.contains("kill you")
            || normalized.contains("go die")
            || normalized.contains("hate you");
    }
}
