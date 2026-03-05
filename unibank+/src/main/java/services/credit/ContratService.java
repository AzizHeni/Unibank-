package services.credit;

import models.Contrat;
import models.Credit;
import utils.MyDatabase;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ContratService {

    private final Connection conn;

    public ContratService() {
        this.conn = MyDatabase.getInstance().getConnection();
    }

    public Contrat createContrat(Credit credit, String contractPath, int agentId) {
        String numeroContrat = String.format("CRD-%06d", credit.getIdCredit());
        LocalDate dateDebut = LocalDate.now();
        LocalDate dateFin = dateDebut.plusMonths(credit.getDureeEnMois());

        String sql = """
            INSERT INTO contrat (id_credit, id_client, id_agent, numero_contrat, chemin_fichier,
                montant_credit, taux_interet, duree_en_mois, mensualite, montant_total,
                date_debut, date_fin, date_generation, date_signature, statut)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW(), 'ACTIVE')
        """;

        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, credit.getIdCredit());
            ps.setInt(2, credit.getIdClient());
            ps.setInt(3, agentId);
            ps.setString(4, numeroContrat);
            ps.setString(5, contractPath);
            ps.setDouble(6, credit.getMontant());
            ps.setDouble(7, credit.getTauxInteret());
            ps.setInt(8, credit.getDureeEnMois());
            ps.setDouble(9, credit.getMensualite());
            ps.setDouble(10, credit.getMontantTotal());
            ps.setDate(11, Date.valueOf(dateDebut));
            ps.setDate(12, Date.valueOf(dateFin));

            int rows = ps.executeUpdate();
            if (rows > 0) {
                ResultSet rs = ps.getGeneratedKeys();
                if (rs.next()) {
                    Contrat contrat = new Contrat();
                    contrat.setIdContrat(rs.getInt(1));
                    contrat.setIdCredit(credit.getIdCredit());
                    contrat.setIdClient(credit.getIdClient());
                    contrat.setIdAgent(agentId);
                    contrat.setNumeroContrat(numeroContrat);
                    contrat.setCheminFichier(contractPath);
                    contrat.setMontantCredit(credit.getMontant());
                    contrat.setTauxInteret(credit.getTauxInteret());
                    contrat.setDureeEnMois(credit.getDureeEnMois());
                    contrat.setMensualite(credit.getMensualite());
                    contrat.setMontantTotal(credit.getMontantTotal());
                    contrat.setDateDebut(dateDebut);
                    contrat.setDateFin(dateFin);
                    contrat.setDateGeneration(LocalDateTime.now());
                    contrat.setDateSignature(LocalDateTime.now());
                    System.out.println("[CONTRAT] Created contract: " + numeroContrat);
                    return contrat;
                }
            }
        } catch (SQLException e) {
            System.err.println("[CONTRAT ERROR] Failed to create contract: " + e.getMessage());
            e.printStackTrace();
        }
        return null;
    }

    public Contrat getContratByCredit(int creditId) {
        String sql = """
            SELECT c.*, u.nom, u.prenom, u.email, u.cin
            FROM contrat c
            JOIN utilisateur u ON c.id_client = u.id_utilisateur
            WHERE c.id_credit = ?
        """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, creditId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return mapContrat(rs);
            }
        } catch (SQLException e) {
            System.err.println("[CONTRAT ERROR] " + e.getMessage());
        }
        return null;
    }

    public List<Contrat> getContratsForClient(int clientId) {
        List<Contrat> contrats = new ArrayList<>();
        String sql = """
            SELECT c.*, u.nom, u.prenom, u.email, u.cin
            FROM contrat c
            JOIN utilisateur u ON c.id_client = u.id_utilisateur
            WHERE c.id_client = ?
            ORDER BY c.date_creation DESC
        """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, clientId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                contrats.add(mapContrat(rs));
            }
        } catch (SQLException e) {
            System.err.println("[CONTRAT ERROR] " + e.getMessage());
        }
        return contrats;
    }

    public List<Contrat> getAllContrats() {
        List<Contrat> contrats = new ArrayList<>();
        String sql = """
            SELECT c.*, u.nom, u.prenom, u.email, u.cin
            FROM contrat c
            JOIN utilisateur u ON c.id_client = u.id_utilisateur
            ORDER BY c.date_creation DESC
        """;

        try (Statement stmt = conn.createStatement()) {
            ResultSet rs = stmt.executeQuery(sql);
            while (rs.next()) {
                contrats.add(mapContrat(rs));
            }
        } catch (SQLException e) {
            System.err.println("[CONTRAT ERROR] " + e.getMessage());
        }
        return contrats;
    }

    public int getTotalContratsCount() {
        String sql = "SELECT COUNT(*) FROM contrat";
        try (Statement stmt = conn.createStatement()) {
            ResultSet rs = stmt.executeQuery(sql);
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            System.err.println("[CONTRAT ERROR] " + e.getMessage());
        }
        return 0;
    }

    public int getActiveContratsCount() {
        String sql = "SELECT COUNT(*) FROM contrat WHERE statut = 'ACTIVE'";
        try (Statement stmt = conn.createStatement()) {
            ResultSet rs = stmt.executeQuery(sql);
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            System.err.println("[CONTRAT ERROR] " + e.getMessage());
        }
        return 0;
    }

    private Contrat mapContrat(ResultSet rs) throws SQLException {
        Contrat contrat = new Contrat();
        contrat.setIdContrat(rs.getInt("id_contrat"));
        contrat.setIdCredit(rs.getInt("id_credit"));
        contrat.setIdClient(rs.getInt("id_client"));
        contrat.setIdAgent(rs.getInt("id_agent"));
        contrat.setNumeroContrat(rs.getString("numero_contrat"));
        contrat.setCheminFichier(rs.getString("chemin_fichier"));
        contrat.setMontantCredit(rs.getDouble("montant_credit"));
        contrat.setTauxInteret(rs.getDouble("taux_interet"));
        contrat.setDureeEnMois(rs.getInt("duree_en_mois"));
        contrat.setMensualite(rs.getDouble("mensualite"));
        contrat.setMontantTotal(rs.getDouble("montant_total"));

        Date dateDebut = rs.getDate("date_debut");
        if (dateDebut != null) contrat.setDateDebut(dateDebut.toLocalDate());

        Date dateFin = rs.getDate("date_fin");
        if (dateFin != null) contrat.setDateFin(dateFin.toLocalDate());

        Timestamp dateGen = rs.getTimestamp("date_generation");
        if (dateGen != null) contrat.setDateGeneration(dateGen.toLocalDateTime());

        Timestamp dateSig = rs.getTimestamp("date_signature");
        if (dateSig != null) contrat.setDateSignature(dateSig.toLocalDateTime());

        contrat.setStatut(rs.getString("statut"));

        Timestamp dateCreation = rs.getTimestamp("date_creation");
        if (dateCreation != null) contrat.setDateCreation(dateCreation.toLocalDateTime());

        Timestamp dateMaj = rs.getTimestamp("date_maj");
        if (dateMaj != null) contrat.setDateMaj(dateMaj.toLocalDateTime());

        contrat.setClientNom(rs.getString("nom"));
        contrat.setClientPrenom(rs.getString("prenom"));
        contrat.setClientEmail(rs.getString("email"));
        contrat.setClientCin(rs.getString("cin"));

        return contrat;
    }

    // stats: count contrats by type_contrat (from credit table)
    public java.util.Map<String, Integer> getContratTypeDistribution() {
        java.util.Map<String, Integer> distribution = new java.util.LinkedHashMap<>();
        String sql = "SELECT cr.type_contrat, COUNT(*) as cnt FROM contrat c " +
                "JOIN credit cr ON c.id_credit = cr.id_credit " +
                "WHERE cr.type_contrat IS NOT NULL " +
                "GROUP BY cr.type_contrat ORDER BY cnt DESC";
        try (Statement stmt = conn.createStatement()) {
            ResultSet rs = stmt.executeQuery(sql);
            while (rs.next()) {
                distribution.put(rs.getString("type_contrat"), rs.getInt("cnt"));
            }
        } catch (SQLException e) {
            System.err.println("[CONTRAT ERROR] " + e.getMessage());
        }
        return distribution;
    }

    // stats: average contract amount
    public double getAverageContratAmount() {
        String sql = "SELECT AVG(montant_credit) FROM contrat";
        try (Statement stmt = conn.createStatement()) {
            ResultSet rs = stmt.executeQuery(sql);
            if (rs.next()) return rs.getDouble(1);
        } catch (SQLException e) {
            System.err.println("[CONTRAT ERROR] " + e.getMessage());
        }
        return 0;
    }

    // stats: average contract duration
    public double getAverageContratDuration() {
        String sql = "SELECT AVG(duree_en_mois) FROM contrat";
        try (Statement stmt = conn.createStatement()) {
            ResultSet rs = stmt.executeQuery(sql);
            if (rs.next()) return rs.getDouble(1);
        } catch (SQLException e) {
            System.err.println("[CONTRAT ERROR] " + e.getMessage());
        }
        return 0;
    }

    // stats: total montant of all contrats
    public double getTotalContratAmount() {
        String sql = "SELECT COALESCE(SUM(montant_credit), 0) FROM contrat";
        try (Statement stmt = conn.createStatement()) {
            ResultSet rs = stmt.executeQuery(sql);
            if (rs.next()) return rs.getDouble(1);
        } catch (SQLException e) {
            System.err.println("[CONTRAT ERROR] " + e.getMessage());
        }
        return 0;
    }
}
