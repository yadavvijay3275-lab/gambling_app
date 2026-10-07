package com.gamble.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpSession;

import com.gamble.model.GameHistory;
import com.gamble.model.User;
import com.gamble.repository.GameHistoryRepository;
import com.gamble.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class HistoryServiceTest {

    @Mock
    private GameHistoryRepository gameHistoryRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private HistoryService historyService;

    private User user1;
    private User user2;
    private MockHttpSession session1;
    private MockHttpSession session2;

    @BeforeEach
    void setUp() {
        user1 = new User();
        user1.setId(1L);
        user1.setUsername("user1");

        user2 = new User();
        user2.setId(2L);
        user2.setUsername("user2");

        session1 = new MockHttpSession();
        session1.setAttribute(AuthService.SESSION_USER_ID, 1L);

        session2 = new MockHttpSession();
        session2.setAttribute(AuthService.SESSION_USER_ID, 2L);
    }

    @Test
    void testGetUserHistory_NewestRecordsFirst() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user1));

        GameHistory h1 = new GameHistory();
        h1.setId(101L);
        h1.setUser(user1);
        h1.setGameName("Slot Machine");
        h1.setBetAmount(1000L);
        h1.setResult("WIN");
        h1.setReward(2000L);
        h1.setCreatedAt(LocalDateTime.now().minusMinutes(5));

        GameHistory h2 = new GameHistory();
        h2.setId(102L);
        h2.setUser(user1);
        h2.setGameName("Three Cups");
        h2.setBetAmount(500L);
        h2.setResult("LOSS");
        h2.setReward(0L);
        h2.setCreatedAt(LocalDateTime.now().minusMinutes(1)); // newer

        // Repository returns newest first
        when(gameHistoryRepository.findByUserOrderByCreatedAtDesc(user1))
                .thenReturn(List.of(h2, h1));

        List<Map<String, Object>> result = historyService.getUserHistory(session1);

        assertEquals(2, result.size());
        assertEquals("Three Cups", result.get(0).get("gameName"));
        assertEquals("Slot Machine", result.get(1).get("gameName"));
        verify(gameHistoryRepository).findByUserOrderByCreatedAtDesc(user1);
    }

    @Test
    void testGetHistoryById_SuccessOwner() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user1));

        GameHistory h = new GameHistory();
        h.setId(101L);
        h.setUser(user1);
        h.setGameName("Slot Machine");
        h.setBetAmount(1000L);
        h.setResult("WIN");
        h.setReward(2000L);

        when(gameHistoryRepository.findById(101L)).thenReturn(Optional.of(h));

        Map<String, Object> result = historyService.getHistoryById(session1, 101L);

        assertEquals(101L, result.get("id"));
        assertEquals("Slot Machine", result.get("gameName"));
        assertEquals(1000L, result.get("betAmount"));
        assertEquals("WIN", result.get("result"));
        assertEquals(2000L, result.get("reward"));
    }

    @Test
    void testGetHistoryById_UserIsolationDenied() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(user2));

        // Record belongs to user1
        GameHistory h = new GameHistory();
        h.setId(101L);
        h.setUser(user1);
        h.setGameName("Slot Machine");
        h.setBetAmount(1000L);

        when(gameHistoryRepository.findById(101L)).thenReturn(Optional.of(h));

        // User2 attempts to view record 101
        SecurityException ex = assertThrows(SecurityException.class, () -> {
            historyService.getHistoryById(session2, 101L);
        });

        assertEquals("Access denied: You are not authorized to view this record.", ex.getMessage());
    }

    @Test
    void testGetHistoryById_NotFound() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user1));
        when(gameHistoryRepository.findById(999L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            historyService.getHistoryById(session1, 999L);
        });

        assertEquals("History record not found.", ex.getMessage());
    }

    @Test
    void testGetUserHistory_Unauthenticated() {
        MockHttpSession emptySession = new MockHttpSession();

        assertThrows(SecurityException.class, () -> historyService.getUserHistory(emptySession));
    }
}

