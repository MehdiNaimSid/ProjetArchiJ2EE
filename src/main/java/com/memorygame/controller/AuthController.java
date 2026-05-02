package com.memorygame.controller;

import com.memorygame.model.Player;
import com.memorygame.service.PlayerService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

/**
 * CONTROLLER AUTHENTIFICATION
 *
 * ROUTES :
 *  GET  /login    → affiche le formulaire
 *  POST /login    → traite la connexion
 *  GET  /register → affiche le formulaire
 *  POST /register → traite l'inscription
 *  GET  /logout   → déconnexion
 *
 * SESSION HTTP :
 * On utilise HttpSession pour stocker l'utilisateur connecté.
 * C'est le mécanisme natif Java EE — pas besoin de Spring Security ici.
 */
@Controller
public class AuthController {

    private final PlayerService playerService;

    public AuthController(PlayerService playerService) {
        this.playerService = playerService;
    }

    // ── LOGIN ──────────────────────────────────────────────────
    @GetMapping("/")
    public String root() {
    return "redirect:/login";
    }
    
    @GetMapping("/login")
    public String loginPage(@RequestParam(required = false) String error,
                            @RequestParam(required = false) String logout,
                            Model model) {
        if (error != null)  model.addAttribute("error", "Identifiants incorrects.");
        if (logout != null) model.addAttribute("message", "Déconnexion réussie.");
        return "auth/login"; // → templates/auth/login.html
    }

    @PostMapping("/login")
    public String loginSubmit(@RequestParam String username,
                              @RequestParam String password,
                              HttpSession session,
                              Model model) {
        Player player = playerService.login(username, password);
        if (player == null) {
            // Échec : on réaffiche avec message d'erreur
            return "redirect:/login?error";
        }
        // Succès : on stocke le joueur en session HTTP
        session.setAttribute("player", player);
        session.setAttribute("playerId", player.getId());
        return "redirect:/dashboard"; // Redirige vers le menu principal
    }

    // ── REGISTER ───────────────────────────────────────────────
    @GetMapping("/register")
    public String registerPage() {
        return "auth/register";
    }

    @PostMapping("/register")
    public String registerSubmit(@RequestParam String username,
                                 @RequestParam String password,
                                 @RequestParam String confirm,
                                 Model model) {
        // Validation basique
        if (!password.equals(confirm)) {
            model.addAttribute("error", "Les mots de passe ne correspondent pas.");
            return "auth/register";
        }
        if (username.length() < 3) {
            model.addAttribute("error", "Le pseudo doit faire au moins 3 caractères.");
            return "auth/register";
        }

        Player player = playerService.register(username, password);
        if (player == null) {
            model.addAttribute("error", "Ce pseudo est déjà utilisé.");
            return "auth/register";
        }
        return "redirect:/login?registered"; // Succès → vers login
    }

    // ── LOGOUT ─────────────────────────────────────────────────
    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate(); // Détruit toute la session HTTP
        return "redirect:/login?logout";
    }
}