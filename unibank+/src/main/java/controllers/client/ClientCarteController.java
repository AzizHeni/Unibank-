package controllers.client;

import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;
import models.Carte;
import models.Utilisateur;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import services.carte.CarteService;
import services.carte.CardSecurityService;
import utils.MyDatabase;

import java.io.File;
import java.io.FileOutputStream;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

/**
 * Controller for the client's card management panel (embedded inside ClientDashboard).
 *
 * <p>Responsibilities:
 * <ul>
 *   <li>Display cards as styled cards (VISA/MasterCard)</li>
 *   <li>Block, edit, delete, top-up cards</li>
 *   <li>Open "Add card" and "Edit card" dialogs</li>
 *   <li>Navigate to Transaction history and Forex converter</li>
 *   <li>Export transactions as a professional PDF</li>
 * </ul>
 */
public class ClientCarteController {

    // ── FXML bindings ─────────────────────────────────────────────────────────
    @FXML private VBox         cardsContainer;

    // ── State ─────────────────────────────────────────────────────────────────
    private Utilisateur         currentUser;
    private final CarteService  carteService    = new CarteService();

    // ──────────────────────────────────────────────────────────────────────────
    // Called by ClientDashboardController after FXML load
    // ──────────────────────────────────────────────────────────────────────────
    public void initData(Utilisateur user) {
        this.currentUser = user;
        refreshTable();
    }

    @FXML
    public void initialize() {
        // No-op – data initialised via initData()
    }

    // ──────────────────────────────────────────────────────────────────────────
    // REFRESH card list
    // ──────────────────────────────────────────────────────────────────────────
    public void refreshTable() {
        if (currentUser == null) return;
        cardsContainer.getChildren().clear();

        for (Carte c : carteService.getCartesByUser(currentUser.getId())) {
            cardsContainer.getChildren().add(buildCardWidget(c));
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // BUILD individual card widget
    // ──────────────────────────────────────────────────────────────────────────
    private VBox buildCardWidget(Carte c) {
        VBox card = new VBox();
        card.setPrefWidth(400);
        card.setSpacing(15);
        card.setPadding(new Insets(20));
        card.setStyle(cardStyle(false));

        // ── Balance header ────────────────────────────────────────────────────
        VBox balanceHeader = new VBox(5);
        balanceHeader.setPadding(new Insets(15));
        balanceHeader.setStyle("-fx-background-color: linear-gradient(to right, #2259d6, #2c83fe); -fx-background-radius:15;");

        Label balanceTitle = new Label("Solde disponible");
        balanceTitle.setStyle("-fx-text-fill:white; -fx-font-size:12px;");

        Label soldeLabel = new Label(String.format("%.2f TND", c.getSolde()));
        soldeLabel.setStyle("-fx-text-fill:white; -fx-font-size:22px; -fx-font-weight:bold;");

        balanceHeader.getChildren().addAll(balanceTitle, soldeLabel);

        // ── Card info ─────────────────────────────────────────────────────────
        HBox infoSection = new HBox(15);
        infoSection.setAlignment(Pos.CENTER_LEFT);

        ImageView cardIcon = new ImageView();
        try {
            String iconPath = "VISA".equalsIgnoreCase(c.getTypeCarte()) ||
                              (c.getTypeCarte() != null && c.getTypeCarte().toLowerCase().contains("visa"))
                              ? "/assets/visa.png" : "/assets/mastercard.png";
            cardIcon.setImage(new Image(getClass().getResource(iconPath).toExternalForm()));
        } catch (Exception ignored) {}
        cardIcon.setFitHeight(35);
        cardIcon.setFitWidth(55);

        VBox textInfo = new VBox(4);
        textInfo.getChildren().addAll(
                styledLabel(c.getCardNumber() != null ? c.getCardNumber() : "En attente d'approbation",
                            "-fx-font-size:15px; -fx-font-weight:bold;"),
                styledLabel(c.getExpirationDate() != null ? "Expire: " + c.getExpirationDate() : "",
                            "-fx-font-size:12px; -fx-text-fill:#64748b;"),
                styledLabel("Titulaire: " + c.getNom(), "-fx-font-size:12px;"),
                statusLabel(c.getStatus())
        );
        infoSection.getChildren().addAll(cardIcon, textInfo);

        // ── Action buttons ────────────────────────────────────────────────────
        HBox buttons = new HBox(8);

        Button blockBtn    = btn("🔒 Bloquer",    "#f59e0b");
        Button editBtn     = btn("✏ Modifier",   "#2259d6");
        Button deleteBtn   = btn("🗑 Supprimer",  "#dc2626");
        Button alimenterBtn = btn("💰 Alimenter", "#16a34a");

        blockBtn.setOnAction(e -> {
            carteService.blockCarte(c.getId());
            refreshTable();
        });

        editBtn.setOnAction(e -> openEditForm(c));

        deleteBtn.setOnAction(e -> {
            Alert dlg = confirm("Supprimer cette carte ?", "Cette action est irréversible.");
            dlg.showAndWait().ifPresent(r -> {
                if (r == ButtonType.OK) { carteService.deleteCarte(c.getId()); refreshTable(); }
            });
        });

        alimenterBtn.setOnAction(e -> handleAlimentation(c));

        if ("BLOQUEE".equals(c.getStatus())) {
            blockBtn.setDisable(true);
            editBtn.setDisable(true);
            alimenterBtn.setDisable(true);
        }
        if (!"APPROUVEE".equals(c.getStatus())) {
            alimenterBtn.setDisable(true);
        }

        buttons.getChildren().addAll(blockBtn, editBtn, deleteBtn, alimenterBtn);

        // ── Hover effect ──────────────────────────────────────────────────────
        card.setOnMouseEntered(e -> card.setStyle(cardStyle(true)));
        card.setOnMouseExited(e  -> card.setStyle(cardStyle(false)));

        card.getChildren().addAll(balanceHeader, infoSection, buttons);
        return card;
    }

    // ──────────────────────────────────────────────────────────────────────────
    // ALIMENTATION with PIN dialog
    // ──────────────────────────────────────────────────────────────────────────
    private void handleAlimentation(Carte c) {
        TextInputDialog amountDlg = new TextInputDialog();
        amountDlg.setTitle("Alimenter Carte");
        amountDlg.setHeaderText("Entrer le montant");
        amountDlg.setContentText("Montant :");

        amountDlg.showAndWait().ifPresent(amountInput -> {
            try {
                double montant = Double.parseDouble(amountInput);
                if (montant <= 0) { showAlert("Montant invalide !"); return; }
                if (!"APPROUVEE".equals(c.getStatus())) { showAlert("La carte doit être APPROUVEE."); return; }

                // PIN dialog
                Dialog<String> pinDlg = new Dialog<>();
                pinDlg.setTitle("Sécurité PIN");
                pinDlg.setHeaderText("Entrer votre code PIN");
                ButtonType validateBtn = new ButtonType("Valider", ButtonBar.ButtonData.OK_DONE);
                pinDlg.getDialogPane().getButtonTypes().addAll(validateBtn, ButtonType.CANCEL);
                PasswordField pinField = new PasswordField();
                pinField.setPromptText("PIN (4 chiffres)");
                pinField.textProperty().addListener((obs, ov, nv) -> {
                    if (!nv.matches("\\d*")) pinField.setText(nv.replaceAll("[^\\d]", ""));
                    if (nv.length() > 4)     pinField.setText(nv.substring(0, 4));
                });
                pinDlg.getDialogPane().setContent(pinField);
                pinDlg.setResultConverter(db -> db == validateBtn ? pinField.getText() : null);

                pinDlg.showAndWait().ifPresent(pin -> {
                    if (pin.length() != 4) { showAlert("Le PIN doit contenir 4 chiffres !"); return; }
                    boolean valid = new CardSecurityService().verifyPin(c.getId(), pin);
                    if (valid) {
                        carteService.alimenterCarte(c.getId(), montant);
                        showAlert("Alimentation réussie : " + String.format("%.2f", montant) + " TND");
                        refreshTable();
                    } else {
                        showAlert("Code PIN incorrect !");
                    }
                });
            } catch (NumberFormatException ex) {
                showAlert("Veuillez entrer un montant valide !");
            }
        });
    }

    // ──────────────────────────────────────────────────────────────────────────
    // OPEN ADD CARD DIALOG
    // ──────────────────────────────────────────────────────────────────────────
    @FXML
    public void openAddForm() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/client/add_carte.fxml"));
            Scene scene = new Scene(loader.load());
            AddCarteController ctrl = loader.getController();
            ctrl.setUser(currentUser);
            Stage stage = new Stage();
            stage.setTitle("UniBank+ | Nouvelle Carte");
            stage.setScene(scene);
            stage.showAndWait();
            refreshTable();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // OPEN EDIT CARD DIALOG
    // ──────────────────────────────────────────────────────────────────────────
    private void openEditForm(Carte carte) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/client/edit_carte.fxml"));
            Scene scene = new Scene(loader.load());
            EditCarteController ctrl = loader.getController();
            ctrl.setCarte(carte);
            Stage stage = new Stage();
            stage.setTitle("Modifier Carte");
            stage.setScene(scene);
            stage.showAndWait();
            refreshTable();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // NAVIGATE to Forex panel (dialog)
    // ──────────────────────────────────────────────────────────────────────────
    @FXML
    private void openForex() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/client/forex.fxml"));
            Parent forexView = loader.load();
            Stage stage = new Stage();
            stage.initModality(javafx.stage.Modality.APPLICATION_MODAL);
            stage.setTitle("Forex — Convertissement de devises");
            stage.setScene(new javafx.scene.Scene(forexView, 600, 500));
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // OPEN Face ID Registration dialog
    // ──────────────────────────────────────────────────────────────────────────
    @FXML
    private void openFaceRegistration() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/client/face_registration.fxml"));
            Parent view = loader.load();
            Stage stage = new Stage();
            stage.initModality(javafx.stage.Modality.APPLICATION_MODAL);
            stage.setTitle("🔐 Enregistrer Face ID");
            stage.setScene(new javafx.scene.Scene(view, 580, 520));
            stage.setResizable(false);
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // NAVIGATE to Transactions panel (dialog)
    // ──────────────────────────────────────────────────────────────────────────
    @FXML
    private void openTransactions() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/client/transaction_carte.fxml"));
            Parent view = loader.load();
            TransactionCarteController ctrl = loader.getController();
            if (ctrl != null && currentUser != null) { ctrl.initData(currentUser); }
            Stage stage = new Stage();
            stage.initModality(javafx.stage.Modality.APPLICATION_MODAL);
            stage.setTitle("Transactions Carte");
            stage.setScene(new javafx.scene.Scene(view, 950, 650));
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // EXPORT TRANSACTIONS as PDF (iText 5)
    // ──────────────────────────────────────────────────────────────────────────
    @FXML
    private void exportTransactionsPDF() {
        try {
            FileChooser fc = new FileChooser();
            fc.setTitle("Enregistrer le PDF");
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF Files", "*.pdf"));
            fc.setInitialFileName("UniBank_Transactions.pdf");
            File file = fc.showSaveDialog(cardsContainer.getScene().getWindow());
            if (file == null) return;

            Document document = new Document(PageSize.A4, 40, 40, 50, 50);
            PdfWriter.getInstance(document, new FileOutputStream(file));
            document.open();

            // Title
            Font titleFont = new Font(Font.FontFamily.HELVETICA, 20, Font.BOLD);
            Paragraph title = new Paragraph("UniBank+ — Relevé des Transactions Carte", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(20);
            document.add(title);

            // Date
            Font small = new Font(Font.FontFamily.HELVETICA, 10);
            Paragraph date = new Paragraph("Généré le : " + java.time.LocalDate.now(), small);
            date.setAlignment(Element.ALIGN_RIGHT);
            date.setSpacingAfter(20);
            document.add(date);

            // Table
            PdfPTable table = new PdfPTable(4);
            table.setWidthPercentage(100);
            table.setWidths(new float[]{2, 3, 2, 2});

            Font hFont = new Font(Font.FontFamily.HELVETICA, 12, Font.BOLD, BaseColor.WHITE);
            addHeaderCell(table, "Type",        hFont);
            addHeaderCell(table, "Description", hFont);
            addHeaderCell(table, "Montant",     hFont);
            addHeaderCell(table, "Statut",      hFont);

            Connection cnx = MyDatabase.getInstance().getConnection();
            Statement st   = cnx.createStatement();
            ResultSet rs   = st.executeQuery("SELECT * FROM transaction_carte ORDER BY date_transaction DESC");
            Font body = new Font(Font.FontFamily.HELVETICA, 11);
            while (rs.next()) {
                table.addCell(new PdfPCell(new Phrase(rs.getString("type"),        body)));
                table.addCell(new PdfPCell(new Phrase(rs.getString("description"), body)));
                table.addCell(new PdfPCell(new Phrase(String.valueOf(rs.getDouble("montant")), body)));
                table.addCell(new PdfPCell(new Phrase(rs.getString("statut"),      body)));
            }
            document.add(table);

            // Footer
            Paragraph footer = new Paragraph("Merci de votre confiance — UniBank+", small);
            footer.setAlignment(Element.ALIGN_CENTER);
            footer.setSpacingBefore(30);
            document.add(footer);

            document.close();
            showAlert("PDF généré avec succès !");

        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Erreur lors de la génération du PDF.");
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // PRIVATE HELPERS
    // ──────────────────────────────────────────────────────────────────────────
    private static String cardStyle(boolean hover) {
        double shadow = hover ? 0.18 : 0.08;
        int    blur   = hover ? 25   : 15;
        int    offset = hover ? 8    : 5;
        return "-fx-background-color:white; -fx-background-radius:20; " +
               "-fx-effect: dropshadow(gaussian, rgba(0,0,0," + shadow + "), " + blur + ", 0, 0, " + offset + ");";
    }

    private Label styledLabel(String text, String style) {
        Label l = new Label(text);
        l.setStyle(style);
        return l;
    }

    private Label statusLabel(String status) {
        Label l = new Label("Statut: " + status);
        l.setStyle(switch (status) {
            case "APPROUVEE" -> "-fx-text-fill:#16a34a; -fx-font-weight:bold;";
            case "REFUSEE"   -> "-fx-text-fill:#dc2626; -fx-font-weight:bold;";
            case "BLOQUEE"   -> "-fx-text-fill:#f59e0b; -fx-font-weight:bold;";
            default          -> "-fx-text-fill:#64748b;";
        });
        return l;
    }

    private Button btn(String text, String color) {
        Button b = new Button(text);
        b.setStyle("-fx-background-color:" + color + "; -fx-text-fill:white; -fx-background-radius:6;");
        return b;
    }

    private Alert confirm(String header, String content) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION);
        a.setHeaderText(header);
        a.setContentText(content);
        return a;
    }

    private void showAlert(String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setHeaderText(null);
        a.setContentText(msg);
        a.showAndWait();
    }

    private void addHeaderCell(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(new BaseColor(34, 89, 214));
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setPadding(8);
        table.addCell(cell);
    }
}
