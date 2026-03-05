package services.carte;

/**
 * AI service for fraud detection on card transactions.
 * Uses simple rule-based scoring. Extend with ML model as needed.
 */
public class FraudAIService {

    /**
     * Returns a risk score [0.0 – 1.0].
     * Scores above 0.7 trigger automatic card blocking.
     */
    public double calculateRiskSimple(double montant) {
        double risk = 0.0;

        // Rule 1 : High amount
        if (montant > 1000) risk += 0.6;

        // Rule 2 : Very high amount
        if (montant > 3000) risk += 0.4;

        return Math.min(risk, 1.0);
    }
}
