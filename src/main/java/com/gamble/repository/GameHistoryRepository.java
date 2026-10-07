package com.gamble.repository;

import com.gamble.model.GameHistory;
import com.gamble.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GameHistoryRepository extends JpaRepository<GameHistory, Long> {

    List<GameHistory> findByUserOrderByCreatedAtDesc(User user);
}
