package com.example.biometric.dto.response;

public enum MatchLevel {

    BELOW_THRESHOLD(0,   47,              "Abaixo do threshold — não retornado como match"),
    WEAK           (48,  99,              "Match fraco, possível falso positivo"),
    FAIR           (100, 199,             "Match razoável"),
    GOOD           (200, 499,             "Match bom"),
    STRONG         (500, Integer.MAX_VALUE, "Match muito forte / fotos muito semelhantes");

    private final int minScore;
    private final int maxScore;
    private final String description;

    MatchLevel(int minScore, int maxScore, String description) {
        this.minScore = minScore;
        this.maxScore = maxScore;
        this.description = description;
    }

    public static MatchLevel from(int score) {
        for (MatchLevel level : values()) {
            if (score >= level.minScore && score <= level.maxScore) {
                return level;
            }
        }
        return BELOW_THRESHOLD;
    }

    public int getMinScore()     { return minScore; }
    public int getMaxScore()     { return maxScore; }
    public String getDescription() { return description; }
}
