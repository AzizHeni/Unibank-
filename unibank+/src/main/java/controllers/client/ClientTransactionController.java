package controllers.client;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import models.Compte;
import models.TransactionBancaire;
import models.TransactionType;
import models.Utilisateur;
import services.compte.CompteService;
import services.compte.TransactionService;
import utils.FormValidationUtils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

public class ClientTransactionController {

    @FXML private Label transactionStatusLabel;
    @FXML private Label virementsCountLabel;
    @FXML private Label retraitsCountLabel;
    @FXML private Label depotsCountLabel;
    @FXML private ComboBox<String> typeCombo;
    @FXML private TextField montantField;
    @FXML private VBox destinationBox;
    @FXML private TextField destinationField;
    @FXML private TextField descriptionField;
    @FXML private Button submitBtn;
    @FXML private ComboBox<String> filterCombo;
    @FXML private VBox transactionsListContainer;
    @FXML private VBox transactionFormContainer;
    @FXML private TextField searchField;
    @FXML private Label pageInfoLabel;
    @FXML private Button prevPageBtn;
    @FXML private Button nextPageBtn;
    @FXML private DatePicker dateDebutFilter;
    @FXML private DatePicker dateFinFilter;

    private Utilisateur currentUser;
    private CompteService compteService;
    private TransactionService transactionService;
    private Compte compte;
    private Runnable onTransactionDone;
    private List<TransactionBancaire> allTransactions;
    private List<TransactionBancaire> filteredTransactions;
    private int currentPage = 1;
    private static final int PAGE_SIZE = 8;

    public void initData(Utilisateur user, CompteService compteService, TransactionService transactionService, Runnable onTransactionDone) {
        this.currentUser = user;
        this.compteService = compteService;
        this.transactionService = transactionService;
        this.onTransactionDone = onTransactionDone;

        typeCombo.setItems(FXCollections.observableArrayList("Virement", "Retrait"));
        typeCombo.getSelectionModel().selectedItemProperty().addListener((obs, old, val) -> {
            boolean isVirement = "Virement".equals(val);
            destinationBox.setVisible(isVirement);
            destinationBox.setManaged(isVirement);
            FormValidationUtils.clearComboError(typeCombo);
        });

        filterCombo.setItems(FXCollections.observableArrayList("Tous", "Virements", "Retraits", "Depots"));
        filterCombo.getSelectionModel().select("Tous");
        filterCombo.getSelectionModel().selectedItemProperty().addListener((obs, old, val) -> {
            currentPage = 1;
            applyFilterAndSearch();
        });

        FormValidationUtils.addMontantLiveValidation(montantField);
        FormValidationUtils.addLiveValidation(destinationField, "Destination");

        if (searchField != null) {
            searchField.textProperty().addListener((obs, old, val) -> {
                currentPage = 1;
                applyFilterAndSearch();
            });
        }

        if (dateDebutFilter != null) {
            dateDebutFilter.valueProperty().addListener((obs, old, val) -> { currentPage = 1; applyFilterAndSearch(); });
        }
        if (dateFinFilter != null) {
            dateFinFilter.valueProperty().addListener((obs, old, val) -> { currentPage = 1; applyFilterAndSearch(); });
        }
    }

    public void loadTransactions() {
        new Thread(() -> {
            try {
                compte = compteService.getCompteByUserId(currentUser.getIdUtilisateur());
                if (compte == null) {
                    Platform.runLater(() -> {
                        transactionStatusLabel.setText("Aucun compte bancaire");
                        transactionsListContainer.getChildren().clear();
                        Label msg = new Label("Vous devez avoir un compte pour effectuer des transactions");
                        msg.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 13px;");
                        transactionsListContainer.getChildren().add(msg);
                        submitBtn.setDisable(true);
                    });
                    return;
                }

                allTransactions = transactionService.getTransactionsByCompteId(compte.getIdCompte());
                int virements = (int) allTransactions.stream().filter(t -> t.getType() == TransactionType.VIREMENT).count();
                int retraits = (int) allTransactions.stream().filter(t -> t.getType() == TransactionType.RETRAIT).count();
                int depots = (int) allTransactions.stream().filter(t -> t.getType() == TransactionType.DEPOT).count();

                Platform.runLater(() -> {
                    submitBtn.setDisable(false);
                    virementsCountLabel.setText(String.valueOf(virements));
                    retraitsCountLabel.setText(String.valueOf(retraits));
                    depotsCountLabel.setText(String.valueOf(depots));
                    transactionStatusLabel.setText("Solde: " + String.format("%.2f DT", compte.getSolde()));
                    applyFilterAndSearch();
                });
            } catch (Exception e) {
                Platform.runLater(() -> transactionStatusLabel.setText("Erreur de chargement"));
            }
        }).start();
    }

    private void applyFilterAndSearch() {
        if (allTransactions == null) return;

        String filter = filterCombo.getSelectionModel().getSelectedItem();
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
                return false;
            }).collect(Collectors.toList());
        }

        if (dateDebutFilter != null && dateDebutFilter.getValue() != null) {
            LocalDate debut = dateDebutFilter.getValue();
            filteredTransactions = filteredTransactions.stream()
                    .filter(t -> !t.getDateCreation().toLocalDate().isBefore(debut))
                    .collect(Collectors.toList());
        }

        if (dateFinFilter != null && dateFinFilter.getValue() != null) {
            LocalDate fin = dateFinFilter.getValue();
            filteredTransactions = filteredTransactions.stream()
                    .filter(t -> !t.getDateCreation().toLocalDate().isAfter(fin))
                    .collect(Collectors.toList());
        }

        displayPage();
    }

    private void displayPage() {
        int totalItems = filteredTransactions.size();
        int totalPages = Math.max(1, (int) Math.ceil((double) totalItems / PAGE_SIZE));
        if (currentPage > totalPages) currentPage = totalPages;

        int fromIndex = (currentPage - 1) * PAGE_SIZE;
        int toIndex = Math.min(fromIndex + PAGE_SIZE, totalItems);

        transactionsListContainer.getChildren().clear();
        if (totalItems == 0) {
            Label empty = new Label("Aucune transaction trouvee");
            empty.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 13px;");
            transactionsListContainer.getChildren().add(empty);
        } else {
            List<TransactionBancaire> pageItems = filteredTransactions.subList(fromIndex, toIndex);
            for (TransactionBancaire t : pageItems) {
                transactionsListContainer.getChildren().add(createTransactionCard(t));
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

    @FXML
    public void handleSubmitTransaction(ActionEvent event) {
        FormValidationUtils.clearAllErrors(typeCombo, montantField, destinationField);

        boolean valid = true;

        if (!FormValidationUtils.validateComboRequired(typeCombo, "Type de transaction")) {
            valid = false;
        }

        if (!FormValidationUtils.validateMontant(montantField, montantField.getText())) {
            valid = false;
        }

        String type = typeCombo.getSelectionModel().getSelectedItem();
        if ("Virement".equals(type) && !FormValidationUtils.validateRequired(destinationField, "Compte destinataire")) {
            valid = false;
        }

        if (!valid) return;

        double montant = Double.parseDouble(montantField.getText().trim());
        String description = descriptionField.getText().trim();
        if (description.isEmpty()) description = type;

        submitBtn.setDisable(true);
        String desc = description;

        new Thread(() -> {
            try {
                if ("Virement".equals(type)) {
                    String destNumero = destinationField.getText().trim();
                    Compte destCompte = compteService.getCompteByNumero(destNumero);
                    if (destCompte == null) {
                        Platform.runLater(() -> {
                            FormValidationUtils.setFieldError(destinationField, "Compte destinataire introuvable");
                            submitBtn.setDisable(false);
                        });
                        return;
                    }
                    if (destCompte.getIdCompte() == compte.getIdCompte()) {
                        Platform.runLater(() -> {
                            FormValidationUtils.setFieldError(destinationField, "Impossible de virer vers votre propre compte");
                            submitBtn.setDisable(false);
                        });
                        return;
                    }
                    transactionService.effectuerVirement(compte.getIdCompte(), destCompte.getIdCompte(), montant, desc);
                } else {
                    transactionService.effectuerRetrait(compte.getIdCompte(), montant, desc);
                }

                Platform.runLater(() -> {
                    if (transactionFormContainer != null) {
                        FormValidationUtils.showInlineSuccess(transactionFormContainer, "Transaction effectuee avec succes!");
                    }
                    montantField.clear();
                    destinationField.clear();
                    descriptionField.clear();
                    typeCombo.getSelectionModel().clearSelection();
                    submitBtn.setDisable(false);
                    loadTransactions();
                    if (onTransactionDone != null) onTransactionDone.run();
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    if (transactionFormContainer != null) {
                        FormValidationUtils.showInlineError(transactionFormContainer, e.getMessage());
                    }
                    submitBtn.setDisable(false);
                });
            }
        }).start();
    }

    @FXML
    public void refreshTransactions(ActionEvent event) {
        loadTransactions();
    }

    @FXML
    public void handleExportExtrait(ActionEvent event) {
        if (compte == null || allTransactions == null) {
            utils.AlertUtils.showWarning("Export PDF", "Aucune donnée à exporter.");
            return;
        }
        LocalDate debut = dateDebutFilter != null ? dateDebutFilter.getValue() : null;
        LocalDate fin = dateFinFilter != null ? dateFinFilter.getValue() : null;
        utils.TransactionPDFExporter.exportExtrait(
            transactionsListContainer.getScene().getWindow(),
            currentUser, compte, allTransactions, debut, fin
        );
    }

    private HBox createTransactionCard(TransactionBancaire t) {
        HBox card = new HBox(15);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setStyle("-fx-background-color: white; -fx-padding: 15; -fx-background-radius: 10; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.04), 8, 0, 0, 2);");

        String icon;
        String color;
        String sign;
        boolean isIncoming = t.getType() == TransactionType.VIREMENT
                && t.getIdCompteDestination() != null
                && compte != null
                && t.getIdCompteDestination() == compte.getIdCompte();

        if (t.getType() == TransactionType.DEPOT || isIncoming) {
            icon = "\u2193";
            color = "#16a34a";
            sign = "+";
        } else {
            icon = "\u2191";
            color = "#dc2626";
            sign = "-";
        }

        Label iconLabel = new Label(icon);
        iconLabel.setMinWidth(30);
        iconLabel.setAlignment(Pos.CENTER);
        iconLabel.setStyle("-fx-font-size: 18px; -fx-text-fill: " + color + "; -fx-font-weight: bold; -fx-background-color: " + color + "15; -fx-background-radius: 8; -fx-padding: 8;");

        VBox info = new VBox(3);
        Label labelType = new Label(getTransactionLabel(t, isIncoming));
        labelType.setStyle("-fx-font-size: 14px; -fx-font-weight: 600; -fx-text-fill: #1e293b;");
        Label labelDesc = new Label(t.getDescription() != null ? t.getDescription() : "");
        labelDesc.setStyle("-fx-font-size: 12px; -fx-text-fill: #94a3b8;");
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        Label labelDate = new Label(t.getDateCreation().format(fmt));
        labelDate.setStyle("-fx-font-size: 11px; -fx-text-fill: #94a3b8;");
        info.getChildren().addAll(labelType, labelDesc, labelDate);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label montantLabel = new Label(sign + String.format("%.2f DT", t.getMontant()));
        montantLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: " + color + ";");

        card.getChildren().addAll(iconLabel, info, spacer, montantLabel);

        Button pdfBtn = new Button("📄");
        pdfBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: #94a3b8; -fx-font-size: 14px; -fx-cursor: hand; -fx-padding: 4 6;");
        pdfBtn.setTooltip(new Tooltip("Exporter cette transaction en PDF"));
        pdfBtn.setOnAction(e -> utils.TransactionPDFExporter.exportSingleTransaction(
            card.getScene().getWindow(), t, compte, currentUser
        ));

        Button qrBtn = new Button("📲");
        qrBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: #2259d6; -fx-font-size: 14px; -fx-cursor: hand; -fx-padding: 4 6;");
        qrBtn.setTooltip(new Tooltip("QR Code - Télécharger le PDF via QR"));
        qrBtn.setOnAction(e -> utils.TransactionQRServer.showQRDialog(
            card.getScene().getWindow(), t, compte, currentUser
        ));
        card.getChildren().addAll(pdfBtn, qrBtn);

        return card;
    }

    private String getTransactionLabel(TransactionBancaire t, boolean isIncoming) {
        switch (t.getType()) {
            case VIREMENT:
                if (isIncoming) {
                    return "Virement recu de " + (t.getSourceNomClient() != null ? t.getSourceNomClient() : "");
                }
                return "Virement vers " + (t.getDestinationNomClient() != null ? t.getDestinationNomClient() : "");
            case RETRAIT:
                return "Retrait";
            case DEPOT:
                return "Depot";
            default:
                return t.getType().name();
        }
    }
}
