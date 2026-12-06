package com.gamble.service;

import com.gamble.model.GameHistory;
import com.gamble.model.User;
import com.gamble.repository.GameHistoryRepository;
import com.gamble.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpSession;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GameServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private GameHistoryRepository gameHistoryRepository;

    @InjectMocks
    private GameService gameService;

    private User testUser;
    private MockHttpSession session;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(1L);
        testUser.setUsername("testplayer");
        testUser.setBalance(50000L);

        session = new MockHttpSession();
        session.setAttribute(AuthService.SESSION_USER_ID, 1L);
    }

    @Test
    void testGetBalance_Success() {
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(testUser));

        Long balance = gameService.getBalance(session);

        assertEquals(50000L, balance);
        verify(userRepository).findByIdForUpdate(1L);
    }

    @Test
    void testGetBalanceDoesNotRefillBeforeDeadline() {
        Instant deadline = Instant.now().plusSeconds(3600);
        testUser.setBalance(0L);
        testUser.setNextRefillAt(deadline);
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(testUser));

        assertEquals(0L, gameService.getBalance(session));
        assertEquals(deadline, testUser.getNextRefillAt());
    }

    @Test
    void testGetBalanceRefillsOnceAfterDeadline() {
        testUser.setBalance(0L);
        testUser.setNextRefillAt(Instant.now().minusSeconds(1));
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(testUser));

        assertEquals(50000L, gameService.getBalance(session));
        assertEquals(null, testUser.getNextRefillAt());
        verify(userRepository).save(testUser);
    }

    @Test
    void testGetBalance_Unauthenticated() {
        MockHttpSession emptySession = new MockHttpSession();

        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class, () -> {
            gameService.getBalance(emptySession);
        });

        assertEquals("User is not authenticated. Please log in first.", thrown.getMessage());
    }

    @Test
    void testValidateBet_InvalidAmounts() {
        assertThrows(IllegalArgumentException.class, () -> gameService.validateBet(testUser, 0L));
        assertThrows(IllegalArgumentException.class, () -> gameService.validateBet(testUser, -50L));
        assertThrows(IllegalArgumentException.class, () -> gameService.validateBet(testUser, null));
    }

    @Test
    void testValidateBet_InsufficientBalance() {
        assertThrows(IllegalArgumentException.class, () -> gameService.validateBet(testUser, 60000L));
    }

    @Test
    void testDeductBet_Success() {
        Long remainingBalance = gameService.deductBet(testUser, 5000L);

        assertEquals(45000L, remainingBalance);
        assertEquals(45000L, testUser.getBalance());
        verify(userRepository).save(testUser);
    }

    @Test
    void testAddReward_Success() {
        Long newBalance = gameService.addReward(testUser, 10000L);

        assertEquals(60000L, newBalance);
        assertEquals(60000L, testUser.getBalance());
        verify(userRepository).save(testUser);
    }

    @Test
    void testAddReward_NegativeFails() {
        assertThrows(IllegalArgumentException.class, () -> gameService.addReward(testUser, -100L));
    }

    @Test
    @SuppressWarnings("unchecked")
    void testPlaySlot_SuccessMultipleSpins() {
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(testUser));

        for (int i = 0; i < 5; i++) {
            long balanceBefore = testUser.getBalance();
            long bet = 1000L;

            Map<String, Object> result = gameService.playSlot(session, bet);

            assertEquals("Slot Machine", result.get("game"));
            assertNotNull(result.get("symbols"));
            List<String> symbols = (List<String>) result.get("symbols");
            assertEquals(3, symbols.size());

            for (String sym : symbols) {
                assertTrue(GameService.SLOT_SYMBOLS.contains(sym));
            }

            String outcome = (String) result.get("result");
            Long reward = (Long) result.get("reward");
            Long finalBalance = (Long) result.get("balance");

            if ("WIN".equals(outcome)) {
                assertTrue(reward > 0);
                assertEquals(balanceBefore - bet + reward, finalBalance);
            } else {
                assertEquals("LOSS", outcome);
                assertEquals(0L, reward);
                assertEquals(balanceBefore - bet, finalBalance);
            }
        }

        // Verify history records were saved
        verify(gameHistoryRepository, atLeastOnce()).save(any(GameHistory.class));
    }

    @Test
    void testPlaySlot_HistoryDetailsSaved() {
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(testUser));

        gameService.playSlot(session, 1000L);

        ArgumentCaptor<GameHistory> captor = ArgumentCaptor.forClass(GameHistory.class);
        verify(gameHistoryRepository).save(captor.capture());

        GameHistory savedHistory = captor.getValue();
        assertEquals(testUser, savedHistory.getUser());
        assertEquals("Slot Machine", savedHistory.getGameName());
        assertEquals(1000L, savedHistory.getBetAmount());
        assertNotNull(savedHistory.getResult());
        assertNotNull(savedHistory.getReward());
    }

    @Test
    void testPlaySlot_InsufficientBalanceFails() {
        testUser.setBalance(500L);
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(testUser));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            gameService.playSlot(session, 1000L);
        });

        assertEquals("Insufficient virtual credits to place this bet.", ex.getMessage());
    }

    @Test
    void testPlayGuessNumber_CorrectGuessWins() {
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(testUser));

        // We run until we get a win or test multiple times to verify win scenario behavior
        // Since Random generates 1 to 10, run loop
        boolean sawWin = false;
        for (int i = 0; i < 50; i++) {
            testUser.setBalance(50000L);
            Map<String, Object> result = gameService.playGuessNumber(session, 1000L, 5);

            assertEquals("Guess the Number", result.get("game"));
            assertEquals(5, result.get("guess"));
            Integer winningNumber = (Integer) result.get("winningNumber");
            assertTrue(winningNumber >= 1 && winningNumber <= 10);

            if (winningNumber.equals(5)) {
                assertEquals("WIN", result.get("result"));
                assertEquals(5000L, result.get("reward"));
                assertEquals(54000L, result.get("balance"));
                sawWin = true;
                break;
            }
        }
        assertTrue(sawWin, "Should hit at least one winning guess in 50 tries");
    }

    @Test
    void testPlayGuessNumber_IncorrectGuessLoss() {
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(testUser));

        boolean sawLoss = false;
        for (int i = 0; i < 50; i++) {
            testUser.setBalance(50000L);
            Map<String, Object> result = gameService.playGuessNumber(session, 1000L, 1);

            Integer winningNumber = (Integer) result.get("winningNumber");
            if (!winningNumber.equals(1)) {
                assertEquals("LOSS", result.get("result"));
                assertEquals(0L, result.get("reward"));
                assertEquals(49000L, result.get("balance"));
                sawLoss = true;
                break;
            }
        }
        assertTrue(sawLoss, "Should hit at least one loss in 50 tries");
    }

    @Test
    void testPlayGuessNumber_InvalidGuessThrows() {
        assertThrows(IllegalArgumentException.class, () -> gameService.playGuessNumber(session, 1000L, 0));
        assertThrows(IllegalArgumentException.class, () -> gameService.playGuessNumber(session, 1000L, 11));
        assertThrows(IllegalArgumentException.class, () -> gameService.playGuessNumber(session, 1000L, null));
    }

    @Test
    void testPlayGuessNumber_InsufficientBalanceFails() {
        testUser.setBalance(300L);
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(testUser));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            gameService.playGuessNumber(session, 1000L, 7);
        });

        assertEquals("Insufficient virtual credits to place this bet.", ex.getMessage());
    }

    @Test
    void testPlayGuessNumber_HistorySaved() {
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(testUser));

        gameService.playGuessNumber(session, 1000L, 7);

        ArgumentCaptor<GameHistory> captor = ArgumentCaptor.forClass(GameHistory.class);
        verify(gameHistoryRepository, atLeastOnce()).save(captor.capture());

        GameHistory saved = captor.getValue();
        assertEquals(testUser, saved.getUser());
        assertEquals("Guess the Number", saved.getGameName());
        assertEquals(1000L, saved.getBetAmount());
        assertNotNull(saved.getResult());
        assertNotNull(saved.getReward());
    }

    @Test
    void testPlayThreeCups_AllCupChoices() {
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(testUser));

        for (int cup = 1; cup <= 3; cup++) {
            testUser.setBalance(50000L);
            Map<String, Object> result = gameService.playThreeCups(session, 1000L, cup);

            assertEquals("Three Cups", result.get("game"));
            assertEquals(cup, result.get("selectedCup"));
            Integer winningCup = (Integer) result.get("winningCup");
            assertTrue(winningCup >= 1 && winningCup <= 3);

            String outcome = (String) result.get("result");
            Long reward = (Long) result.get("reward");
            Long balance = (Long) result.get("balance");

            if (winningCup.equals(cup)) {
                assertEquals("WIN", outcome);
                assertEquals(3000L, reward);
                assertEquals(52000L, balance);
            } else {
                assertEquals("LOSS", outcome);
                assertEquals(0L, reward);
                assertEquals(49000L, balance);
            }
        }
    }

    @Test
    void testPlayThreeCups_InvalidCupValues() {
        assertThrows(IllegalArgumentException.class, () -> gameService.playThreeCups(session, 1000L, 0));
        assertThrows(IllegalArgumentException.class, () -> gameService.playThreeCups(session, 1000L, 4));
        assertThrows(IllegalArgumentException.class, () -> gameService.playThreeCups(session, 1000L, null));
    }

    @Test
    void testPlayThreeCups_InsufficientBalanceFails() {
        testUser.setBalance(400L);
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(testUser));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            gameService.playThreeCups(session, 1000L, 2);
        });

        assertEquals("Insufficient virtual credits to place this bet.", ex.getMessage());
    }

    @Test
    void testPlayThreeCups_HistorySaved() {
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(testUser));

        gameService.playThreeCups(session, 1000L, 2);

        ArgumentCaptor<GameHistory> captor = ArgumentCaptor.forClass(GameHistory.class);
        verify(gameHistoryRepository, atLeastOnce()).save(captor.capture());

        GameHistory saved = captor.getValue();
        assertEquals(testUser, saved.getUser());
        assertEquals("Three Cups", saved.getGameName());
        assertEquals(1000L, saved.getBetAmount());
        assertNotNull(saved.getResult());
        assertNotNull(saved.getReward());
    }
}

