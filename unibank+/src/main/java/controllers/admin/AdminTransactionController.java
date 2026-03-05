package controllers.admin;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import models.TransactionBancaire;
import models.TransactionType;
import services.compte.TransactionService;
import utils.TransactionPDFExporter;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

public class AdminTransactionController {

    @FXML private Label transactionsCountLabel;
    @FXML private Label totalTransLabel;
    @FXML private Label virementsLabel;
    @FXML private Label retraitsLabel;
    @FXML private ComboBox<String> transTypeFilter;
    @FXML private TextField searchField;
    @FXML private TextField userFilterField;
    @FXML private TextField accountFilterField;
    @FXML private VBox transactionsCardsContainer;
    @FXML private Label pageInfoLabel;
    @FXML private Button prevPageBtn;
    @FXML private Button nextPageBtn;

    private TransactionService transactionService;
    private List<TransactionBancaire> allTransactions;
    private List<TransactionBancaire> filteredTransactions;
    private int currentPage = 1;
    private static final int PAGE_SIZE = 10;

    public void initData(TransactionService transactionService) {
        this.transactionService = transactionService;
        transTypeFilter.setItems(FXCollections.observableArrayList("Tous", "Virements", "Retraits", "Depots"));
        transTypeFilter.getSelectionModel().select("Tous");
        transTypeFilter.getSelectionModel().selectedItemProperty().addListener((obs, old, val) -> {
            currentPage = 1;
            applyFilterAndSearch();
        });

        if (searchField != null) {
            searchField.textProperty().addListener((obs, old, val) -> {
                currentPage = 1;
                applyFilterAndSearch();
            });
        }

        if (userFilterField != null) {
            userFilterField.textProperty().addListener((obs, old, val) -> {
                currentPage = 1;
                applyFilterAndSearch();
            });
        }

        if (accountFilterField != null) {
            accountFilterField.textProperty().addListener((obs, old, val) -> {
                currentPage = 1;
                applyFilterAndSearch();
            });
        }
    }

    @FXML
    public void refreshTransactionsData(ActionEvent event) {
        loadTransactionsData();
    }

    public void loadTransactionsData() {
        new Thread(() -> {
            try {
                allTransactions = transactionService.getAllTransactions();
                int total = transactionService.getTotalTransactions();
                int virements = transactionService.getTransactionCountByType(TransactionType.VIREMENT);
                int retraits = transactionService.getTransactionCountByType(TransactionType.RETRAIT);

                Platform.runLater(() -> {
                    transactionsCountLabel.setText(allTransactions.size() + " transaction(s)");
                    totalTransLabel.setText(String.valueOf(total));
                    virementsLabel.setText(String.valueOf(virements));
                    retraitsLabel.setText(String.valueOf(retraits));
                    applyFilterAndSearch();
                });
            } catch (Exception e) {
                Platform.runLater(() -> transactionsCountLabel.setText("Erreur de chargement"));
            }
        }).start();
    }

    private void applyFilterAndSearch() {
        if (allTransactions == null) return;
        String filter = transTypeFilter.getSelectionModel().getSelectedItem();
        filteredTransactions = allTransactions;

        if ("Virements".equals(filter)) {
            filteredTransactions = allTransactions.stream().filter(t -> t.getType() == TransactionType.VIREMENT).collect(Collectors.toList());
        } else if ("Retraits".equals(filter)) {
            filteredTransactions = allTransactions.stream().filter(t -> t.getType() == TransactionType.RETRAIT).collect(Collectors.toList());
        } else if ("Depots".equals(filter)) {
            filteredTransactions = allTransactions.stream().filter(t -> t.getType() == TransactionType.DEPOT).collect(Collectors.toList());
        }

        if (searchField != null && searchField.getText() != null && !searchField.getText().trim().isEmpty()) {
            String query = searchField.getText().trim().toLowerCase();
            filteredTransactions = filteredTransactions.stream().filter(t -> {
                if (t.getDescription() != null && t.getDescription().toLowerCase().contains(query)) return true;
                if (t.getSourceNomClient() != null && t.getSourceNomClient().toLowerCase().contains(query)) return true;
                if (t.getDestinationNomClient() != null && t.getDestinationNomClient().toLowerCase().contains(query)) return true;
                if (String.valueOf(t.getMontant()).contains(query)) return true;
                if (t.getType().name().toLowerCase().contains(query)) return true;
                return false;
            }).collect(Collectors.toList());
        }

        if (userFilterField != null && userFilterField.getText() != null && !userFilterField.getText().trim().isEmpty()) {
            String uq = userFilterField.getText().trim().toLowerCase();
            filteredTransactions = filteredTransactions.stream().filter(t -> {
                if (t.getSourceNomClient() != null && t.getSourceNomClient().toLowerCase().contains(uq)) return true;
                if (t.getDestinationNomClient() != null && t.getDestinationNomClient().toLowerCase().contains(uq)) return true;
                return false;
            }).collect(Collectors.toList());
        }

        if (accountFilterField != null && accountFilterField.getText() != null && !accountFilterField.getText().trim().isEmpty()) {
            String aq = accountFilterField.getText().trim().toLowerCase();
            filteredTransactions = filteredTransactions.stream().filter(t -> {
                if (t.getSourceNumeroCompte() != null && t.getSourceNumeroCompte().toLowerCase().contains(aq)) return true;
                if (t.getDestinationNumeroCompte() != null && t.getDestinationNumeroCompte().toLowerCase().contains(aq)) return true;
                return false;
            }).collect(Collectors.toList());
        }

        displayPage();
    }

    @FXML
    public void handleExportPDF(ActionEvent event) {
        if (filteredTransactions == null || filteredTransactions.isEmpty()) {
            utils.AlertUtils.showWarning("Export PDF", "Aucune transaction \u00e0 exporter.");
            return;
        }
        TransactionPDFExporter.exportExtrait(
            transactionsCardsContainer.getScene().getWindow(),
            null, null, filteredTransactions, null, null
        );
    }

    private void displayPage() {
        int totalItems = filteredTransactions.size();
        int totalPages = Math.max(1, (int) Math.ceil((double) totalItems / PAGE_SIZE));
        if (currentPage > totalPages) currentPage = totalPages;

        int fromIndex = (currentPage - 1) * PAGE_SIZE;
        int toIndex = Math.min(fromIndex + PAGE_SIZE, totalItems);

        transactionsCardsContainer.getChildren().clear();
        if (totalItems == 0) {
            Label empty = new Label("Aucune transaction trouvee");
            empty.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 14px; -fx-padding: 30;");
            transactionsCardsContainer.getChildren().add(empty);
        } else {
            List<TransactionBancaire> pageItems = filteredTransactions.subList(fromIndex, toIndex);
            for (TransactionBancaire t : pageItems) {
                transactionsCardsContainer.getChildren().add(createTransactionCard(t));
            }
        }

        if (pageInfoLabel != null) {
            pageInfoLabel.setText("Page " + currentPage + " / " + totalPages + "  (" + totalItems + " transactions)");
        }
        if (prevPageBtn != null) prevPageBtn.setDisable(currentPage <= 1);
        if (nextPageBtn != null) nextPageBtn.setDisable(currentPage >= totalPages);
    }

    @FXML
    public void handlePrevPage(ActionEvent event) {
        if (currentPage > 1) {
            currentPage--;
            displayPage();
        }
    }

    @FXML
    public void handleNextPage(ActionEvent event) {
        int totalPages = Math.max(1, (int) Math.ceil((double) filteredTransactions.size() / PAGE_SIZE));
        if (currentPage < totalPages) {
            currentPage++;
            displayPage();
        }
    }

    private HBox createTransactionCard(TransactionBancaire t) {
        HBox card = new HBox(15);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setStyle("-fx-background-color: white; -fx-padding: 15; -fx-background-radius: 10; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.04), 8, 0, 0, 2);");

        String icon;
        String bgColor;
        switch (t.getType()) {
            case VIREMENT: icon = "\u2194"; bgColor = "#2259d6"; break;
            case RETRAIT: icon = "\u2191"; bgColor = "#dc2626"; break;
            case DEPOT: icon = "\u2193"; bgColor = "#16a34a"; break;
            default: icon = "?"; bgColor = "#64748b";
        }

        Label iconLabel = new Label(icon);
        iconLabel.setMinSize(36, 36);
        iconLabel.setMaxSize(36, 36);
        iconLabel.setAlignment(Pos.CENTER);
        iconLabel.setStyle("-fx-font-size: 16px; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-color: " + bgColor + "; -fx-background-radius: 8;");

        VBox info = new VBox(3);
        Label typeLabel = new Label(t.getType().name());
        typeLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: #1e293b;");

        String details = t.getSourceNomClient() != null ? t.getSourceNomClient() : "";
        if (t.getType() == TransactionType.VIREMENT && t.getDestinationNomClient() != null) {
            details += " \u2192 " + t.getDestinationNomClient();
        }
        Label detailsLabel = new Label(details);
        detailsLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");

        String desc = t.getDescription() != null ? t.getDescription() : "";
        Label descLabel = new Label(desc);
        descLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #94a3b8;");

        info.getChildren().addAll(typeLabel, detailsLabel, descLabel);

        VBox dateBox = new VBox(2);
        dateBox.setAlignment(Pos.CENTER_RIGHT);
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("HH:mm");
        Label dateLabel = new Label(t.getDateCreation().format(fmt));
        dateLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
        Label timeLabel = new Label(t.getDateCreation().format(timeFmt));
        timeLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #94a3b8;");
        dateBox.getChildren().addAll(dateLabel, timeLabel);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label montantLabel = new Label(String.format("%.2f DT", t.getMontant()));
        montantLabel.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: " + bgColor + ";");

        Button pdfBtn = new Button("📄");
        pdfBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: #94a3b8; -fx-font-size: 14px; -fx-cursor: hand; -fx-padding: 4 6;");
        pdfBtn.setTooltip(new javafx.scene.control.Tooltip("Exporter cette transaction en PDF"));
        pdfBtn.setOnAction(e -> TransactionPDFExporter.exportSingleTransaction(
            card.getScene().getWindow(), t, null, null
        ));

        Button qrBtn = new Button("📲");
        qrBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: #2259d6; -fx-font-size: 14px; -fx-cursor: hand; -fx-padding: 4 6;");
        qrBtn.setTooltip(new javafx.scene.control.Tooltip("QR Code - Télécharger le PDF via QR"));
        qrBtn.setOnAction(e -> utils.TransactionQRServer.showQRDialog(
            card.getScene().getWindow(), t, null, null
        ));

        card.getChildren().addAll(iconLabel, info, spacer, dateBox, montantLabel, pdfBtn, qrBtn);
        return card;
    }
}
