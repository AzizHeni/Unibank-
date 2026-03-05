package services.carte;

import utils.MyDatabase;

import java.sql.*;
import java.time.LocalDateTime;

/**
 * Service for card transactions with built-in fraud detection via AI rules.
 */
public class TransactionCarteService {

    private Connection getConnection() {
        return MyDatabase.getInstance().getConnection();
    }

    // ──────────────────────────────────────────────────────────────────────────
    // EFFECTUER TRANSACTION – debit card, record, fraud-check
    // ──────────────────────────────────────────────────────────────────────────
    public boolean effectuerTransaction(int carteId, String type,
                                        String description, double montant) {
        try {
            Connection cnx = getConnection();

            // 1. Check current balance
            PreparedStatement checkPs = cnx.prepareStatement("SELECT solde FROM cartes WHERE id = ?");
            checkPs.setInt(1, carteId);
            ResultSet rs = checkPs.executeQuery();

            if (!rs.next()) {
                System.out.println("[TX] Carte not found: " + carteId);
                return false;
            }

            double soldeActuel = rs.getDouble("solde");

            // 2. Verify sufficient balance
            if (soldeActuel < montant) {
                insertTransaction(carteId, type, description, montant, "FAILED");
                System.out.println("[TX] Solde insuffisant !");
                return false;
            }

            // 3. Deduct balance
            double nouveauSolde = soldeActuel - montant;
            PreparedStatement updatePs = cnx.prepareStatement("UPDATE cartes SET solde = ? WHERE id = ?");
            updatePs.setDouble(1, nouveauSolde);
            updatePs.setInt(2, carteId);
            updatePs.executeUpdate();

            // 4. Insert SUCCESS transaction
            insertTransaction(carteId, type, description, montant, "SUCCESS");
            System.out.println("[TX] Transaction réussie ! Nouveau solde = " + nouveauSolde);

            // 5. Fraud detection
            FraudAIService fraudService = new FraudAIService();
            double riskScore = fraudService.calculateRiskSimple(montant);
            System.out.println("[TX] Risk score = " + riskScore);

            if (riskScore > 0.7) {
                System.out.println("[TX] ⚠ Fraud detected! Blocking card...");
                CarteService carteService = new CarteService();
                carteService.blockCarte(carteId);

                String clientPhone = carteService.getClientPhone(carteId);
                if (clientPhone != null) {
                    SmsService smsService = new SmsService();
                    smsService.sendSms(clientPhone,
                            "⚠ UniBank+ : Transaction suspecte détectée. Votre carte a été bloquée.");
                }
            }

            return true;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // INSERT TRANSACTION record
    // ──────────────────────────────────────────────────────────────────────────
    private void insertTransaction(int carteId, String type, String description,
                                   double montant, String statut) throws SQLException {
        String sql = "INSERT INTO transaction_carte " +
                     "(carte_id, type, description, montant, statut, date_transaction) " +
                     "VALUES (?, ?, ?, ?, ?, ?)";
        PreparedStatement ps = getConnection().prepareStatement(sql);
        ps.setInt(1, carteId);
        ps.setString(2, type);
        ps.setString(3, description);
        ps.setDouble(4, montant);
        ps.setString(5, statut);
        ps.setObject(6, LocalDateTime.now());
        ps.executeUpdate();
    }
}
