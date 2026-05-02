package com.memorygame.controller;

import com.memorygame.model.Player;
import com.memorygame.service.PlayerService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.List;

@Controller
public class ScoreController {

    private final PlayerService playerService;

    public ScoreController(PlayerService playerService) {
        this.playerService = playerService;
    }

    @GetMapping("/scores")
    public String leaderboard(HttpSession session, Model model) {
        Player player = (Player) session.getAttribute("player");
        if (player == null) return "redirect:/login";

        List<Player> leaderboard = playerService.getLeaderboard();
        model.addAttribute("leaderboard", leaderboard);
        model.addAttribute("player", player);

        return "score/leaderboard";
    }
}