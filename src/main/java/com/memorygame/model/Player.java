package com.memorygame.model;

import jakarta.persistence.*;
import java.util.List;

/**
 * ENTITÉ PLAYER
 * Représente un utilisateur inscrit dans le jeu.
 * @Entity → JPA va créer la table "player" automatiquement
 */
@Entity
@Table(name = "player")
public class Player {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;                    // Clé primaire auto-incrémentée

    @Column(unique = true, nullable = false)
    private String username;            // Nom d'utilisateur unique

    @Column(nullable = false)
    private String password;            // Mot de passe (haché en prod, simple ici)

    @Column(nullable = false)
    private int totalScore = 0;         // Score cumulé de toutes les parties

    /**
     * OneToMany : Un joueur peut avoir PLUSIEURS sessions de jeu
     * mappedBy = "player" → la relation est gérée du côté GameSession
     * cascade = ALL → si on supprime le joueur, ses sessions aussi
     */
    @OneToMany(mappedBy = "player", cascade = CascadeType.ALL)
    private List<GameSession> gameSessions;

    // ========== Constructeurs ==========
    public Player() {}

    public Player(String username, String password) {
        this.username = username;
        this.password = password;
    }

    // ========== Getters & Setters ==========
    public Long getId() { return id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public int getTotalScore() { return totalScore; }
    public void setTotalScore(int totalScore) { this.totalScore = totalScore; }
    public List<GameSession> getGameSessions() { return gameSessions; }
    public void setGameSessions(List<GameSession> gameSessions) {
        this.gameSessions = gameSessions;
    }
}