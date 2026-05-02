package com.memorygame.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * ENTITÉ GAME SESSION
 * Représente une partie (commencée, en cours, ou terminée).
 * Permet la SAUVEGARDE et la REPRISE de partie.
 */
@Entity
@Table(name = "game_session")
public class GameSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * ManyToOne : Plusieurs sessions peuvent appartenir à UN joueur
     * @JoinColumn → crée une colonne "player_id" dans la table game_session
     */
    @ManyToOne
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;

    // NIVEAU : "EASY"=3x3, "MEDIUM"=4x4, "HARD"=5x5
    @Column(nullable = false)
    private String level;               // Niveau de difficulté

    @Column(nullable = false)
    private int gridSize;               // Taille de la grille (3, 4 ou 5)

    @Column(nullable = false)
    private int score;                  // Score de cette partie

    @Column(nullable = false)
    private int currentRound;           // Manche actuelle (sur 5 par ex)

    @Column(nullable = false)
    private int maxRounds;              // Nombre total de manches

    /**
     * État de la partie : "IN_PROGRESS" ou "FINISHED"
     * Permet de savoir si on peut reprendre cette partie
     */
    @Column(nullable = false)
    private String status;

    /**
     * On stocke la grille courante sous forme de String JSON.
     * Ex: "STAR,MOON,SUN,HEART,STAR,MOON,..." (les positions des images)
     * Simple et efficace pour la sauvegarde.
     */
    @Column(length = 1000)
    private String gridState;

    @Column(nullable = false)
    private LocalDateTime createdAt;    // Date de création

    private LocalDateTime updatedAt;    // Date de dernière modification

    // ========== Constructeurs ==========
    public GameSession() {}

    public GameSession(Player player, String level, int gridSize, int maxRounds) {
        this.player = player;
        this.level = level;
        this.gridSize = gridSize;
        this.score = 0;
        this.currentRound = 1;
        this.maxRounds = maxRounds;
        this.status = "IN_PROGRESS";
        this.createdAt = LocalDateTime.now();
    }

    // ========== Getters & Setters ==========
    public Long getId() { return id; }
    public Player getPlayer() { return player; }
    public void setPlayer(Player player) { this.player = player; }
    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }
    public int getGridSize() { return gridSize; }
    public void setGridSize(int gridSize) { this.gridSize = gridSize; }
    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }
    public int getCurrentRound() { return currentRound; }
    public void setCurrentRound(int currentRound) { this.currentRound = currentRound; }
    public int getMaxRounds() { return maxRounds; }
    public void setMaxRounds(int maxRounds) { this.maxRounds = maxRounds; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getGridState() { return gridState; }
    public void setGridState(String gridState) { this.gridState = gridState; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}