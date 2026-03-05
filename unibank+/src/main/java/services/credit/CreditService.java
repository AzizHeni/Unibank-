package services.credit;

import models.Credit;
import models.CreditStatus;
import models.TypeContrat;
import utils.MyDatabase;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class CreditService {

    private final Connection conn;

    public CreditService() {
        this.conn = MyDatabase.getInstance().getConnection();
    }

    public boolean createCreditRequest(Credit credit) {
        String sql = """
            INSERT INTO credit (id_client, montant, taux_interet, duree_en_mois, mensualite, montant_total, statut, motif_demande, salaire_mensuel)
            VALUES (?, ?, ?, ?, ?, ?, 'PENDING', ?, ?)
        """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, credit.getIdClient());
            ps.setDouble(2, credit.getMontant());
            ps.setDouble(3, credit.getTauxInteret());
            ps.setInt(4, credit.getDureeEnMois());
            ps.setDouble(5, credit.getMensualite());
            ps.setDouble(6, credit.getMontantTotal());
            ps.setString(7, credit.getMotifDemande());
            ps.setDouble(8, credit.getSalaireMensuel());
            int rows = ps.executeUpdate();
            if (rows > 0) {
                ResultSet rs = ps.getGeneratedKeys();
                if (rs.next()) {
                    credit.setIdCredit(rs.getInt(1));
                }
                System.out.println("[CREDIT] Credit request created ID=" + credit.getIdCredit());
                return true;
            }
        } catch (SQLException e) {
            System.err.println("[CREDIT ERROR] Failed to create credit request: " + e.getMessage());
            e.printStackTrace();
        }
        return false;
    }

    public boolean updateCreditRequest(Credit credit) {
        String sql = """
            UPDATE credit SET montant = ?, taux_interet = ?, duree_en_mois = ?, mensualite = ?, montant_total = ?,
                             motif_demande = ?, salaire_mensuel = ?
            WHERE id_credit = ? AND statut = 'PENDING'
        """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDouble(1, credit.getMontant());
            ps.setDouble(2, credit.getTauxInteret());
            ps.setInt(3, credit.getDureeEnMois());
            ps.setDouble(4, credit.getMensualite());
            ps.setDouble(5, credit.getMontantTotal());
            ps.setString(6, credit.getMotifDemande());
            ps.setDouble(7, credit.getSalaireMensuel());
            ps.setInt(8, credit.getIdCredit());
            int rows = ps.executeUpdate();
            if (rows > 0) {
                System.out.println("[CREDIT] Credit request updated ID=" + credit.getIdCredit());
                return true;
            }
        } catch (SQLException e) {
            System.err.println("[CREDIT ERROR] Failed to update credit request: " + e.getMessage());
            e.printStackTrace();
        }
        return false;
    }

    public boolean submitContractChoice(int creditId, int clientId, TypeContrat typeContrat, String motifChoix,
                                        LocalDate datePrise, LocalDate dateDebutPaiement) {
        String sql = """
            UPDATE credit SET type_contrat = ?, motif_choix_contrat = ?, date_prise = ?, date_debut_paiement = ?,
                             taux_interet = ?, mensualite = ?, montant_total = ?, statut = 'CONTRACT_PENDING'
            WHERE id_credit = ? AND id_client = ? AND statut = 'APPROVED'
        """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            Credit credit = getCreditById(creditId);
            if (credit == null) return false;
            double tauxEffectif = credit.getTauxInteret() + typeContrat.getMajorationTaux();
            double tauxMensuel = tauxEffectif / 100.0 / 12.0;
            int mois = credit.getDureeEnMois();
            double montant = credit.getMontant();
            double mensualite = tauxMensuel == 0 ? montant / mois :
                    montant * (tauxMensuel * Math.pow(1 + tauxMensuel, mois)) / (Math.pow(1 + tauxMensuel, mois) - 1);
            double montantTotal = mensualite * mois;

            ps.setString(1, typeContrat.name());
            ps.setString(2, motifChoix);
            ps.setDate(3, Date.valueOf(datePrise));
            ps.setDate(4, Date.valueOf(dateDebutPaiement));
            ps.setDouble(5, tauxEffectif);
            ps.setDouble(6, mensualite);
            ps.setDouble(7, montantTotal);
            ps.setInt(8, creditId);
            ps.setInt(9, clientId);
            int rows = ps.executeUpdate();
            if (rows > 0) {
                System.out.println("[CREDIT] Contract choice submitted for credit #" + creditId);
                return true;
            }
        } catch (SQLException e) {
            System.err.println("[CREDIT ERROR] Failed to submit contract choice: " + e.getMessage());
            e.printStackTrace();
        }
        return false;
    }

    public boolean cancelCredit(int creditId, int clientId) {
        String sql = "UPDATE credit SET statut = 'CANCELLED' WHERE id_credit = ? AND id_client = ? AND statut = 'PENDING'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, creditId);
            ps.setInt(2, clientId);
            int rows = ps.executeUpdate();
            if (rows > 0) {
                System.out.println("[CREDIT] Credit #" + creditId + " cancelled by client #" + clientId);
                return true;
            }
        } catch (SQLException e) {
            System.err.println("[CREDIT ERROR] Failed to cancel credit: " + e.getMessage());
            e.printStackTrace();
        }
        return false;
    }

    public List<Credit> getCreditsForClient(int clientId) {
        List<Credit> credits = new ArrayList<>();
        String sql = """
            SELECT c.*, u.nom, u.prenom, u.email, u.cin
            FROM credit c
            JOIN utilisateur u ON c.id_client = u.id_utilisateur
            WHERE c.id_client = ?
            ORDER BY c.date_creation DESC
        """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, clientId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                credits.add(mapCredit(rs));
            }
        } catch (SQLException e) {
            System.err.println("[CREDIT ERROR] Failed to get credits for client: " + e.getMessage());
            e.printStackTrace();
        }
        return credits;
    }

    public List<Credit> getAllPendingCredits() {
        return getCreditsByStatus(CreditStatus.PENDING);
    }

    public List<Credit> getAllCredits() {
        List<Credit> credits = new ArrayList<>();
        String sql = """
            SELECT c.*, u.nom, u.prenom, u.email, u.cin
            FROM credit c
            JOIN utilisateur u ON c.id_client = u.id_utilisateur
            ORDER BY c.date_creation DESC
        """;
        try (Statement stmt = conn.createStatement()) {
            ResultSet rs = stmt.executeQuery(sql);
            while (rs.next()) {
                credits.add(mapCredit(rs));
            }
        } catch (SQLException e) {
            System.err.println("[CREDIT ERROR] Failed to get all credits: " + e.getMessage());
            e.printStackTrace();
        }
        return credits;
    }

    public List<Credit> getCreditsByStatus(CreditStatus status) {
        List<Credit> credits = new ArrayList<>();
        String sql = """
            SELECT c.*, u.nom, u.prenom, u.email, u.cin
            FROM credit c
            JOIN utilisateur u ON c.id_client = u.id_utilisateur
            WHERE c.statut = ?
            ORDER BY c.date_creation DESC
        """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                credits.add(mapCredit(rs));
            }
        } catch (SQLException e) {
            System.err.println("[CREDIT ERROR] Failed to get credits by status: " + e.getMessage());
            e.printStackTrace();
        }
        return credits;
    }

    public boolean approveCredit(int creditId, int agentId) {
        String sql = """
            UPDATE credit SET statut = 'APPROVED', id_agent = ?, date_traitement = NOW()
            WHERE id_credit = ? AND statut = 'PENDING'
        """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, agentId);
            ps.setInt(2, creditId);
            int rows = ps.executeUpdate();
            if (rows > 0) {
                System.out.println("[CREDIT] Credit #" + creditId + " approved by agent #" + agentId);
                return true;
            }
        } catch (SQLException e) {
            System.err.println("[CREDIT ERROR] Failed to approve credit: " + e.getMessage());
            e.printStackTrace();
        }
        return false;
    }

    public boolean activateCredit(int creditId) {
        String sql = "UPDATE credit SET statut = 'ACTIVE' WHERE id_credit = ? AND statut = 'CONTRACT_PENDING'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, creditId);
            int rows = ps.executeUpdate();
            if (rows > 0) {
                System.out.println("[CREDIT] Credit #" + creditId + " activated.");
                return true;
            }
        } catch (SQLException e) {
            System.err.println("[CREDIT ERROR] Failed to activate credit: " + e.getMessage());
            e.printStackTrace();
        }
        return false;
    }

    public boolean rejectCredit(int creditId, int agentId, String motifRejet) {
        String sql = """
            UPDATE credit SET statut = 'REJECTED', id_agent = ?, motif_rejet = ?, date_traitement = NOW()
            WHERE id_credit = ? AND statut = 'PENDING'
        """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, agentId);
            ps.setString(2, motifRejet);
            ps.setInt(3, creditId);
            int rows = ps.executeUpdate();
            if (rows > 0) {
                System.out.println("[CREDIT] Credit #" + creditId + " rejected by agent #" + agentId);
                return true;
            }
        } catch (SQLException e) {
            System.err.println("[CREDIT ERROR] Failed to reject credit: " + e.getMessage());
            e.printStackTrace();
        }
        return false;
    }

    public boolean updateContractPath(int creditId, String contractPath) {
        String sql = "UPDATE credit SET contract_path = ? WHERE id_credit = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, contractPath);
            ps.setInt(2, creditId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[CREDIT ERROR] Failed to update contract path: " + e.getMessage());
            e.printStackTrace();
        }
        return false;
    }

    public Credit getCreditById(int creditId) {
        String sql = """
            SELECT c.*, u.nom, u.prenom, u.email, u.cin
            FROM credit c
            JOIN utilisateur u ON c.id_client = u.id_utilisateur
            WHERE c.id_credit = ?
        """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, creditId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return mapCredit(rs);
            }
        } catch (SQLException e) {
            System.err.println("[CREDIT ERROR] Failed to get credit by id: " + e.getMessage());
            e.printStackTrace();
        }
        return null;
    }

    public int getPendingCreditsCount() {
        String sql = "SELECT COUNT(*) FROM credit WHERE statut = 'PENDING'";
        try (Statement stmt = conn.createStatement()) {
            ResultSet rs = stmt.executeQuery(sql);
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public int getTotalCreditsCount() {
        String sql = "SELECT COUNT(*) FROM credit";
        try (Statement stmt = conn.createStatement()) {
            ResultSet rs = stmt.executeQuery(sql);
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public double getTotalApprovedAmount() {
        String sql = "SELECT COALESCE(SUM(montant), 0) FROM credit WHERE statut IN ('APPROVED', 'ACTIVE', 'COMPLETED')";
        try (Statement stmt = conn.createStatement()) {
            ResultSet rs = stmt.executeQuery(sql);
            if (rs.next()) return rs.getDouble(1);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public double getAverageApprovedAmount() {
        String sql = "SELECT COALESCE(AVG(montant), 0) FROM credit WHERE statut IN ('APPROVED', 'CONTRACT_PENDING', 'ACTIVE', 'COMPLETED')";
        try (Statement stmt = conn.createStatement()) {
            ResultSet rs = stmt.executeQuery(sql);
            if (rs.next()) return rs.getDouble(1);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public boolean hasActiveOrPendingCredit(int clientId) {
        String sql = "SELECT COUNT(*) FROM credit WHERE id_client = ? AND statut IN ('PENDING', 'APPROVED', 'CONTRACT_PENDING', 'ACTIVE')";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, clientId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt(1) > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    private Credit mapCredit(ResultSet rs) throws SQLException {
        Credit credit = new Credit();
        credit.setIdCredit(rs.getInt("id_credit"));
        credit.setIdClient(rs.getInt("id_client"));
        credit.setIdAgent(rs.getInt("id_agent"));
        credit.setMontant(rs.getDouble("montant"));
        credit.setTauxInteret(rs.getDouble("taux_interet"));
        credit.setDureeEnMois(rs.getInt("duree_en_mois"));
        credit.setMensualite(rs.getDouble("mensualite"));
        credit.setMontantTotal(rs.getDouble("montant_total"));
        credit.setStatut(CreditStatus.valueOf(rs.getString("statut")));
        credit.setMotifDemande(rs.getString("motif_demande"));
        credit.setMotifRejet(rs.getString("motif_rejet"));
        credit.setContractPath(rs.getString("contract_path"));

        credit.setSalaireMensuel(rs.getDouble("salaire_mensuel"));
        String typeContratStr = rs.getString("type_contrat");
        if (typeContratStr != null) {
            credit.setTypeContrat(TypeContrat.valueOf(typeContratStr));
        }
        credit.setMotifChoixContrat(rs.getString("motif_choix_contrat"));
        Date datePrise = rs.getDate("date_prise");
        if (datePrise != null) credit.setDatePrise(datePrise.toLocalDate());
        Date dateDebutPaiement = rs.getDate("date_debut_paiement");
        if (dateDebutPaiement != null) credit.setDateDebutPaiement(dateDebutPaiement.toLocalDate());

        Timestamp dateCreation = rs.getTimestamp("date_creation");
        if (dateCreation != null) credit.setDateCreation(dateCreation.toLocalDateTime());

        Timestamp dateTraitement = rs.getTimestamp("date_traitement");
        if (dateTraitement != null) credit.setDateTraitement(dateTraitement.toLocalDateTime());

        Timestamp dateMaj = rs.getTimestamp("date_maj");
        if (dateMaj != null) credit.setDateMaj(dateMaj.toLocalDateTime());

        credit.setClientNom(rs.getString("nom"));
        credit.setClientPrenom(rs.getString("prenom"));
        credit.setClientEmail(rs.getString("email"));
        credit.setClientCin(rs.getString("cin"));

        return credit;
    }
}
