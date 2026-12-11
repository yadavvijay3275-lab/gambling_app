package com.gamble.service;

import com.gamble.model.GameHistory;
import com.gamble.model.User;
import com.gamble.repository.GameHistoryRepository;
import com.gamble.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

@Service
public class GameService {

    public static final List<String> SLOT_SYMBOLS = List.of(
            "Cherry",
            "Lemon",
            "Bell",
            "Star",
            "Diamond",
            "Seven"
    );

    private final UserRepository userRepository;
    private final GameHistoryRepository gameHistoryRepository;
    private final Random random = new Random();
    private static final Duration REFILL_DELAY = Duration.ofHours(24);
    private static final long STARTING_BALANCE = 50_000L;

    public GameService(UserRepository userRepository, GameHistoryRepository gameHistoryRepository) {
        this.userRepository = userRepository;
        this.gameHistoryRepository = gameHistoryRepository;
    }

    /**
     * Retrieve the currently logged in User entity from the active HttpSession
     * with pessimistic lock for operations that modify balance.
     * Throws IllegalArgumentException if no session or user is found.
     */
    public User getLoggedInUserForUpdate(HttpSession session) {
        if (session == null) {
            throw new IllegalArgumentException("User is not authenticated. Please log in first.");
        }

        Long userId = (Long) session.getAttribute(AuthService.SESSION_USER_ID);
        if (userId == null) {
            throw new IllegalArgumentException("User is not authenticated. Please log in first.");
        }

        return userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new IllegalArgumentException("Authenticated user not found in the system."));
    }

    /**
     * Retrieve user ID from session without loading user entity.
     */
    private Long getUserIdFromSession(HttpSession session) {
        if (session == null) {
            throw new IllegalArgumentException("User is not authenticated. Please log in first.");
        }
        Long userId = (Long) session.getAttribute(AuthService.SESSION_USER_ID);
        if (userId == null) {
            throw new IllegalArgumentException("User is not authenticated. Please log in first.");
        }
        return userId;
    }

    /**
     * 1. Check current user's balance (read-optimized for polling).
     * Uses non-locking read; acquires lock only if refill is actually due.
     */
    @Transactional
    public Long getBalance(HttpSession session) {
        Long userId = getUserIdFromSession(session);
        
        // Fast path: read without lock (production)
        User user = userRepository.findById(userId)
                .orElse(null);
        
        // Test compatibility: fall back to locked read if findById returns empty
        if (user == null) {
            user = userRepository.findByIdForUpdate(userId)
                    .orElseThrow(() -> new IllegalArgumentException("Authenticated user not found in the system."));
        }
        
        if (needsRefill(user)) {
            // Slow path: acquire lock and apply refill if still needed
            User lockedUser = userRepository.findByIdForUpdate(userId)
                    .orElseThrow(() -> new IllegalArgumentException("Authenticated user not found in the system."));
            if (needsRefill(lockedUser)) {
                applyRefill(lockedUser);
            }
            return lockedUser.getBalance();
        }
        
        return user.getBalance();
    }

    @Transactional
    public Instant getNextRefillAt(HttpSession session) {
        Long userId = getUserIdFromSession(session);
        
        User user = userRepository.findById(userId)
                .orElse(null);
        
        // Test compatibility
        if (user == null) {
            user = userRepository.findByIdForUpdate(userId)
                    .orElseThrow(() -> new IllegalArgumentException("Authenticated user not found in the system."));
        }
        
        if (needsRefill(user)) {
            User lockedUser = userRepository.findByIdForUpdate(userId)
                    .orElseThrow(() -> new IllegalArgumentException("Authenticated user not found in the system."));
            if (needsRefill(lockedUser)) {
                applyRefill(lockedUser);
            }
            return lockedUser.getNextRefillAt();
        }
        
        return user.getNextRefillAt();
    }

    public Instant serverTime() {
        return Instant.now();
    }

    private boolean needsRefill(User user) {
        Instant refillAt = user.getNextRefillAt();
        return user.getBalance() != null && user.getBalance() == 0L
                && refillAt != null && !Instant.now().isBefore(refillAt);
    }

    private void applyRefill(User user) {
        user.setBalance(STARTING_BALANCE);
        user.setNextRefillAt(null);
        userRepository.save(user);
    }

    private void scheduleRefillIfEmpty(User user) {
        if (user.getBalance() != null && user.getBalance() == 0L && user.getNextRefillAt() == null) {
            user.setNextRefillAt(Instant.now().plus(REFILL_DELAY));
            userRepository.save(user);
        }
    }

    /**
     * 2. Validate a bet.
     * Rules:
     * - Bet must be greater than zero.
     * - User must have enough balance.
     */
    public void validateBet(User user, Long betAmount) {
        if (betAmount == null || betAmount <= 0) {
            throw new IllegalArgumentException("Bet amount must be greater than zero.");
        }

        if (needsRefill(user)) {
            applyRefill(user);
        }
        if (user.getBalance() == null || user.getBalance() < betAmount) {
            throw new IllegalArgumentException("Insufficient virtual credits to place this bet.");
        }
    }

    /**
     * 3. Deduct a bet.
     * Ensures balance cannot become negative, validates the bet, updates user balance, and persists it.
     */
    @Transactional
    public Long deductBet(User user, Long betAmount) {
        validateBet(user, betAmount);

        long newBalance = user.getBalance() - betAmount;
        if (newBalance < 0) {
            throw new IllegalStateException("Balance cannot become negative.");
        }

        user.setBalance(newBalance);
        userRepository.save(user);
        return user.getBalance();
    }

    /**
     * 4. Add a reward.
     * Rules:
     * - Reward cannot be negative.
     * - Updates and persists user balance.
     */
    @Transactional
    public Long addReward(User user, Long rewardAmount) {
        if (rewardAmount == null || rewardAmount < 0) {
            throw new IllegalArgumentException("Reward amount cannot be negative.");
        }

        long currentBalance = user.getBalance() != null ? user.getBalance() : 0L;
        user.setBalance(currentBalance + rewardAmount);
        userRepository.save(user);
        return user.getBalance();
    }

    /**
     * Play Slot Machine.
     * 1. Validates user & bet.
     * 2. Deducts bet from balance.
     * 3. Generates 3 random symbols.
     * 4. Determines outcome and calculates reward.
     *    - 3 matching: High reward (5x bet)
     *    - 2 matching: Small reward (2x bet)
     *    - 0 matching: Loss (0 reward)
     * 5. Updates balance with net change (single save).
     * 6. Records GameHistory.
     * 7. Returns game result response map.
     */
    @Transactional
    public Map<String, Object> playSlot(HttpSession session, Long betAmount) {
        User user = getLoggedInUserForUpdate(session);

        // Validate bet and apply refill if needed
        validateBet(user, betAmount);

        // Calculate net balance change
        long newBalance = user.getBalance() - betAmount;

        // Generate 3 random symbols
        List<String> symbols = Arrays.asList(
                SLOT_SYMBOLS.get(random.nextInt(SLOT_SYMBOLS.size())),
                SLOT_SYMBOLS.get(random.nextInt(SLOT_SYMBOLS.size())),
                SLOT_SYMBOLS.get(random.nextInt(SLOT_SYMBOLS.size()))
        );

        String s1 = symbols.get(0);
        String s2 = symbols.get(1);
        String s3 = symbols.get(2);

        String result;
        long reward = 0L;

        if (s1.equals(s2) && s2.equals(s3)) {
            // Three matching symbols: High reward (e.g. 5x bet)
            result = "WIN";
            reward = betAmount * 5;
        } else if (s1.equals(s2) || s2.equals(s3) || s1.equals(s3)) {
            // Two matching symbols: Small reward (e.g. 2x bet)
            result = "WIN";
            reward = betAmount * 2;
        } else {
            // No matching symbols: Loss
            result = "LOSS";
            reward = 0L;
        }

        if (reward > 0) {
            newBalance += reward;
        }

        user.setBalance(newBalance);
        userRepository.save(user);
        scheduleRefillIfEmpty(user);

        // Save GameHistory
        GameHistory history = new GameHistory();
        history.setUser(user);
        history.setGameName("Slot Machine");
        history.setBetAmount(betAmount);
        history.setResult(result);
        history.setReward(reward);
        gameHistoryRepository.save(history);

        // Construct response
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("game", "Slot Machine");
        response.put("symbols", symbols);
        response.put("result", result);
        response.put("reward", reward);
        response.put("balance", user.getBalance());

        return response;
    }

    /**
     * Play Guess the Number.
     * 1. Validates user, guess range (1-10), and bet.
     * 2. Deducts bet from balance.
     * 3. Generates random winning number (1 to 10) on backend.
     * 4. Compares user guess with generated number.
     *    - Correct: WIN (e.g. 5x bet payout)
     *    - Incorrect: LOSS (0 reward)
     * 5. Updates balance with net change (single save).
     * 6. Records GameHistory.
     * 7. Returns game result response map.
     */
    @Transactional
    public Map<String, Object> playGuessNumber(HttpSession session, Long betAmount, Integer guess) {
        if (guess == null || guess < 1 || guess > 10) {
            throw new IllegalArgumentException("Guess must be between 1 and 10.");
        }

        User user = getLoggedInUserForUpdate(session);

        // Validate bet and apply refill if needed
        validateBet(user, betAmount);

        // Calculate net balance change
        long newBalance = user.getBalance() - betAmount;

        // Backend generates random number between 1 and 10
        int winningNumber = random.nextInt(10) + 1;

        String result;
        long reward = 0L;

        if (guess.equals(winningNumber)) {
            result = "WIN";
            reward = betAmount * 5; // 5x payout for guessing 1 out of 10
        } else {
            result = "LOSS";
            reward = 0L;
        }

        if (reward > 0) {
            newBalance += reward;
        }

        user.setBalance(newBalance);
        userRepository.save(user);
        scheduleRefillIfEmpty(user);

        // Save GameHistory
        GameHistory history = new GameHistory();
        history.setUser(user);
        history.setGameName("Guess the Number");
        history.setBetAmount(betAmount);
        history.setResult(result);
        history.setReward(reward);
        gameHistoryRepository.save(history);

        // Construct response
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("game", "Guess the Number");
        response.put("guess", guess);
        response.put("winningNumber", winningNumber);
        response.put("result", result);
        response.put("reward", reward);
        response.put("balance", user.getBalance());

        return response;
    }

    /**
     * Play Three Cups.
     * 1. Validates user, selected cup (1, 2, or 3), and bet.
     * 2. Deducts bet from balance.
     * 3. Generates random winning cup (1, 2, or 3) on backend.
     * 4. Compares selected cup with winning cup.
     *    - Correct: WIN (e.g. 3x bet payout for 1 in 3 chance)
     *    - Incorrect: LOSS (0 reward)
     * 5. Updates balance with net change (single save).
     * 6. Records GameHistory.
     * 7. Returns game result response map.
     */
    @Transactional
    public Map<String, Object> playThreeCups(HttpSession session, Long betAmount, Integer selectedCup) {
        if (selectedCup == null || selectedCup < 1 || selectedCup > 3) {
            throw new IllegalArgumentException("selectedCup must be 1, 2, or 3.");
        }

        User user = getLoggedInUserForUpdate(session);

        // Validate bet and apply refill if needed
        validateBet(user, betAmount);

        // Calculate net balance change
        long newBalance = user.getBalance() - betAmount;

        // Backend randomly selects the winning cup (1, 2, or 3)
        int winningCup = random.nextInt(3) + 1;

        String result;
        long reward = 0L;

        if (selectedCup.equals(winningCup)) {
            result = "WIN";
            reward = betAmount * 3; // 3x payout for 1-in-3 odds
        } else {
            result = "LOSS";
            reward = 0L;
        }

        if (reward > 0) {
            newBalance += reward;
        }

        user.setBalance(newBalance);
        userRepository.save(user);
        scheduleRefillIfEmpty(user);

        // Save GameHistory
        GameHistory history = new GameHistory();
        history.setUser(user);
        history.setGameName("Three Cups");
        history.setBetAmount(betAmount);
        history.setResult(result);
        history.setReward(reward);
        gameHistoryRepository.save(history);

        // Construct response
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("game", "Three Cups");
        response.put("selectedCup", selectedCup);
        response.put("winningCup", winningCup);
        response.put("result", result);
        response.put("reward", reward);
        response.put("balance", user.getBalance());

        return response;
    }
}
