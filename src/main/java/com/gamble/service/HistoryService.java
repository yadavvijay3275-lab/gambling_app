package com.gamble.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.gamble.model.GameHistory;
import com.gamble.model.User;
import com.gamble.repository.GameHistoryRepository;
import com.gamble.repository.UserRepository;

import jakarta.servlet.http.HttpSession;

@Service
public class HistoryService {

    private final GameHistoryRepository gameHistoryRepository;
    private final UserRepository userRepository;

    public HistoryService(GameHistoryRepository gameHistoryRepository, UserRepository userRepository) {
        this.gameHistoryRepository = gameHistoryRepository;
        this.userRepository = userRepository;
    }

    /**
     * Retrieve the currently logged in User entity from the active HttpSession.
     * Throws SecurityException if no session or user is found.
     */
    public User getLoggedInUser(HttpSession session) {
        if (session == null) {
            throw new SecurityException("User is not authenticated. Please log in first.");
        }

        Long userId = (Long) session.getAttribute(AuthService.SESSION_USER_ID);
        if (userId == null) {
            throw new SecurityException("User is not authenticated. Please log in first.");
        }

        return userRepository.findById(userId)
                .orElseThrow(() -> new SecurityException("Authenticated user not found in the system."));
    }

    /**
     * Fetch all history records for the authenticated user, sorted newest first.
     */
    public List<Map<String, Object>> getUserHistory(HttpSession session) {
        User user = getLoggedInUser(session);
        List<GameHistory> histories = gameHistoryRepository.findByUserOrderByCreatedAtDesc(user);
        return histories.stream()
                .map(this::formatHistory)
                .collect(Collectors.toList());
    }

    /**
     * Fetch a specific history record by ID, ensuring user isolation.
     * If the record does not belong to the user, throws SecurityException or IllegalArgumentException.
     */
    public Map<String, Object> getHistoryById(HttpSession session, Long historyId) {
        User user = getLoggedInUser(session);

        GameHistory history = gameHistoryRepository.findById(historyId)
                .orElseThrow(() -> new IllegalArgumentException("History record not found."));

        // User isolation check: ensure record belongs to the logged-in user
        if (!history.getUser().getId().equals(user.getId())) {
            throw new SecurityException("Access denied: You are not authorized to view this record.");
        }

        return formatHistory(history);
    }

    private Map<String, Object> formatHistory(GameHistory history) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", history.getId());
        map.put("gameName", history.getGameName());
        map.put("betAmount", history.getBetAmount());
        map.put("result", history.getResult());
        map.put("reward", history.getReward());
        map.put("createdAt", history.getCreatedAt());
        return map;
    }
}

