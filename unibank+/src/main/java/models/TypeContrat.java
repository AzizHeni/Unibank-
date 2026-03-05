package models;

public enum TypeContrat {
    PRELEVEMENT_AUTOMATIQUE,
    PAIEMENT_MENSUEL,
    PAIEMENT_DIFFERE;

    public String getDisplayName() {
        return switch (this) {
            case PRELEVEMENT_AUTOMATIQUE -> "Prelevement Automatique";
            case PAIEMENT_MENSUEL -> "Paiement Mensuel (Versement/Cheque)";
            case PAIEMENT_DIFFERE -> "Paiement Differe";
        };
    }

    public String getDescription() {
        return switch (this) {
            case PRELEVEMENT_AUTOMATIQUE -> "Le montant de la mensualite est preleve automatiquement de votre compte chaque mois. Aucuns frais supplementaires si le solde est suffisant.";
            case PAIEMENT_MENSUEL -> "Vous effectuez le paiement chaque mois par versement ou cheque. Des penalites de 3% par mois de retard sont appliquees en cas de non-paiement.";
            case PAIEMENT_DIFFERE -> "Vous beneficiez d'un delai de grace avant le premier paiement. Taux majore de 0.5%. Penalites de 2% par mois de retard apres la periode de grace.";
        };
    }

    public double getPenaliteRetard() {
        return switch (this) {
            case PRELEVEMENT_AUTOMATIQUE -> 1.5;
            case PAIEMENT_MENSUEL -> 3.0;
            case PAIEMENT_DIFFERE -> 2.0;
        };
    }

    public double getMajorationTaux() {
        return switch (this) {
            case PRELEVEMENT_AUTOMATIQUE -> 0.0;
            case PAIEMENT_MENSUEL -> 0.0;
            case PAIEMENT_DIFFERE -> 0.5;
        };
    }
}
