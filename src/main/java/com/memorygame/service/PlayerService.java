package com.memorygame.service;

import com.memorygame.model.Player;
import com.memorygame.repository.PlayerRepository;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;

/**
 * SERVICE PLAYER
 * Gère l'inscription, la connexion, et les scores des joueurs.
 * @Service → Spring le détecte et l'injecte automatiquement (IoC)
 */
@Service
public class PlayerService {

    // @Autowired implicite via constructeur (bonne pratique)
    private final PlayerRepository playerRepository;

    public PlayerService(PlayerRepository playerRepository) {
        this.playerRepository = playerRepository;
    }

    /**
     * INSCRIPTION : crée un nouveau joueur
     * Retourne null si le pseudo est déjà pris
     */
    public Player register(String username, String password) {
        // Vérification : pseudo déjà utilisé ?
        if (playerRepository.existsByUsername(username)) {
            return null; // On signale l'erreur au Controller
        }
        // NOTE PÉDAGOGIQUE : En production, on hacherait le mot de passe
        // avec BCryptPasswordEncoder. Ici on simplifie pour le projet.
        Player player = new Player(username, password);
        return playerRepository.save(player); // INSERT en BDD
    }

    /**
     * CONNEXION : vérifie username + password
     * Retourne le joueur si OK, null sinon
     */
    public Player login(String username, String password) {
        Optional<Player> optPlayer = playerRepository.findByUsername(username);
        if (optPlayer.isPresent()) {
            Player player = optPlayer.get();
            // Comparaison simple (en prod : passwordEncoder.matches())
            if (player.getPassword().equals(password)) {
                return player;
            }
        }
        return null;
    }

    /** Ajoute des points au score total du joueur après une partie */
    public void addScore(Player player, int points) {
        player.setTotalScore(player.getTotalScore() + points);
        playerRepository.save(player); // UPDATE en BDD
    }

    /** Récupère un joueur par son ID (utile pour rafraîchir une entité détachée) */
    public Player findById(Long id) {
        return playerRepository.findById(id).orElse(null);
    }

    /** Classement général pour le leaderboard */
    public List<Player> getLeaderboard() {
        return playerRepository.findAllByOrderByTotalScoreDesc();
    }
}