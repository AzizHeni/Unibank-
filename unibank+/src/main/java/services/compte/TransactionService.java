package services.compte;

import models.TransactionBancaire;
import models.TransactionType;
import utils.MyDatabase;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class TransactionService {

    private Connection connection;

    public TransactionService() {
        this.connection = MyDatabase.getInstance().getConnection();
    }

    public TransactionBancaire createTransaction(TransactionBancaire t) throws SQLException {
        String sql = """
            INSERT INTO transaction_bancaire (id_compte_source, id_compte_destination, type, montant, description)
            VALUES (?, ?, ?, ?, ?)
        """;
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, t.getIdCompteSource());
            if (t.getIdCompteDestination() != null) {
                ps.setInt(2, t.getIdCompteDestination());
            } else {
                ps.setNull(2, Types.INTEGER);
            }
            ps.setString(3, t.getType().name());
            ps.setDouble(4, t.getMontant());
            ps.setString(5, t.getDescription());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    t.setIdTransaction(rs.getInt(1));
                    return t;
                }
            }
        }
        return null;
    }

    public void effectuerVirement(int compteSourceId, int compteDestId, double montant, String description) throws SQLException {
        connection.setAutoCommit(false);
        try {
            PreparedStatement checkSource = connection.prepareStatement("SELECT solde FROM compte WHERE id_compte = ? AND est_actif = TRUE");
            checkSource.setInt(1, compteSourceId);
            ResultSet rs = checkSource.executeQuery();
            if (!rs.next()) throw new SQLException("Compte source introuvable ou inactif");
            double soldeSource = rs.getDouble("solde");
            if (soldeSource < montant) throw new SQLException("Solde insuffisant");
            checkSource.close();

            PreparedStatement checkDest = connection.prepareStatement("SELECT id_compte FROM compte WHERE id_compte = ? AND est_actif = TRUE");
            checkDest.setInt(1, compteDestId);
            ResultSet rsDest = checkDest.executeQuery();
            if (!rsDest.next()) throw new SQLException("Compte destinataire introuvable ou inactif");
            checkDest.close();

            PreparedStatement debit = connection.prepareStatement("UPDATE compte SET solde = solde - ? WHERE id_compte = ?");
            debit.setDouble(1, montant);
            debit.setInt(2, compteSourceId);
            debit.executeUpdate();
            debit.close();

            PreparedStatement credit = connection.prepareStatement("UPDATE compte SET solde = solde + ? WHERE id_compte = ?");
            credit.setDouble(1, montant);
            credit.setInt(2, compteDestId);
            credit.executeUpdate();
            credit.close();

            TransactionBancaire t = new TransactionBancaire(compteSourceId, TransactionType.VIREMENT, montant, description);
            t.setIdCompteDestination(compteDestId);
            createTransaction(t);

            connection.commit();
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    public void effectuerRetrait(int compteId, double montant, String description) throws SQLException {
        connection.setAutoCommit(false);
        try {
            PreparedStatement check = connection.prepareStatement("SELECT solde FROM compte WHERE id_compte = ? AND est_actif = TRUE");
            check.setInt(1, compteId);
            ResultSet rs = check.executeQuery();
            if (!rs.next()) throw new SQLException("Compte introuvable ou inactif");
            double solde = rs.getDouble("solde");
            if (solde < montant) throw new SQLException("Solde insuffisant");
            check.close();

            PreparedStatement debit = connection.prepareStatement("UPDATE compte SET solde = solde - ? WHERE id_compte = ?");
            debit.setDouble(1, montant);
            debit.setInt(2, compteId);
            debit.executeUpdate();
            debit.close();

            TransactionBancaire t = new TransactionBancaire(compteId, TransactionType.RETRAIT, montant, description);
            createTransaction(t);

            connection.commit();
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    public void effectuerDepot(int compteId, double montant, String description) throws SQLException {
        connection.setAutoCommit(false);
        try {
            PreparedStatement check = connection.prepareStatement("SELECT id_compte FROM compte WHERE id_compte = ? AND est_actif = TRUE");
            check.setInt(1, compteId);
            ResultSet rs = check.executeQuery();
            if (!rs.next()) throw new SQLException("Compte introuvable ou inactif");
            check.close();

            PreparedStatement credit = connection.prepareStatement("UPDATE compte SET solde = solde + ? WHERE id_compte = ?");
            credit.setDouble(1, montant);
            credit.setInt(2, compteId);
            credit.executeUpdate();
            credit.close();

            TransactionBancaire t = new TransactionBancaire(compteId, TransactionType.DEPOT, montant, description);
            createTransaction(t);

            connection.commit();
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    public List<TransactionBancaire> getTransactionsByCompteId(int compteId) throws SQLException {
        String sql = """
            SELECT t.*,
                   cs.numero_compte AS source_numero, us.nom AS source_nom, us.prenom AS source_prenom,
                   cd.numero_compte AS dest_numero, ud.nom AS dest_nom, ud.prenom AS dest_prenom
            FROM transaction_bancaire t
            JOIN compte cs ON t.id_compte_source = cs.id_compte
            JOIN utilisateur us ON cs.id_utilisateur = us.id_utilisateur
            LEFT JOIN compte cd ON t.id_compte_destination = cd.id_compte
            LEFT JOIN utilisateur ud ON cd.id_utilisateur = ud.id_utilisateur
            WHERE t.id_compte_source = ? OR t.id_compte_destination = ?
            ORDER BY t.date_creation DESC
        """;
        List<TransactionBancaire> list = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, compteId);
            ps.setInt(2, compteId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapTransaction(rs));
                }
            }
        }
        return list;
    }

    public List<TransactionBancaire> getAllTransactions() throws SQLException {
        String sql = """
            SELECT t.*,
                   cs.numero_compte AS source_numero, us.nom AS source_nom, us.prenom AS source_prenom,
                   cd.numero_compte AS dest_numero, ud.nom AS dest_nom, ud.prenom AS dest_prenom
            FROM transaction_bancaire t
            JOIN compte cs ON t.id_compte_source = cs.id_compte
            JOIN utilisateur us ON cs.id_utilisateur = us.id_utilisateur
            LEFT JOIN compte cd ON t.id_compte_destination = cd.id_compte
            LEFT JOIN utilisateur ud ON cd.id_utilisateur = ud.id_utilisateur
            ORDER BY t.date_creation DESC
        """;
        List<TransactionBancaire> list = new ArrayList<>();
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                list.add(mapTransaction(rs));
            }
        }
        return list;
    }

    public int getTotalTransactions() throws SQLException {
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM transaction_bancaire")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public int getTransactionCountByType(TransactionType type) throws SQLException {
        String sql = "SELECT COUNT(*) FROM transaction_bancaire WHERE type = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, type.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public int getTransactionCountByCompteAndType(int compteId, TransactionType type) throws SQLException {
        String sql = "SELECT COUNT(*) FROM transaction_bancaire WHERE id_compte_source = ? AND type = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, compteId);
            ps.setString(2, type.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public double getTotalByCompteAndType(int compteId, TransactionType type) throws SQLException {
        String sql = "SELECT COALESCE(SUM(montant), 0) FROM transaction_bancaire WHERE id_compte_source = ? AND type = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, compteId);
            ps.setString(2, type.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getDouble(1) : 0;
            }
        }
    }

    public double getDepotsByCompte(int compteId) throws SQLException {
        String sql = """
            SELECT COALESCE(SUM(montant), 0) FROM transaction_bancaire
            WHERE (id_compte_source = ? AND type = 'DEPOT')
               OR (id_compte_destination = ? AND type = 'VIREMENT')
        """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, compteId);
            ps.setInt(2, compteId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getDouble(1) : 0;
            }
        }
    }

    public double getRetraitsByCompte(int compteId) throws SQLException {
        String sql = """
            SELECT COALESCE(SUM(montant), 0) FROM transaction_bancaire
            WHERE id_compte_source = ? AND (type = 'RETRAIT' OR type = 'VIREMENT')
        """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, compteId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getDouble(1) : 0;
            }
        }
    }

    private TransactionBancaire mapTransaction(ResultSet rs) throws SQLException {
        TransactionBancaire t = new TransactionBancaire();
        t.setIdTransaction(rs.getInt("id_transaction"));
        t.setIdCompteSource(rs.getInt("id_compte_source"));
        int dest = rs.getInt("id_compte_destination");
        t.setIdCompteDestination(rs.wasNull() ? null : dest);
        t.setType(TransactionType.valueOf(rs.getString("type")));
        t.setMontant(rs.getDouble("montant"));
        t.setDescription(rs.getString("description"));
        Timestamp ts = rs.getTimestamp("date_creation");
        if (ts != null) t.setDateCreation(ts.toLocalDateTime());
        t.setSourceNumeroCompte(rs.getString("source_numero"));
        t.setSourceNomClient(rs.getString("source_prenom") + " " + rs.getString("source_nom"));
        String destNumero = rs.getString("dest_numero");
        if (destNumero != null) {
            t.setDestinationNumeroCompte(destNumero);
            t.setDestinationNomClient(rs.getString("dest_prenom") + " " + rs.getString("dest_nom"));
        }
        return t;
    }
}
