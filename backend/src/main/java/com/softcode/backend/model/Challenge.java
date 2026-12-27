package com.softcode.backend.model;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

/**
 * Challenge entity representing an ARCHITECTURE (code) or SYSTEM_DESIGN challenge.
 */
@Entity
@Table(name = "challenges")
public class Challenge {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "challenge_id", nullable = false, updatable = false)
    private UUID challengeId;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "difficulty")
    private String difficulty;

    @Column(name = "category")
    private String category;

    @Column(name = "instructions", columnDefinition = "TEXT")
    private String instructions;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "challenge_acceptance_criteria", joinColumns = @JoinColumn(name = "challenge_id"))
    @OrderColumn(name = "sort_order")
    @Column(name = "criterion", columnDefinition = "TEXT", nullable = false)
    private List<String> acceptanceCriteria = new ArrayList<>();

    @Column(name = "starter_repo")
    private String starterRepo;

    @Column(name = "rubric_json", columnDefinition = "TEXT")
    private String rubricJson;

    public Challenge() {
    }

    public Challenge(String title, String description, String difficulty, String starterRepo, String rubricJson) {
        this.title = title;
        this.description = description;
        this.difficulty = difficulty;
        this.starterRepo = starterRepo;
        this.rubricJson = rubricJson;
    }

    public Challenge(
            String title,
            String description,
            String difficulty,
            String category,
            String instructions,
            List<String> acceptanceCriteria,
            String starterRepo,
            String rubricJson) {
        this.title = title;
        this.description = description;
        this.difficulty = difficulty;
        this.category = category;
        this.instructions = instructions;
        this.acceptanceCriteria = acceptanceCriteria == null ? new ArrayList<>() : new ArrayList<>(acceptanceCriteria);
        this.starterRepo = starterRepo;
        this.rubricJson = rubricJson;
    }

    public UUID getChallengeId() {
        return challengeId;
    }

    public void setChallengeId(UUID challengeId) {
        this.challengeId = challengeId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(String difficulty) {
        this.difficulty = difficulty;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getInstructions() {
        return instructions;
    }

    public void setInstructions(String instructions) {
        this.instructions = instructions;
    }

    public List<String> getAcceptanceCriteria() {
        return acceptanceCriteria;
    }

    public void setAcceptanceCriteria(List<String> acceptanceCriteria) {
        this.acceptanceCriteria = acceptanceCriteria == null ? new ArrayList<>() : new ArrayList<>(acceptanceCriteria);
    }

    public String getStarterRepo() {
        return starterRepo;
    }

    public void setStarterRepo(String starterRepo) {
        this.starterRepo = starterRepo;
    }

    public String getRubricJson() {
        return rubricJson;
    }

    public void setRubricJson(String rubricJson) {
        this.rubricJson = rubricJson;
    }
}
