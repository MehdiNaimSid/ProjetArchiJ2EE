package com.memorygame.repository;

import com.memorygame.model.GameSession;
import com.memorygame.model.Player;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface GameSessionRepository extends JpaRepository<GameSession, Long> {

    // Toutes les parties d'un joueur
    List<GameSession> findByPlayer(Player player);

    // Parties en cours d'un joueur (pour la reprise)
    List<GameSession> findByPlayerAndStatus(Player player, String status);

    // La partie en cours la plus récente d'un joueur
    Optional<GameSession> findTopByPlayerAndStatusOrderByCreatedAtDesc(
        Player player, String status
    );
}