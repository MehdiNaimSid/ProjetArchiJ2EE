package com.memorygame.repository;

import com.memorygame.model.Player;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;

/**
 * REPOSITORY PLAYER
 * JpaRepository<Player, Long> nous donne GRATUITEMENT :
 * save(), findById(), findAll(), delete()...
 * On ajoute seulement les méthodes spécifiques dont on a besoin.
 */
public interface PlayerRepository extends JpaRepository<Player, Long> {

    // Spring génère automatiquement le SQL : SELECT * FROM player WHERE username = ?
    Optional<Player> findByUsername(String username);

    // Pour vérifier si un pseudo existe déjà à l'inscription
    boolean existsByUsername(String username);

    // Pour le classement : joueurs triés par score décroissant
    List<Player> findAllByOrderByTotalScoreDesc();
}