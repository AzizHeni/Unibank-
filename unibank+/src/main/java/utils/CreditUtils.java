package utils;

import models.CreditStatus;
import java.util.ArrayList;
import java.util.List;

public class CreditUtils {

    //Represents one row in an amortization schedule.

    public static class AmortizationRow {
        public final int month;
        public final double mensualite;
        public final double partCapital;
        public final double partInteret;
        public final double capitalRestant;
        public final double capitalRembourse;

        public AmortizationRow(int month, double mensualite, double partCapital, double partInteret,
                               double capitalRestant, double capitalRembourse) {
            this.month = month;
            this.mensualite = mensualite;
            this.partCapital = partCapital;
            this.partInteret = partInteret;
            this.capitalRestant = capitalRestant;
            this.capitalRembourse = capitalRembourse;
        }
    }

    /**
     * Generates a full amortization schedule for a credit.
     * Each row shows: month number, mensualité, capital part, interest part,
     * remaining capital, and cumulative capital repaid.
     */
    public static List<AmortizationRow> generateAmortizationSchedule(double montant, int mois, double tauxAnnuel) {
        List<AmortizationRow> schedule = new ArrayList<>();
        double tauxMensuel = tauxAnnuel / 100.0 / 12.0;
        double mensualite = calculateMensualite(montant, mois, tauxAnnuel);
        double capitalRestant = montant;
        double capitalRembourse = 0;

        for (int i = 1; i <= mois; i++) {
            double partInteret = capitalRestant * tauxMensuel;
            double partCapital = mensualite - partInteret;

            // Last month: adjust to close out remaining balance exactly
            if (i == mois) {
                partCapital = capitalRestant;
                mensualite = partCapital + partInteret;
            }

            capitalRestant -= partCapital;
            capitalRembourse += partCapital;

            if (capitalRestant < 0) capitalRestant = 0;

            schedule.add(new AmortizationRow(i, mensualite, partCapital, partInteret,
                    capitalRestant, capitalRembourse));
        }
        return schedule;
    }

    public static double calculateMensualite(double montant, int mois, double tauxAnnuel) {
        double tauxMensuel = tauxAnnuel / 100.0 / 12.0;
        if (tauxMensuel == 0) {
            return montant / mois;
        }
        return montant * (tauxMensuel * Math.pow(1 + tauxMensuel, mois))
                / (Math.pow(1 + tauxMensuel, mois) - 1);
    }

    public static double calculateMontantTotal(double mensualite, int mois) {
        return mensualite * mois;
    }

    public static double calculateCoutCredit(double montantTotal, double montant) {
        return montantTotal - montant;
    }

    public static double roundMontant(double value) {
        return Math.round(value / 1000.0) * 1000;
    }

    public static ValidationUtils.ValidationResult validateSalaire(String salaireText) {
        if (salaireText == null || salaireText.trim().isEmpty()) {
            return new ValidationUtils.ValidationResult(false, "Veuillez saisir un montant valide (ex: 2500.00).");
        }
        try {
            double salaire = Double.parseDouble(salaireText.trim());
            if (salaire <= 0) {
                return new ValidationUtils.ValidationResult(false, "Le salaire doit etre superieur a 0.");
            }
            return new ValidationUtils.ValidationResult(true, null);
        } catch (NumberFormatException e) {
            return new ValidationUtils.ValidationResult(false, "Veuillez saisir un montant valide (ex: 2500.00).");
        }
    }

    public static ValidationUtils.ValidationResult validateMotif(String motif) {
        if (motif == null || motif.trim().length() < 10) {
            return new ValidationUtils.ValidationResult(false, "Le motif doit contenir au moins 10 caracteres.");
        }
        return new ValidationUtils.ValidationResult(true, null);
    }

    public static ValidationUtils.ValidationResult validateSalaryCapacity(double salaire, double mensualite) {
        double maxAllowed = salaire * 0.33;
        if (mensualite > maxAllowed) {
            return new ValidationUtils.ValidationResult(false,
                    "Votre salaire est insuffisant pour ce credit. Mensualite: " +
                            String.format("%,.2f", mensualite) + " DT, mais le maximum autorise est " +
                            String.format("%,.2f", maxAllowed) + " DT (33% du salaire). Reduisez le montant ou augmentez la duree.");
        }
        return new ValidationUtils.ValidationResult(true, null);
    }

    public static String getClientStatusText(CreditStatus status) {
        return switch (status) {
            case PENDING -> "En attente";
            case APPROVED -> "Approuve";
            case CONTRACT_PENDING -> "Contrat en cours";
            case REJECTED -> "Rejete";
            case ACTIVE -> "Actif";
            case COMPLETED -> "Termine";
            case CANCELLED -> "Annule";
        };
    }

    public static String getClientStatusStyle(CreditStatus status) {
        return switch (status) {
            case PENDING -> "-fx-background-color: #fef3c7; -fx-text-fill: #d97706; -fx-font-size: 11px; -fx-padding: 5 12; -fx-background-radius: 6; -fx-font-weight: 600;";
            case APPROVED -> "-fx-background-color: #dcfce7; -fx-text-fill: #16a34a; -fx-font-size: 11px; -fx-padding: 5 12; -fx-background-radius: 6; -fx-font-weight: 600;";
            case CONTRACT_PENDING -> "-fx-background-color: #f3e8ff; -fx-text-fill: #7c3aed; -fx-font-size: 11px; -fx-padding: 5 12; -fx-background-radius: 6; -fx-font-weight: 600;";
            case REJECTED -> "-fx-background-color: #fee2e2; -fx-text-fill: #dc2626; -fx-font-size: 11px; -fx-padding: 5 12; -fx-background-radius: 6; -fx-font-weight: 600;";
            case ACTIVE -> "-fx-background-color: #dbeafe; -fx-text-fill: #2259d6; -fx-font-size: 11px; -fx-padding: 5 12; -fx-background-radius: 6; -fx-font-weight: 600;";
            case COMPLETED -> "-fx-background-color: #e2e8f0; -fx-text-fill: #475569; -fx-font-size: 11px; -fx-padding: 5 12; -fx-background-radius: 6; -fx-font-weight: 600;";
            case CANCELLED -> "-fx-background-color: #f1f5f9; -fx-text-fill: #94a3b8; -fx-font-size: 11px; -fx-padding: 5 12; -fx-background-radius: 6; -fx-font-weight: 600;";
        };
    }

    public static String getAdminStatusText(CreditStatus status) {
        return switch (status) {
            case PENDING -> "⏳ En attente";
            case APPROVED -> "✅ Approuvé";
            case CONTRACT_PENDING -> "📋 Contrat en attente";
            case REJECTED -> "❌ Rejeté";
            case ACTIVE -> "🟢 Actif";
            case COMPLETED -> "🏁 Complété";
            case CANCELLED -> "🚫 Annulé";
        };
    }

    public static String getAdminStatusStyle(CreditStatus status) {
        String baseStyle = "-fx-font-size: 11px; -fx-font-weight: 600; -fx-padding: 6 12; -fx-background-radius: 20; ";
        return switch (status) {
            case PENDING -> baseStyle + "-fx-background-color: #fef3c7; -fx-text-fill: #b45309;";
            case APPROVED -> baseStyle + "-fx-background-color: #dcfce7; -fx-text-fill: #16a34a;";
            case CONTRACT_PENDING -> baseStyle + "-fx-background-color: #f3e8ff; -fx-text-fill: #7c3aed;";
            case REJECTED -> baseStyle + "-fx-background-color: #fee2e2; -fx-text-fill: #dc2626;";
            case ACTIVE -> baseStyle + "-fx-background-color: #dbeafe; -fx-text-fill: #2259d6;";
            case COMPLETED -> baseStyle + "-fx-background-color: #f1f5f9; -fx-text-fill: #64748b;";
            case CANCELLED -> baseStyle + "-fx-background-color: #f1f5f9; -fx-text-fill: #94a3b8;";
        };
    }

    public static void openContractUrl(String contractUrl) {
        try {
            if (contractUrl != null && contractUrl.startsWith("http")) {
                java.awt.Desktop.getDesktop().browse(new java.net.URI(contractUrl));
            }
        } catch (Exception e) {
            System.err.println("[ERROR] Failed to open contract: " + e.getMessage());
        }
    }
}
