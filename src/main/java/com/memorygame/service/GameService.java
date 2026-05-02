package com.memorygame.service;

import com.memorygame.model.GameSession;
import com.memorygame.model.Player;
import com.memorygame.repository.GameSessionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.*;

/**
 * SERVICE JEU — LE CŒUR DU JEU
 *
 * FLOW D'UNE MANCHE :
 * 1. generateGrid()  → crée une grille avec des paires d'images mélangées
 * 2. Le joueur MÉMORISE (phase affichage = côté client, timer JS)
 * 3. Les images se cachent (CSS flip)
 * 4. Le joueur clique pour replacer → submitAnswer()
 * 5. checkAnswer()   → compare la réponse avec la solution
 * 6. calculateScore() → calcule les points
 * 7. nextRound() ou endGame()
 */
@Service
public class GameService {

    private final GameSessionRepository gameSessionRepository;

    /**
     * IMAGES DISPONIBLES : fichiers statiques dans /static/images/cards/
     * Chaque String correspond à un nom de fichier (ex: "lion.png").
     */
    private static final List<String> ALL_IMAGES = Arrays.asList(
        "hippo.png",
        "monkey.png",
        "elephant.png",
        "giraffe.png",
        "penguin.png",
        "panda.png",
        "parrot.png",
        "rabbit.png",
        "pig.png",
        "snake.png"
    );

    /**
     * CONFIGURATION DES NIVEAUX
     * Clé = nom du niveau, Valeur = [taille grille, nb manches, temps mémo (ms)]
     */
    private static final Map<String, int[]> LEVEL_CONFIG = new HashMap<>();
    static {
        LEVEL_CONFIG.put("EASY",   new int[]{3, 5, 5000}); // 3x3, 5 manches, 5s
        LEVEL_CONFIG.put("MEDIUM", new int[]{4, 5, 4000}); // 4x4, 5 manches, 4s
        LEVEL_CONFIG.put("HARD",   new int[]{5, 5, 3000}); // 5x5, 5 manches, 3s
    }

    public GameService(GameSessionRepository gameSessionRepository) {
        this.gameSessionRepository = gameSessionRepository;
    }

    // =========================================================
    //  CRÉER UNE NOUVELLE PARTIE
    // =========================================================

    public GameSession createGame(Player player, String level) {
        String normalizedLevel = normalizeLevel(level);
        int[] config = LEVEL_CONFIG.get(normalizedLevel);
        if (config == null) {
            // Fallback safe: avoid NPEs if client sends an unexpected value
            normalizedLevel = "EASY";
            config = LEVEL_CONFIG.get(normalizedLevel);
        }
        int gridSize  = config[0]; // ex: 3 pour EASY
        int maxRounds = config[1]; // ex: 5 manches

        GameSession session = new GameSession(player, normalizedLevel, gridSize, maxRounds);
        // Génère et sauvegarde la première grille
        String grid = generateGrid(gridSize);
        session.setGridState(grid);

        return gameSessionRepository.save(session);
    }

    // =========================================================
    //  GÉNÉRER UNE GRILLE ALÉATOIRE
    // =========================================================

    /**
     * Principe : grille de (gridSize x gridSize) cases.
     * On a gridSize² cases → on prend (gridSize²/2) images différentes,
     * on les duplique, on mélange.
     *
     * Ex: grille 3x3 = 9 cases → 4 paires + 1 joker
     * Pour simplifier, on gère toujours un nb pair de cases.
     * Si impair, on complète avec une image spéciale.
     */
    public String generateGrid(int gridSize) {
        int totalCells = gridSize * gridSize;
        int pairsNeeded = totalCells / 2;

        if (ALL_IMAGES.isEmpty()) {
            throw new IllegalStateException("No card images configured (ALL_IMAGES is empty).");
        }

        // Sélectionner des images "au hasard" sans jamais dépasser ALL_IMAGES.
        // Important: pour les grilles grandes (ex: 5x5), on peut réutiliser une image
        // plusieurs fois afin d'éviter un crash si le nombre d'images disponibles est limité.
        Random random = new Random();
        List<String> grid = new ArrayList<>(pairsNeeded * 2 + 1);
        for (int i = 0; i < pairsNeeded; i++) {
            String img = ALL_IMAGES.get(random.nextInt(ALL_IMAGES.size()));
            grid.add(img);
            grid.add(img); // paire
        }

        // Si nombre impair de cases (ex: 3x3=9), ajouter une case bonus
        if (totalCells % 2 != 0) {
            grid.add("bonus.png"); // case unique (mettre un fichier bonus.png)
        }

        // Mélanger aléatoirement
        Collections.shuffle(grid);

        // Convertir en String séparée par virgules pour stockage BDD
        // Ex: "🌟,🌙,🌟,❤️,🌙,❤️,..."
        return String.join(",", grid);
    }

    // =========================================================
    //  CONVERTIR la String BDD en Liste Java
    // =========================================================

    public List<String> gridToList(String gridState) {
        return Arrays.asList(gridState.split(","));
    }

    // =========================================================
    //  VÉRIFIER LA RÉPONSE DU JOUEUR
    // =========================================================

    /**
     * Le joueur soumet sa grille (ordre des images cliquées).
     * On compare case par case avec la solution originale.
     *
     * @param solution  la vraie grille (stockée en session)
     * @param playerAnswer la grille soumise par le joueur
     * @return nombre de cases correctement placées
     */
    public int checkAnswer(List<String> solution, List<String> playerAnswer) {
        int correct = 0;
        for (int i = 0; i < solution.size(); i++) {
            if (i < playerAnswer.size() &&
                solution.get(i).equals(playerAnswer.get(i))) {
                correct++;
            }
        }
        return correct;
    }

    // =========================================================
    //  CALCULER LE SCORE
    // =========================================================

    /**
     * Formule du score :
     * - Base : (cases correctes / total cases) × 100
     * - Bonus de niveau : EASY×1, MEDIUM×2, HARD×3
     * - Bonus temps : plus on est rapide, plus on gagne (si timer fourni)
     *
     * Exemple HARD, 20/25 cases, 2000ms restantes :
     * score = (20/25 × 100) × 3 + (2000/1000) = 80 × 3 + 2 = 242 pts
     */
    public int calculateScore(int correct, int total, String level, long timeLeftMs) {
        int levelBonus = switch (normalizeLevel(level)) {
            case "EASY"   -> 1;
            case "MEDIUM" -> 2;
            case "HARD"   -> 3;
            default       -> 1;
        };
        double accuracy = (double) correct / total;
        int baseScore = (int)(accuracy * 100) * levelBonus;
        int timeBonus = (int)(timeLeftMs / 1000); // 1 point par seconde restante
        return baseScore + timeBonus;
    }

    // =========================================================
    //  PASSER À LA MANCHE SUIVANTE
    // =========================================================

    public GameSession nextRound(GameSession session) {
        session.setCurrentRound(session.getCurrentRound() + 1);

        if (session.getCurrentRound() > session.getMaxRounds()) {
            // Partie terminée
            session.setStatus("FINISHED");
        } else {
            // Nouvelle grille pour la prochaine manche
            String newGrid = generateGrid(session.getGridSize());
            session.setGridState(newGrid);
        }

        session.setUpdatedAt(LocalDateTime.now());
        return gameSessionRepository.save(session);
    }

    // =========================================================
    //  SAUVEGARDER / REPRENDRE
    // =========================================================

    public GameSession saveGame(GameSession session) {
        session.setUpdatedAt(LocalDateTime.now());
        return gameSessionRepository.save(session);
    }

    public Optional<GameSession> findById(Long id) {
        return gameSessionRepository.findById(id);
    }

    @Transactional
    public List<GameSession> getSavedGames(Player player) {
        // Récupère les parties "IN_PROGRESS" du joueur
        return gameSessionRepository.findByPlayerAndStatus(player, "IN_PROGRESS");
    }

    /** Récupère le temps de mémorisation pour un niveau donné (en ms) */
    public int getMemoTime(String level) {
        int[] config = LEVEL_CONFIG.get(normalizeLevel(level));
        if (config == null) config = LEVEL_CONFIG.get("EASY");
        return config[2];
    }

    public int getGridSize(String level) {
        int[] config = LEVEL_CONFIG.get(normalizeLevel(level));
        if (config == null) config = LEVEL_CONFIG.get("EASY");
        return config[0];
    }

    private String normalizeLevel(String level) {
        if (level == null) return "";
        return level.trim().toUpperCase(Locale.ROOT);
    }
}