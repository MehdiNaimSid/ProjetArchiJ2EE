package com.memorygame.controller;

import com.memorygame.model.GameSession;
import com.memorygame.model.Player;
import com.memorygame.service.GameService;
import com.memorygame.service.PlayerService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * CONTROLLER JEU — LE PLUS IMPORTANT
 *
 * ROUTES :
 *  GET  /dashboard          → menu principal (choisir niveau)
 *  POST /game/new           → crée une nouvelle partie
 *  GET  /game/{id}          → affiche la grille (phase mémo)
 *  POST /game/{id}/answer   → reçoit la réponse du joueur
 *  GET  /game/{id}/resume   → reprend une partie sauvegardée
 *  GET  /game/{id}/result   → résultat de la manche
 *  GET  /scores             → leaderboard
 */
@Controller
public class GameController {

    private final GameService gameService;
    private final PlayerService playerService;

    public GameController(GameService gameService, PlayerService playerService) {
        this.gameService = gameService;
        this.playerService = playerService;
    }

    /**
     * HELPER : vérifie si l'utilisateur est connecté.
     * Si non → redirige vers /login.
     * Retourne null si OK, sinon le nom de la vue redirect.
     */
    private Player getLoggedPlayer(HttpSession session) {
        return (Player) session.getAttribute("player");
    }

    // ── DASHBOARD ──────────────────────────────────────────────
    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        Player player = getLoggedPlayer(session);
        if (player == null) return "redirect:/login";

        // Recharge le joueur depuis la base de données pour éviter les problèmes
        // d'entités détachées Hibernate après les mises à jour de score
        Long playerId = null;
        Object playerIdObj = session.getAttribute("playerId");
        if (playerIdObj instanceof Long l) {
            playerId = l;
        } else if (playerIdObj instanceof Integer i) {
            playerId = i.longValue();
        } else if (playerIdObj instanceof String s) {
            try {
                playerId = Long.parseLong(s);
            } catch (NumberFormatException ignored) {
                playerId = null;
            }
        }

        if (playerId != null) {
            Player refreshedPlayer = playerService.findById(playerId);
            if (refreshedPlayer != null) {
                player = refreshedPlayer;
                // Met à jour la session avec la version fraîche
                session.setAttribute("player", player);
            }
        }

        model.addAttribute("player", player);
        // Parties en cours pour proposer de reprendre
        List<GameSession> savedGames = gameService.getSavedGames(player);
        if (savedGames == null) savedGames = List.of();
        model.addAttribute("savedGames", savedGames);

        return "game/dashboard";
    }

    // ── NOUVELLE PARTIE ────────────────────────────────────────
    @PostMapping("/game/new")
    public String newGame(@RequestParam String level,
                          HttpSession session) {
        Player player = getLoggedPlayer(session);
        if (player == null) return "redirect:/login";

        // Crée la session de jeu en BDD
        GameSession gameSession = gameService.createGame(player, level);

        // Stocke l'ID en session HTTP pour les prochaines requêtes
        session.setAttribute("gameSessionId", gameSession.getId());

        return "redirect:/game/" + gameSession.getId();
    }

    // ── AFFICHAGE GRILLE (PHASE MÉMORISATION) ─────────────────
    @GetMapping("/game/{id}")
    public String showGame(@PathVariable Long id,
                           HttpSession session,
                           Model model) {
        Player player = getLoggedPlayer(session);
        if (player == null) return "redirect:/login";

        Optional<GameSession> opt = gameService.findById(id);
        if (opt.isEmpty()) return "redirect:/dashboard";

        GameSession gameSession = opt.get();

        // Sécurité : la partie doit appartenir au joueur connecté
        if (!gameSession.getPlayer().getId().equals(player.getId())) {
            return "redirect:/dashboard";
        }

        List<String> grid = gameService.gridToList(gameSession.getGridState());
        int memoTime = gameService.getMemoTime(gameSession.getLevel()); // en ms

        // Passage des données à la vue Thymeleaf
        model.addAttribute("gameSession", gameSession);
        model.addAttribute("grid", grid);
        model.addAttribute("gridSize", gameSession.getGridSize());
        model.addAttribute("memoTime", memoTime);
        model.addAttribute("player", player);

        return "game/game"; // → templates/game/game.html
    }

    // ── SOUMISSION DE LA RÉPONSE DU JOUEUR ────────────────────
    /**
     * Le joueur a replacé les images sur la grille et soumet.
     * On reçoit la grille du joueur sous forme de liste de String.
     *
     * @param playerGrid ex: "🌟,🌙,❤️,..." (même format que la solution)
     * @param timeLeft   temps restant en ms (envoyé par le JS côté client)
     */
    @PostMapping("/game/{id}/answer")
    public String submitAnswer(@PathVariable Long id,
                               @RequestParam String playerGrid,
                               @RequestParam(defaultValue = "0") long timeLeft,
                               HttpSession session,
                               Model model) {
        Player player = getLoggedPlayer(session);
        if (player == null) return "redirect:/login";

        Optional<GameSession> opt = gameService.findById(id);
        if (opt.isEmpty()) return "redirect:/dashboard";

        GameSession gameSession = opt.get();

        // Récupère la solution (la grille originale)
        List<String> solution = gameService.gridToList(gameSession.getGridState());

        // Récupère la réponse du joueur (même format CSV)
        List<String> playerAnswer = Arrays.asList(playerGrid.split(","));

        // Vérifie et calcule
        int correct = gameService.checkAnswer(solution, playerAnswer);
        int total   = solution.size();
        int roundScore = gameService.calculateScore(
            correct, total, gameSession.getLevel(), timeLeft
        );

        // Mise à jour du score de la session
        gameSession.setScore(gameSession.getScore() + roundScore);

        // Passe à la manche suivante (ou termine la partie)
        gameSession = gameService.nextRound(gameSession);

        // Si partie terminée → met à jour le score total du joueur
        if ("FINISHED".equals(gameSession.getStatus())) {
            playerService.addScore(player, gameSession.getScore());
            // Met à jour l'objet player en session aussi
            player.setTotalScore(player.getTotalScore() + gameSession.getScore());
            session.setAttribute("player", player);
        }

        // Données pour la vue résultat
        model.addAttribute("correct", correct);
        model.addAttribute("total", total);
        model.addAttribute("roundScore", roundScore);
        model.addAttribute("gameSession", gameSession);
        model.addAttribute("solution", solution);
        model.addAttribute("playerAnswer", playerAnswer);

        return "game/result"; // → résultat de la manche
    }

    // ── REPRISE DE PARTIE ──────────────────────────────────────
    @GetMapping("/game/{id}/resume")
    public String resumeGame(@PathVariable Long id, HttpSession session) {
        Player player = getLoggedPlayer(session);
        if (player == null) return "redirect:/login";

        // Réutilise showGame : même logique
        return "redirect:/game/" + id;
    }
}