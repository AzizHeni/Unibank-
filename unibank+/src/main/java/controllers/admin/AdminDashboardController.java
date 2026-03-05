package controllers.admin;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.shape.Circle;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.scene.paint.Color;
import models.ClientStatus;
import models.HistoriqueConnexion;
import controllers.admin.AdminCarteController;
import models.Utilisateur;
import services.Reclamtion.ReclamationService;
import services.auth.EmailService;
import services.auth.HistoriqueConnexionService;
import services.compte.CompteService;
import services.compte.TransactionService;
import services.credit.ContratService;
import services.credit.CreditService;
import services.user.UtilisateurService;
import utils.SessionManager;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

import controllers.admin.AfficherReclamationController;


public class AdminDashboardController {

    private final EmailService emailService = new EmailService();

    @FXML
    private Label pageTitle;
    @FXML
    private Label dateLabel;
    @FXML
    private Label adminNameLabel;
    @FXML
    private Label avatarLabel;
    @FXML
    private StackPane contentStack;
    @FXML
    private VBox dashboardView;
    @FXML
    private Label totalClientsLabel;
    @FXML
    private Label pendingClientsLabel;
    @FXML
    private Label approvedClientsLabel;
    @FXML
    private Label rejectedClientsLabel;
    @FXML
    private LineChart<String, Number> inscriptionsChart;
    @FXML
    private CategoryAxis xAxis;
    @FXML
    private NumberAxis yAxis;
    @FXML
    private VBox recentPendingList;
    @FXML
    private Button btnWeek;
    @FXML
    private Button btnMonth;
    @FXML
    private Button btnYear;
    @FXML
    private VBox pendingView;
    @FXML
    private Label pendingCountLabel;
    @FXML
    private VBox pendingCardsContainer;
    @FXML
    private VBox clientsView;
    @FXML
    private Label clientsCountLabel;
    @FXML
    private VBox clientsCardsContainer;
    @FXML
    private TextField searchField;
    @FXML
    private VBox profileView;
    @FXML
    private Label profileAvatarLabel;
    @FXML
    private Label profileNameLabel;
    @FXML
    private Label profileEmailLabel;
    @FXML
    private Label profilePhoneLabel;
    @FXML
    private Label profileDateLabel;
    @FXML
    private Button btnDashboard;
    @FXML
    private Button btnPending;
    @FXML
    private Button btnClients;
    @FXML
    private Button btnProfile;
    @FXML
    private ComboBox<String> statusFilter;
    @FXML
    private ComboBox<String> sortFilter;
    @FXML
    private ComboBox<Integer> itemsPerPageCombo;
    @FXML
    private Button prevPageBtn;
    @FXML
    private Button nextPageBtn;
    @FXML
    private HBox pageButtonsContainer;
    @FXML
    private Label pageInfoLabel;
    @FXML
    private HBox paginationContainer;
    @FXML
    private Button resetFiltersBtn;

    @FXML
    private Button btnCredits;
    @FXML
    private VBox creditsView;
    @FXML
    private CreditAdminController creditsViewController;

    @FXML
    private Button btnContrats;
    @FXML
    private VBox contratsView;
    @FXML
    private ContratAdminController contratsViewController;

    @FXML
    private Button btnComptes;
    @FXML
    private VBox comptesView;
    @FXML
    private AdminCompteController comptesViewController;
    @FXML
    private Button btnTransactions;
    @FXML
    private VBox transactionsAdminView;
    @FXML
    private AdminTransactionController transactionsAdminViewController;

    private final UtilisateurService utilisateurService = new UtilisateurService();
    private final HistoriqueConnexionService historiqueService = new HistoriqueConnexionService();
    private final CreditService creditService = new CreditService();
    private final ContratService contratService = new ContratService();
    private final CompteService compteService = new CompteService();
    private final TransactionService transactionService = new TransactionService();
    private final ReclamationService reclamationService = new ReclamationService();
    private Utilisateur currentUser;
    private List<Utilisateur> allClients;
    private List<Utilisateur> pendingClients;
    private List<Utilisateur> filteredClients;
    private int currentPage = 1;
    private int itemsPerPage = 10;
    private int totalPages = 1;

    private final String activeButtonStyle = "-fx-background-color: linear-gradient(to right, #2259d6, #2c83fe); -fx-text-fill: white; -fx-font-size: 13px; -fx-padding: 14 18; -fx-background-radius: 10; -fx-cursor: hand;";
    private final String inactiveButtonStyle = "-fx-background-color: transparent; -fx-text-fill: rgba(255,255,255,0.7); -fx-font-size: 13px; -fx-padding: 14 18; -fx-background-radius: 10; -fx-cursor: hand;";
    private final String activeChartBtnStyle = "-fx-background-color: #2259d6; -fx-text-fill: white; -fx-font-size: 11px; -fx-padding: 8 14; -fx-background-radius: 6; -fx-cursor: hand;";
    private final String inactiveChartBtnStyle = "-fx-background-color: #f1f5f9; -fx-text-fill: #64748b; -fx-font-size: 11px; -fx-padding: 8 14; -fx-background-radius: 6; -fx-cursor: hand;";

    @FXML
    public void initialize() {
        currentUser = SessionManager.getInstance().getCurrentUser();
        if (currentUser == null || !currentUser.isAgent()) {
            navigateToLogin(null);
            return;
        }
        setupUI();
        setupSearch();
        setupFilters();
        setupPagination();

        contratsViewController.initData(contratService);

        comptesViewController.initData(compteService, transactionService);
        transactionsAdminViewController.initData(transactionService);

        creditsViewController.initData(currentUser, creditService, contratService, emailService,
                this::showStyledAlert, this::loadData, contratsViewController::loadContratsData);

        btnReclamation.setStyle(inactiveButtonStyle);
        loadData();
        showMonthlyChart(null);
    }

    private void setupUI() {
        LocalDate today = LocalDate.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.FRENCH);
        String formattedDate = today.format(formatter);
        dateLabel.setText(formattedDate.substring(0, 1).toUpperCase() + formattedDate.substring(1));
        adminNameLabel.setText(currentUser.getFullName());
        String initials = getInitials(currentUser);
        avatarLabel.setText(initials);
    }

    private String getInitials(Utilisateur user) {
        String initials = "";
        if (user.getPrenom() != null && !user.getPrenom().isEmpty()) {
            initials += user.getPrenom().charAt(0);
        }
        if (user.getNom() != null && !user.getNom().isEmpty()) {
            initials += user.getNom().charAt(0);
        }
        return initials.toUpperCase();
    }

    private void setupSearch() {
        if (searchField != null) {
            searchField.textProperty().addListener((obs, old, newVal) -> {
                currentPage = 1;
                applyFiltersAndSort();
            });
        }
    }

    private void setupFilters() {
        if (statusFilter != null) {
            statusFilter.getItems().addAll("Tous", "En attente", "Approuvé", "Rejeté");
            statusFilter.setValue("Tous");
            statusFilter.setOnAction(e -> {
                currentPage = 1;
                applyFiltersAndSort();
            });
        }
        if (sortFilter != null) {
            sortFilter.getItems().addAll(
                    "Nom (A-Z)",
                    "Nom (Z-A)",
                    "Date (récent)",
                    "Date (ancien)",
                    "Email (A-Z)"
            );
            sortFilter.setValue("Nom (A-Z)");
            sortFilter.setOnAction(e -> {
                currentPage = 1;
                applyFiltersAndSort();
            });
        }
    }

    private void setupPagination() {
        if (itemsPerPageCombo != null) {
            itemsPerPageCombo.getItems().addAll(5, 10, 20, 50);
            itemsPerPageCombo.setValue(10);
            itemsPerPageCombo.setOnAction(e -> {
                itemsPerPage = itemsPerPageCombo.getValue();
                currentPage = 1;
                applyFiltersAndSort();
            });
        }
    }

    private void applyFiltersAndSort() {
        if (allClients == null) return;
        filteredClients = allClients.stream()
                .filter(c -> matchesSearch(c))
                .filter(c -> matchesStatusFilter(c))
                .collect(Collectors.toList());
        sortClients(filteredClients);
        totalPages = (int) Math.ceil((double) filteredClients.size() / itemsPerPage);
        if (totalPages == 0) totalPages = 1;
        if (currentPage > totalPages) currentPage = totalPages;
        updatePagination();
        displayCurrentPage();
    }

    private boolean matchesSearch(Utilisateur c) {
        if (searchField == null) return true;
        String query = searchField.getText();
        if (query == null || query.isEmpty()) return true;
        String q = query.toLowerCase();
        return (c.getFullName() != null && c.getFullName().toLowerCase().contains(q)) ||
                (c.getEmail() != null && c.getEmail().toLowerCase().contains(q)) ||
                (c.getCin() != null && c.getCin().toLowerCase().contains(q));
    }

    private boolean matchesStatusFilter(Utilisateur c) {
        if (statusFilter == null || statusFilter.getValue() == null) return true;
        String status = statusFilter.getValue();
        if ("Tous".equals(status)) return true;
        ClientStatus clientStatus = c.getClientStatus();
        return switch (status) {
            case "En attente" -> clientStatus == ClientStatus.PENDING;
            case "Approuvé" -> clientStatus == ClientStatus.APPROVED;
            case "Rejeté" -> clientStatus == ClientStatus.REJECTED;
            default -> true;
        };
    }

    private void sortClients(List<Utilisateur> clients) {
        if (sortFilter == null || sortFilter.getValue() == null) return;
        String sort = sortFilter.getValue();
        switch (sort) {
            case "Nom (A-Z)" -> clients.sort((a, b) -> {
                String nameA = a.getFullName() != null ? a.getFullName() : "";
                String nameB = b.getFullName() != null ? b.getFullName() : "";
                return nameA.compareToIgnoreCase(nameB);
            });
            case "Nom (Z-A)" -> clients.sort((a, b) -> {
                String nameA = a.getFullName() != null ? a.getFullName() : "";
                String nameB = b.getFullName() != null ? b.getFullName() : "";
                return nameB.compareToIgnoreCase(nameA);
            });
            case "Date (récent)" -> clients.sort((a, b) -> {
                if (a.getDateCreation() == null && b.getDateCreation() == null) return 0;
                if (a.getDateCreation() == null) return 1;
                if (b.getDateCreation() == null) return -1;
                return b.getDateCreation().compareTo(a.getDateCreation());
            });
            case "Date (ancien)" -> clients.sort((a, b) -> {
                if (a.getDateCreation() == null && b.getDateCreation() == null) return 0;
                if (a.getDateCreation() == null) return 1;
                if (b.getDateCreation() == null) return -1;
                return a.getDateCreation().compareTo(b.getDateCreation());
            });
            case "Email (A-Z)" -> clients.sort((a, b) -> {
                String emailA = a.getEmail() != null ? a.getEmail() : "";
                String emailB = b.getEmail() != null ? b.getEmail() : "";
                return emailA.compareToIgnoreCase(emailB);
            });
        }
    }

    private void updatePagination() {
        if (pageInfoLabel != null) {
            int start = filteredClients.isEmpty() ? 0 : (currentPage - 1) * itemsPerPage + 1;
            int end = Math.min(currentPage * itemsPerPage, filteredClients.size());
            pageInfoLabel.setText(String.format("%d-%d sur %d", start, end, filteredClients.size()));
        }
        if (prevPageBtn != null) {
            prevPageBtn.setDisable(currentPage <= 1);
            prevPageBtn.setStyle(currentPage <= 1 ?
                    "-fx-background-color: #e2e8f0; -fx-padding: 10 14; -fx-background-radius: 8; -fx-cursor: default;" :
                    "-fx-background-color: #f1f5f9; -fx-padding: 10 14; -fx-background-radius: 8; -fx-cursor: hand;");
        }
        if (nextPageBtn != null) {
            nextPageBtn.setDisable(currentPage >= totalPages);
            nextPageBtn.setStyle(currentPage >= totalPages ?
                    "-fx-background-color: #e2e8f0; -fx-padding: 10 14; -fx-background-radius: 8; -fx-cursor: default;" :
                    "-fx-background-color: #f1f5f9; -fx-padding: 10 14; -fx-background-radius: 8; -fx-cursor: hand;");
        }
        if (pageButtonsContainer != null) {
            pageButtonsContainer.getChildren().clear();
            int startPage = Math.max(1, currentPage - 2);
            int endPage = Math.min(totalPages, currentPage + 2);
            if (startPage > 1) {
                pageButtonsContainer.getChildren().add(createPageButton(1));
                if (startPage > 2) {
                    Label ellipsis = new Label("...");
                    ellipsis.setStyle("-fx-text-fill: #94a3b8; -fx-padding: 0 4;");
                    pageButtonsContainer.getChildren().add(ellipsis);
                }
            }
            for (int i = startPage; i <= endPage; i++) {
                pageButtonsContainer.getChildren().add(createPageButton(i));
            }
            if (endPage < totalPages) {
                if (endPage < totalPages - 1) {
                    Label ellipsis = new Label("...");
                    ellipsis.setStyle("-fx-text-fill: #94a3b8; -fx-padding: 0 4;");
                    pageButtonsContainer.getChildren().add(ellipsis);
                }
                pageButtonsContainer.getChildren().add(createPageButton(totalPages));
            }
        }
    }

    private Button createPageButton(int page) {
        Button btn = new Button(String.valueOf(page));
        boolean isActive = page == currentPage;
        btn.setStyle(isActive ?
                "-fx-background-color: #2259d6; -fx-text-fill: white; -fx-font-size: 12px; -fx-padding: 8 12; -fx-background-radius: 6; -fx-cursor: hand; -fx-font-weight: 600;" :
                "-fx-background-color: #f1f5f9; -fx-text-fill: #64748b; -fx-font-size: 12px; -fx-padding: 8 12; -fx-background-radius: 6; -fx-cursor: hand;");
        btn.setOnAction(e -> goToPage(page));
        return btn;
    }

    private void displayCurrentPage() {
        if (filteredClients == null || clientsCardsContainer == null) return;
        int start = (currentPage - 1) * itemsPerPage;
        int end = Math.min(start + itemsPerPage, filteredClients.size());
        List<Utilisateur> pageClients = filteredClients.subList(start, end);
        populateClientsCards(pageClients);
        clientsCountLabel.setText(filteredClients.size() + " client" + (filteredClients.size() != 1 ? "s" : "") + " trouvé" + (filteredClients.size() != 1 ? "s" : ""));
    }

    @FXML
    public void previousPage(ActionEvent event) {
        if (currentPage > 1) {
            currentPage--;
            updatePagination();
            displayCurrentPage();
        }
    }

    @FXML
    public void nextPage(ActionEvent event) {
        if (currentPage < totalPages) {
            currentPage++;
            updatePagination();
            displayCurrentPage();
        }
    }

    private void goToPage(int page) {
        if (page >= 1 && page <= totalPages) {
            currentPage = page;
            updatePagination();
            displayCurrentPage();
        }
    }

    @FXML
    public void resetFilters(ActionEvent event) {
        if (searchField != null) searchField.clear();
        if (statusFilter != null) statusFilter.setValue("Tous");
        if (sortFilter != null) sortFilter.setValue("Nom (A-Z)");
        if (itemsPerPageCombo != null) {
            itemsPerPage = 10;
            itemsPerPageCombo.setValue(10);
        }
        currentPage = 1;
        applyFiltersAndSort();
    }

    private void filterClients(String query) {
        applyFiltersAndSort();
    }

    private void loadData() {
        new Thread(() -> {
            try {
                allClients = utilisateurService.getAllClients();
                pendingClients = utilisateurService.getPendingClients();
                long approved = allClients.stream()
                        .filter(c -> c.getClientStatus() == ClientStatus.APPROVED)
                        .count();
                long rejected = allClients.stream()
                        .filter(c -> c.getClientStatus() == ClientStatus.REJECTED)
                        .count();
                Platform.runLater(() -> {
                    totalClientsLabel.setText(String.valueOf(allClients.size()));
                    pendingClientsLabel.setText(String.valueOf(pendingClients.size()));
                    approvedClientsLabel.setText(String.valueOf(approved));
                    rejectedClientsLabel.setText(String.valueOf(rejected));
                    pendingCountLabel.setText(pendingClients.size() + " demandes à traiter");
                    populateRecentPending();
                    populatePendingCards();
                    applyFiltersAndSort();
                    setupProfileView();
                });
            } catch (Exception e) {
                e.printStackTrace();
                Platform.runLater(() -> {
                    showAlert(Alert.AlertType.ERROR, "Erreur", "Impossible de charger les données.");
                });
            }
        }).start();
    }

    private void populateRecentPending() {
        recentPendingList.getChildren().clear();
        if (pendingClients.isEmpty()) {
            Label empty = new Label("Aucune demande en attente");
            empty.setStyle("-fx-text-fill: #94a3b8; -fx-padding: 20;");
            recentPendingList.getChildren().add(empty);
            return;
        }
        int count = Math.min(pendingClients.size(), 3);
        for (int i = 0; i < count; i++) {
            Utilisateur user = pendingClients.get(i);
            recentPendingList.getChildren().add(createMiniPendingCard(user));
        }
    }

    private Node createMiniPendingCard(Utilisateur user) {
        HBox card = new HBox(15);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setStyle("-fx-background-color: #f8fafc; -fx-padding: 15; -fx-background-radius: 10;");
        StackPane avatar = new StackPane();
        avatar.setPrefSize(40, 40);
        Circle circle = new Circle(20);
        circle.setStyle("-fx-fill: linear-gradient(to bottom right, #2259d6, #2c83fe);");
        Label initLabel = new Label(getInitials(user));
        initLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: white;");
        avatar.getChildren().addAll(circle, initLabel);
        VBox info = new VBox(2);
        HBox.setHgrow(info, Priority.ALWAYS);
        Label name = new Label(user.getFullName());
        name.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: #1e293b;");
        Label email = new Label(user.getEmail());
        email.setStyle("-fx-font-size: 11px; -fx-text-fill: #94a3b8;");
        info.getChildren().addAll(name, email);
        Label badge = new Label("En attente");
        badge.setStyle("-fx-background-color: #fef3c7; -fx-text-fill: #d97706; -fx-font-size: 10px; -fx-padding: 4 8; -fx-background-radius: 4; -fx-font-weight: 600;");
        card.getChildren().addAll(avatar, info, badge);
        return card;
    }

    private void populatePendingCards() {
        pendingCardsContainer.getChildren().clear();
        if (pendingClients.isEmpty()) {
            Label empty = new Label("Aucune demande en attente");
            empty.setStyle("-fx-text-fill: #94a3b8; -fx-padding: 40;");
            pendingCardsContainer.getChildren().add(empty);
            return;
        }
        for (Utilisateur user : pendingClients) {
            pendingCardsContainer.getChildren().add(createPendingCard(user));
        }
    }

    private Node createPendingCard(Utilisateur user) {
        HBox card = new HBox(20);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setStyle("-fx-background-color: white; -fx-padding: 20; -fx-background-radius: 12; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.04), 8, 0, 0, 2);");
        StackPane avatar = new StackPane();
        avatar.setPrefSize(50, 50);
        Circle circle = new Circle(25);
        circle.setStyle("-fx-fill: linear-gradient(to bottom right, #2259d6, #2c83fe);");
        Label initLabel = new Label(getInitials(user));
        initLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: white;");
        avatar.getChildren().addAll(circle, initLabel);
        VBox info = new VBox(4);
        HBox.setHgrow(info, Priority.ALWAYS);
        Label name = new Label(user.getFullName());
        name.setStyle("-fx-font-size: 15px; -fx-font-weight: 600; -fx-text-fill: #1e293b;");
        HBox emailBox = new HBox(6);
        emailBox.setAlignment(Pos.CENTER_LEFT);
        Label emailIcon = new Label("✉️");
        emailIcon.setStyle("-fx-font-size: 12px;");
        Label emailLabel = new Label(user.getEmail());
        emailLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");
        emailBox.getChildren().addAll(emailIcon, emailLabel);
        HBox cinBox = new HBox(6);
        cinBox.setAlignment(Pos.CENTER_LEFT);
        Label cinIcon = new Label("🆔");
        cinIcon.setStyle("-fx-font-size: 12px;");
        String cinText = user.getCin() != null ? user.getCin() : "-";
        Label cinLabel = new Label("CIN: " + cinText);
        cinLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");
        cinBox.getChildren().addAll(cinIcon, cinLabel);
        HBox offerBox = new HBox(6);
        offerBox.setAlignment(Pos.CENTER_LEFT);
        Label offerIcon = new Label("💳");
        offerIcon.setStyle("-fx-font-size: 12px;");
        String offerText = user.getSelectedOffer() != null ?
                (user.getSelectedOffer().equals("COURANT") ? "Compte Courant" : "Compte Épargne") : "-";
        Label offerLabel = new Label(offerText);
        offerLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");
        offerBox.getChildren().addAll(offerIcon, offerLabel);
        info.getChildren().addAll(name, emailBox, cinBox, offerBox);
        VBox actions = new VBox(8);
        actions.setAlignment(Pos.CENTER);
        Button approveBtn = new Button("✓ Approuver");
        approveBtn.setStyle("-fx-background-color: #16a34a; -fx-text-fill: white; -fx-font-size: 11px; -fx-padding: 8 16; -fx-background-radius: 6; -fx-cursor: hand;");
        approveBtn.setOnAction(e -> handleApprove(user));
        Button rejectBtn = new Button("✗ Refuser");
        rejectBtn.setStyle("-fx-background-color: #dc2626; -fx-text-fill: white; -fx-font-size: 11px; -fx-padding: 8 16; -fx-background-radius: 6; -fx-cursor: hand;");
        rejectBtn.setOnAction(e -> handleReject(user));
        actions.getChildren().addAll(approveBtn, rejectBtn);
        card.getChildren().addAll(avatar, info, actions);
        return card;
    }

    private void populateClientsCards(List<Utilisateur> clients) {
        clientsCardsContainer.getChildren().clear();
        if (clients.isEmpty()) {
            Label empty = new Label("Aucun client trouvé");
            empty.setStyle("-fx-text-fill: #94a3b8; -fx-padding: 40;");
            clientsCardsContainer.getChildren().add(empty);
            return;
        }
        for (Utilisateur user : clients) {
            clientsCardsContainer.getChildren().add(createClientCard(user));
        }
    }

    private Node createClientCard(Utilisateur user) {
        HBox card = new HBox(20);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setStyle("-fx-background-color: white; -fx-padding: 18; -fx-background-radius: 12; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.04), 8, 0, 0, 2);");
        StackPane avatar = new StackPane();
        avatar.setPrefSize(45, 45);
        Circle circle = new Circle(22);
        if (!user.isEstActif()) {
            circle.setStyle("-fx-fill: linear-gradient(to bottom right, #dc2626, #ef4444);");
        } else {
            circle.setStyle("-fx-fill: linear-gradient(to bottom right, #64748b, #94a3b8);");
        }
        Label initLabel = new Label(getInitials(user));
        initLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: white;");
        avatar.getChildren().addAll(circle, initLabel);
        VBox info = new VBox(3);
        HBox.setHgrow(info, Priority.ALWAYS);
        HBox nameRow = new HBox(8);
        nameRow.setAlignment(Pos.CENTER_LEFT);
        Label name = new Label(user.getFullName());
        name.setStyle("-fx-font-size: 14px; -fx-font-weight: 600; -fx-text-fill: #1e293b;");
        if (!user.isEstActif()) {
            Label bannedBadge = new Label("BANNI");
            bannedBadge.setStyle("-fx-background-color: #fee2e2; -fx-text-fill: #dc2626; -fx-font-size: 9px; -fx-padding: 2 6; -fx-background-radius: 3; -fx-font-weight: bold;");
            nameRow.getChildren().addAll(name, bannedBadge);
        } else {
            nameRow.getChildren().add(name);
        }
        HBox emailRow = new HBox(5);
        emailRow.setAlignment(Pos.CENTER_LEFT);
        Label emailIcon = new Label("✉️");
        emailIcon.setStyle("-fx-font-size: 10px;");
        Label email = new Label(user.getEmail());
        email.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
        emailRow.getChildren().addAll(emailIcon, email);
        info.getChildren().addAll(nameRow, emailRow);

        if (user.getClientStatus() == ClientStatus.APPROVED) {
            try {
                models.Compte userCompte = compteService.getCompteByUserId(user.getId());
                if (userCompte != null) {
                    HBox compteRow = new HBox(5);
                    compteRow.setAlignment(Pos.CENTER_LEFT);
                    Label compteIcon = new Label("🏦");
                    compteIcon.setStyle("-fx-font-size: 10px;");
                    Label compteLabel = new Label(userCompte.getNumeroCompte() + " | " + String.format("%.2f DT", userCompte.getSolde()));
                    compteLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #2259d6; -fx-font-weight: 500;");
                    compteRow.getChildren().addAll(compteIcon, compteLabel);
                    info.getChildren().add(compteRow);
                }
            } catch (Exception ignored) {
            }
        }

        Label badge = new Label(getStatusText(user.getClientStatus()));
        badge.setStyle(getStatusBadgeStyle(user.getClientStatus()));
        badge.setMinWidth(70);
        badge.setAlignment(Pos.CENTER);
        HBox actions = new HBox(6);
        actions.setAlignment(Pos.CENTER_RIGHT);
        Button editBtn = new Button("✏️");
        editBtn.setStyle("-fx-background-color: #2259d6; -fx-padding: 8; -fx-background-radius: 6; -fx-cursor: hand; -fx-font-size: 12px;");
        editBtn.setTooltip(new Tooltip("Modifier"));
        editBtn.setOnAction(e -> handleEditClient(user));
        Button banBtn = new Button(user.isEstActif() ? "🚫" : "🔓");
        banBtn.setStyle(user.isEstActif() ?
                "-fx-background-color: #f59e0b; -fx-padding: 8; -fx-background-radius: 6; -fx-cursor: hand; -fx-font-size: 12px;" :
                "-fx-background-color: #16a34a; -fx-padding: 8; -fx-background-radius: 6; -fx-cursor: hand; -fx-font-size: 12px;");
        banBtn.setTooltip(new Tooltip(user.isEstActif() ? "Bannir" : "Débannir"));
        banBtn.setOnAction(e -> handleToggleBan(user));
        Button deleteBtn = new Button("🗑️");
        deleteBtn.setStyle("-fx-background-color: #dc2626; -fx-padding: 8; -fx-background-radius: 6; -fx-cursor: hand;");
        deleteBtn.setTooltip(new Tooltip("Supprimer définitivement"));
        deleteBtn.setOnAction(e -> handleDeleteClient(user));
        Button historyBtn = new Button("📋");
        historyBtn.setStyle("-fx-background-color: #8b5cf6; -fx-padding: 8; -fx-background-radius: 6; -fx-cursor: hand; -fx-font-size: 12px;");
        historyBtn.setTooltip(new Tooltip("Historique de connexion"));
        historyBtn.setOnAction(e -> showLoginHistory(user));
        actions.getChildren().addAll(historyBtn, editBtn, banBtn, deleteBtn);
        card.getChildren().addAll(avatar, info, badge, actions);
        return card;
    }

    private String getStatusText(ClientStatus status) {
        if (status == null) return "Inconnu";
        return switch (status) {
            case PENDING -> "En attente";
            case APPROVED -> "Approuvé";
            case REJECTED -> "Rejeté";
            default -> "Inconnu";
        };
    }

    private String getStatusBadgeStyle(ClientStatus status) {
        if (status == null)
            return "-fx-background-color: #f1f5f9; -fx-text-fill: #64748b; -fx-font-size: 10px; -fx-padding: 4 10; -fx-background-radius: 4; -fx-font-weight: 600;";
        return switch (status) {
            case PENDING ->
                    "-fx-background-color: #fef3c7; -fx-text-fill: #d97706; -fx-font-size: 10px; -fx-padding: 4 10; -fx-background-radius: 4; -fx-font-weight: 600;";
            case APPROVED ->
                    "-fx-background-color: #dcfce7; -fx-text-fill: #16a34a; -fx-font-size: 10px; -fx-padding: 4 10; -fx-background-radius: 4; -fx-font-weight: 600;";
            case REJECTED ->
                    "-fx-background-color: #fee2e2; -fx-text-fill: #dc2626; -fx-font-size: 10px; -fx-padding: 4 10; -fx-background-radius: 4; -fx-font-weight: 600;";
            default ->
                    "-fx-background-color: #f1f5f9; -fx-text-fill: #64748b; -fx-font-size: 10px; -fx-padding: 4 10; -fx-background-radius: 4; -fx-font-weight: 600;";
        };
    }

    private void setupProfileView() {
        profileAvatarLabel.setText(getInitials(currentUser));
        profileNameLabel.setText(currentUser.getFullName());
        profileEmailLabel.setText(currentUser.getEmail());
        profilePhoneLabel.setText(currentUser.getTelephone() != null ? currentUser.getTelephone() : "-");
        if (currentUser.getDateCreation() != null) {
            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale.FRENCH);
            profileDateLabel.setText(currentUser.getDateCreation().toLocalDate().format(fmt));
        } else {
            profileDateLabel.setText("-");
        }
    }

    @FXML
    public void showWeeklyChart(ActionEvent event) {
        setActiveChartButton(btnWeek);
        inscriptionsChart.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Inscriptions");
        String[] days = {"Lun", "Mar", "Mer", "Jeu", "Ven", "Sam", "Dim"};
        int[] values;
        try {
            values = utilisateurService.getWeeklyInscriptions();
        } catch (Exception e) {
            values = new int[]{0, 0, 0, 0, 0, 0, 0};
        }
        for (int i = 0; i < days.length; i++) {
            series.getData().add(new XYChart.Data<>(days[i], values[i]));
        }
        inscriptionsChart.getData().add(series);
        styleChart();
    }

    @FXML
    public void showMonthlyChart(ActionEvent event) {
        setActiveChartButton(btnMonth);
        inscriptionsChart.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Inscriptions");
        String[] weeks = {"Sem 1", "Sem 2", "Sem 3", "Sem 4"};
        int[] values;
        try {
            values = utilisateurService.getMonthlyInscriptions();
        } catch (Exception e) {
            values = new int[]{0, 0, 0, 0};
        }
        for (int i = 0; i < weeks.length; i++) {
            series.getData().add(new XYChart.Data<>(weeks[i], values[i]));
        }
        inscriptionsChart.getData().add(series);
        styleChart();
    }

    @FXML
    public void showYearlyChart(ActionEvent event) {
        setActiveChartButton(btnYear);
        inscriptionsChart.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Inscriptions");
        String[] months = {"Jan", "Fév", "Mar", "Avr", "Mai", "Jun", "Jul", "Aoû", "Sep", "Oct", "Nov", "Déc"};
        int[] values;
        try {
            values = utilisateurService.getYearlyInscriptions();
        } catch (Exception e) {
            values = new int[]{0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0};
        }
        for (int i = 0; i < months.length; i++) {
            series.getData().add(new XYChart.Data<>(months[i], values[i]));
        }
        inscriptionsChart.getData().add(series);
        styleChart();
    }

    private void setActiveChartButton(Button active) {
        btnWeek.setStyle(inactiveChartBtnStyle);
        btnMonth.setStyle(inactiveChartBtnStyle);
        btnYear.setStyle(inactiveChartBtnStyle);
        if (active != null) {
            active.setStyle(activeChartBtnStyle);
        }
    }

    private void styleChart() {
        inscriptionsChart.setStyle("-fx-background-color: transparent;");
        inscriptionsChart.lookup(".chart-plot-background").setStyle("-fx-background-color: transparent;");
    }

    private void handleApprove(Utilisateur user) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirmation");
        confirm.setHeaderText("Approuver la demande");
        confirm.setContentText("Êtes-vous sûr de vouloir approuver la demande de " + user.getFullName() + " ?");
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            new Thread(() -> {
                try {
                    boolean success = utilisateurService.updateClientStatus(user.getId(), ClientStatus.APPROVED);
                    if (success && !compteService.hasCompte(user.getId())) {
                        String offer = user.getSelectedOffer();
                        models.TypeCompte type = (offer != null && offer.equals("EPARGNE"))
                                ? models.TypeCompte.EPARGNE : models.TypeCompte.COURANT;
                        compteService.createCompte(user.getId(), type);
                    }
                    Platform.runLater(() -> {
                        if (success) {
                            showAlert(Alert.AlertType.INFORMATION, "Succès", "Le compte a été approuvé avec succès.");
                            loadData();
                        } else {
                            showAlert(Alert.AlertType.ERROR, "Erreur", "Impossible d'approuver le compte.");
                        }
                    });
                } catch (Exception e) {
                    Platform.runLater(() -> {
                        showAlert(Alert.AlertType.ERROR, "Erreur", "Erreur lors de l'approbation: " + e.getMessage());
                    });
                }
            }).start();
        }
    }

    private void handleReject(Utilisateur user) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirmation");
        confirm.setHeaderText("Refuser la demande");
        confirm.setContentText("Êtes-vous sûr de vouloir refuser la demande de " + user.getFullName() + " ?");
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            new Thread(() -> {
                try {
                    boolean success = utilisateurService.updateClientStatus(user.getId(), ClientStatus.REJECTED);
                    Platform.runLater(() -> {
                        if (success) {
                            showAlert(Alert.AlertType.INFORMATION, "Succès", "La demande a été refusée.");
                            loadData();
                        } else {
                            showAlert(Alert.AlertType.ERROR, "Erreur", "Impossible de refuser la demande.");
                        }
                    });
                } catch (Exception e) {
                    Platform.runLater(() -> {
                        showAlert(Alert.AlertType.ERROR, "Erreur", "Erreur lors du refus: " + e.getMessage());
                    });
                }
            }).start();
        }
    }

    @FXML
    public void refreshData(ActionEvent event) {
        loadData();
    }

    @FXML
    public void showDashboard(ActionEvent event) {
        setActiveButton(btnDashboard);
        pageTitle.setText("Tableau de bord");
        showView(dashboardView);
    }

    @FXML
    public void showPendingRequests(ActionEvent event) {
        setActiveButton(btnPending);
        pageTitle.setText("Demandes en attente");
        showView(pendingView);
    }

    @FXML
    public void showClients(ActionEvent event) {
        setActiveButton(btnClients);
        pageTitle.setText("Gestion des Clients");
        showView(clientsView);
    }

    @FXML
    public void showProfile(ActionEvent event) {
        setActiveButton(btnProfile);
        pageTitle.setText("Mon Profil");
        showView(profileView);
    }

    @FXML
    public void showCredits(ActionEvent event) {
        setActiveButton(btnCredits);
        pageTitle.setText("Gestion des Credits");
        showView(creditsView);
        creditsViewController.loadCreditsData();
    }

    @FXML
    public void showContrats(ActionEvent event) {
        setActiveButton(btnContrats);
        pageTitle.setText("Gestion des Contrats");
        showView(contratsView);
        contratsViewController.loadContratsData();
    }

    @FXML
    public void showComptes(ActionEvent event) {
        setActiveButton(btnComptes);
        pageTitle.setText("Gestion des Comptes");
        showView(comptesView);
        comptesViewController.loadComptesData();
    }

    @FXML
    public void showTransactions(ActionEvent event) {
        setActiveButton(btnTransactions);
        pageTitle.setText("Gestion des Transactions");
        showView(transactionsAdminView);
        transactionsAdminViewController.loadTransactionsData();
    }


    private void showView(VBox view) {
        dashboardView.setVisible(false);
        dashboardView.setManaged(false);
        pendingView.setVisible(false);
        pendingView.setManaged(false);
        clientsView.setVisible(false);
        clientsView.setManaged(false);
        creditsView.setVisible(false);
        creditsView.setManaged(false);
        contratsView.setVisible(false);
        contratsView.setManaged(false);
        comptesView.setVisible(false);
        comptesView.setManaged(false);
        transactionsAdminView.setVisible(false);
        transactionsAdminView.setManaged(false);
        profileView.setVisible(false);
        profileView.setManaged(false);
        reclamationViewContainer.setVisible(false);
        reclamationViewContainer.setManaged(false);
        if (cartesView != null) { cartesView.setVisible(false); cartesView.setManaged(false); }
        view.setVisible(true);
        view.setManaged(true);
    }

    private void setActiveButton(Button activeBtn) {
        btnDashboard.setStyle(inactiveButtonStyle);
        btnPending.setStyle(inactiveButtonStyle);
        btnClients.setStyle(inactiveButtonStyle);
        btnCredits.setStyle(inactiveButtonStyle);
        btnContrats.setStyle(inactiveButtonStyle);
        btnComptes.setStyle(inactiveButtonStyle);
        btnTransactions.setStyle(inactiveButtonStyle);
        btnReclamation.setStyle(inactiveButtonStyle);
        btnProfile.setStyle(inactiveButtonStyle);
        if (btnCartes != null) { btnCartes.setStyle(inactiveButtonStyle); }
        activeBtn.setStyle(activeButtonStyle);
    }

    @FXML
    public void handleLogout(ActionEvent event) {
        SessionManager.getInstance().endSession();
        navigateToLogin(event);
    }

    private void navigateToLogin(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/auth/login.fxml"));
            Parent root = loader.load();
            Stage stage;
            if (event != null) {
                stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            } else if (contentStack != null && contentStack.getScene() != null) {
                stage = (Stage) contentStack.getScene().getWindow();
            } else {
                return;
            }
            Scene scene = new Scene(root);
            stage.setScene(scene);
            stage.setTitle("UniBank+ - Connexion");
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void handleEditClient(Utilisateur user) {
        Stage dialog = new Stage();
        dialog.initStyle(StageStyle.TRANSPARENT);
        dialog.initModality(Modality.APPLICATION_MODAL);
        VBox mainContainer = new VBox();
        mainContainer.setStyle("-fx-background-color: transparent; -fx-padding: 20;");
        VBox content = new VBox(0);
        content.setStyle("-fx-background-color: white; -fx-background-radius: 16; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.15), 20, 0, 0, 5);");
        content.setMaxWidth(450);
        VBox header = new VBox(8);
        header.setStyle("-fx-background-color: linear-gradient(to right, #2259d6, #2c83fe); -fx-padding: 25 30; -fx-background-radius: 16 16 0 0;");
        header.setAlignment(Pos.CENTER_LEFT);
        HBox headerRow = new HBox(12);
        headerRow.setAlignment(Pos.CENTER_LEFT);
        Label editIcon = new Label("👤✏️");
        editIcon.setStyle("-fx-font-size: 24px;");
        Label titleLabel = new Label("Modifier Client");
        titleLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: white;");
        headerRow.getChildren().addAll(editIcon, titleLabel);
        Label subtitleLabel = new Label(user.getFullName());
        subtitleLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: rgba(255,255,255,0.85);");
        header.getChildren().addAll(headerRow, subtitleLabel);
        VBox formContent = new VBox(16);
        formContent.setStyle("-fx-padding: 25 30;");
        TextField prenomField = createStyledTextField("Prénom", user.getPrenom());
        TextField nomField = createStyledTextField("Nom", user.getNom());
        TextField emailField = createStyledTextField("Email", user.getEmail());
        TextField telephoneField = createStyledTextField("Téléphone", user.getTelephone() != null ? user.getTelephone() : "");
        TextField cinField = createStyledTextField("CIN", user.getCin() != null ? user.getCin() : "");
        TextField adresseField = createStyledTextField("Adresse", user.getAdresse() != null ? user.getAdresse() : "");
        HBox row1 = new HBox(15);
        row1.getChildren().addAll(createFieldBox("Prénom", prenomField), createFieldBox("Nom", nomField));
        HBox row2 = new HBox(15);
        row2.getChildren().addAll(createFieldBox("Email", emailField), createFieldBox("Téléphone", telephoneField));
        HBox row3 = new HBox(15);
        row3.getChildren().addAll(createFieldBox("CIN", cinField), createFieldBox("Adresse", adresseField));
        formContent.getChildren().addAll(row1, row2, row3);
        if (user.getClientStatus() == ClientStatus.APPROVED) {
            try {
                models.Compte compteInfo = compteService.getCompteByUserId(user.getId());
                if (compteInfo != null) {
                    VBox accountSection = new VBox(8);
                    accountSection.setStyle("-fx-padding: 12; -fx-background-color: #f0f9ff; -fx-background-radius: 8; -fx-border-color: #bae6fd; -fx-border-radius: 8;");
                    Label accountTitle = new Label("🏦 Informations Compte");
                    accountTitle.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #0369a1;");
                    HBox accountRow = new HBox(20);
                    accountRow.setAlignment(Pos.CENTER_LEFT);
                    VBox numBox = new VBox(2);
                    Label numTitle = new Label("N° Compte");
                    numTitle.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
                    Label numValue = new Label(compteInfo.getNumeroCompte());
                    numValue.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: #1e293b;");
                    numBox.getChildren().addAll(numTitle, numValue);
                    VBox soldeBox = new VBox(2);
                    Label soldeTitle = new Label("Solde");
                    soldeTitle.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
                    Label soldeValue = new Label(String.format("%.2f DT", compteInfo.getSolde()));
                    soldeValue.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: #16a34a;");
                    soldeBox.getChildren().addAll(soldeTitle, soldeValue);
                    VBox typeBox = new VBox(2);
                    Label typeTitle = new Label("Type");
                    typeTitle.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
                    Label typeValue = new Label(compteInfo.getTypeCompte().name());
                    typeValue.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: #1e293b;");
                    typeBox.getChildren().addAll(typeTitle, typeValue);
                    accountRow.getChildren().addAll(numBox, soldeBox, typeBox);
                    accountSection.getChildren().addAll(accountTitle, accountRow);
                    formContent.getChildren().add(accountSection);
                }
            } catch (Exception ignored) {
            }
        }
        HBox buttons = new HBox(12);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        buttons.setStyle("-fx-padding: 0 30 25 30;");
        Button cancelBtn = new Button("Annuler");
        cancelBtn.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #64748b; -fx-font-size: 14px; -fx-font-weight: 600; -fx-padding: 12 24; -fx-background-radius: 8; -fx-cursor: hand;");
        cancelBtn.setOnAction(e -> dialog.close());
        Button saveBtn = new Button("✓ Enregistrer");
        saveBtn.setStyle("-fx-background-color: linear-gradient(to right, #2259d6, #2c83fe); -fx-text-fill: white; -fx-font-size: 14px; -fx-font-weight: 600; -fx-padding: 12 24; -fx-background-radius: 8; -fx-cursor: hand;");
        Label validationError = new Label();
        validationError.setStyle("-fx-text-fill: #ef4444; -fx-font-size: 12px; -fx-padding: 0 30;");
        validationError.setVisible(false);
        validationError.setManaged(false);
        saveBtn.setOnAction(e -> {
            String prenom = prenomField.getText().trim();
            String nom = nomField.getText().trim();
            String email = emailField.getText().trim();
            String telephone = telephoneField.getText().trim();
            String cin = cinField.getText().trim();
            String adresse = adresseField.getText().trim();
            // Validate required fields
            StringBuilder errors = new StringBuilder();
            if (prenom.isEmpty()) errors.append("Le prénom est obligatoire.\n");
            if (nom.isEmpty()) errors.append("Le nom est obligatoire.\n");
            if (email.isEmpty()) errors.append("L'email est obligatoire.\n");
            else if (!email.matches("^[\\w.-]+@[\\w.-]+\\.[a-zA-Z]{2,}$")) errors.append("Format d'email invalide.\n");
            if (telephone.isEmpty()) errors.append("Le téléphone est obligatoire.\n");
            if (cin.isEmpty()) errors.append("Le CIN est obligatoire.\n");
            if (adresse.isEmpty()) errors.append("L'adresse est obligatoire.\n");
            if (errors.length() > 0) {
                validationError.setText(errors.toString().trim());
                validationError.setVisible(true);
                validationError.setManaged(true);
                return;
            }
            validationError.setVisible(false);
            validationError.setManaged(false);
            user.setPrenom(prenom);
            user.setNom(nom);
            user.setEmail(email);
            user.setTelephone(telephone);
            user.setCin(cin);
            user.setAdresse(adresse);
            new Thread(() -> {
                try {
                    boolean success = utilisateurService.updateClientFull(user);
                    Platform.runLater(() -> {
                        dialog.close();
                        if (success) {
                            showStyledAlert("Succès", "Les informations ont été mises à jour avec succès.", "success");
                            loadData();
                        } else {
                            showStyledAlert("Erreur", "Impossible de mettre à jour les informations.", "error");
                        }
                    });
                } catch (Exception ex) {
                    Platform.runLater(() -> {
                        dialog.close();
                        showStyledAlert("Erreur", "Erreur: " + ex.getMessage(), "error");
                    });
                }
            }).start();
        });
        buttons.getChildren().addAll(cancelBtn, saveBtn);
        content.getChildren().addAll(header, formContent, validationError, buttons);
        mainContainer.getChildren().add(content);
        Scene scene = new Scene(mainContainer);
        scene.setFill(Color.TRANSPARENT);
        dialog.setScene(scene);
        dialog.showAndWait();
    }

    private TextField createStyledTextField(String placeholder, String value) {
        TextField field = new TextField(value);
        field.setPromptText(placeholder);
        field.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 12 14; -fx-font-size: 13px;");
        field.setPrefWidth(180);
        return field;
    }

    private VBox createFieldBox(String label, TextField field) {
        VBox box = new VBox(6);
        Label lbl = new Label(label);
        lbl.setStyle("-fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: #64748b;");
        HBox.setHgrow(box, Priority.ALWAYS);
        box.getChildren().addAll(lbl, field);
        return box;
    }

    private void handleToggleBan(Utilisateur user) {
        boolean isBanning = user.isEstActif();
        String action = isBanning ? "bannir" : "débannir";
        String actionPast = isBanning ? "banni" : "débanni";
        Stage dialog = new Stage();
        dialog.initStyle(StageStyle.TRANSPARENT);
        dialog.initModality(Modality.APPLICATION_MODAL);
        VBox mainContainer = new VBox();
        mainContainer.setStyle("-fx-background-color: transparent; -fx-padding: 20;");
        VBox content = new VBox(0);
        content.setStyle("-fx-background-color: white; -fx-background-radius: 16; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.15), 20, 0, 0, 5);");
        content.setMaxWidth(400);
        content.setAlignment(Pos.CENTER);
        VBox header = new VBox(15);
        header.setAlignment(Pos.CENTER);
        header.setStyle("-fx-padding: 30 30 20 30;");
        StackPane iconCircle = new StackPane();
        iconCircle.setPrefSize(70, 70);
        iconCircle.setStyle(isBanning ?
                "-fx-background-color: #fef3c7; -fx-background-radius: 50;" :
                "-fx-background-color: #dcfce7; -fx-background-radius: 50;");
        Label banIcon = new Label(isBanning ? "🚫" : "🔓");
        banIcon.setStyle("-fx-font-size: 32px;");
        iconCircle.getChildren().add(banIcon);
        Label titleLabel = new Label(isBanning ? "Bannir le client ?" : "Débannir le client ?");
        titleLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");
        header.getChildren().addAll(iconCircle, titleLabel);
        VBox messageBox = new VBox(10);
        messageBox.setAlignment(Pos.CENTER);
        messageBox.setStyle("-fx-padding: 0 30 25 30;");
        Label nameLabel = new Label(user.getFullName());
        nameLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: 600; -fx-text-fill: #2259d6;");
        Label descLabel = new Label(isBanning ?
                "Ce client ne pourra plus accéder à son compte." :
                "Ce client pourra à nouveau accéder à son compte.");
        descLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: #64748b; -fx-text-alignment: center;");
        descLabel.setWrapText(true);
        descLabel.setMaxWidth(300);
        messageBox.getChildren().addAll(nameLabel, descLabel);
        HBox buttons = new HBox(12);
        buttons.setAlignment(Pos.CENTER);
        buttons.setStyle("-fx-padding: 0 30 30 30;");
        Button cancelBtn = new Button("Annuler");
        cancelBtn.setPrefWidth(120);
        cancelBtn.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #64748b; -fx-font-size: 14px; -fx-font-weight: 600; -fx-padding: 12 20; -fx-background-radius: 8; -fx-cursor: hand;");
        cancelBtn.setOnAction(e -> dialog.close());
        Button confirmBtn = new Button(isBanning ? "🚫 Bannir" : "🔓 Débannir");
        confirmBtn.setPrefWidth(120);
        confirmBtn.setStyle(isBanning ?
                "-fx-background-color: #f59e0b; -fx-text-fill: white; -fx-font-size: 14px; -fx-font-weight: 600; -fx-padding: 12 20; -fx-background-radius: 8; -fx-cursor: hand;" :
                "-fx-background-color: #16a34a; -fx-text-fill: white; -fx-font-size: 14px; -fx-font-weight: 600; -fx-padding: 12 20; -fx-background-radius: 8; -fx-cursor: hand;");
        confirmBtn.setOnAction(e -> {
            new Thread(() -> {
                try {
                    boolean newStatus = !user.isEstActif();
                    boolean success = utilisateurService.updateActiveStatus(user.getId(), newStatus);
                    if (success) {
                        if (isBanning) {
                            emailService.sendBanEmail(user.getEmail(), user.getFullName());
                        } else {
                            emailService.sendUnbanEmail(user.getEmail(), user.getFullName());
                        }
                    }
                    Platform.runLater(() -> {
                        dialog.close();
                        if (success) {
                            showStyledAlert("Succès", "Le client a été " + actionPast + " avec succès.", "success");
                            loadData();
                        } else {
                            showStyledAlert("Erreur", "Impossible de " + action + " le client.", "error");
                        }
                    });
                } catch (Exception ex) {
                    Platform.runLater(() -> {
                        dialog.close();
                        showStyledAlert("Erreur", "Erreur: " + ex.getMessage(), "error");
                    });
                }
            }).start();
        });
        buttons.getChildren().addAll(cancelBtn, confirmBtn);
        content.getChildren().addAll(header, messageBox, buttons);
        mainContainer.getChildren().add(content);
        Scene scene = new Scene(mainContainer);
        scene.setFill(Color.TRANSPARENT);
        dialog.setScene(scene);
        dialog.showAndWait();
    }

    private void handleDeleteClient(Utilisateur user) {
        Stage dialog = new Stage();
        dialog.initStyle(StageStyle.TRANSPARENT);
        dialog.initModality(Modality.APPLICATION_MODAL);
        VBox mainContainer = new VBox();
        mainContainer.setStyle("-fx-background-color: transparent; -fx-padding: 20;");
        VBox content = new VBox(0);
        content.setStyle("-fx-background-color: white; -fx-background-radius: 16; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.15), 20, 0, 0, 5);");
        content.setMaxWidth(420);
        content.setAlignment(Pos.CENTER);
        VBox header = new VBox(15);
        header.setAlignment(Pos.CENTER);
        header.setStyle("-fx-padding: 30 30 15 30;");
        StackPane iconCircle = new StackPane();
        iconCircle.setPrefSize(70, 70);
        iconCircle.setStyle("-fx-background-color: #fee2e2; -fx-background-radius: 50;");
        Label deleteIcon = new Label("⚠️");
        deleteIcon.setStyle("-fx-font-size: 32px;");
        iconCircle.getChildren().add(deleteIcon);
        Label titleLabel = new Label("Supprimer définitivement ?");
        titleLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");
        header.getChildren().addAll(iconCircle, titleLabel);
        VBox messageBox = new VBox(12);
        messageBox.setAlignment(Pos.CENTER);
        messageBox.setStyle("-fx-padding: 5 30 20 30;");
        Label nameLabel = new Label(user.getFullName());
        nameLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: 600; -fx-text-fill: #dc2626;");
        VBox warningBox = new VBox(8);
        warningBox.setAlignment(Pos.CENTER);
        warningBox.setStyle("-fx-background-color: #fef2f2; -fx-padding: 15; -fx-background-radius: 10;");
        HBox warningRow = new HBox(8);
        warningRow.setAlignment(Pos.CENTER);
        Label warnIcon = new Label("⚠️");
        warnIcon.setStyle("-fx-font-size: 14px;");
        Label warnLabel = new Label("ATTENTION: Cette action est irréversible!");
        warnLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #dc2626;");
        warningRow.getChildren().addAll(warnIcon, warnLabel);
        Label warnDesc = new Label("Toutes les données de ce client seront supprimées définitivement.");
        warnDesc.setStyle("-fx-font-size: 12px; -fx-text-fill: #991b1b; -fx-text-alignment: center;");
        warnDesc.setWrapText(true);
        warnDesc.setMaxWidth(280);
        warningBox.getChildren().addAll(warningRow, warnDesc);
        VBox inputBox = new VBox(8);
        inputBox.setAlignment(Pos.CENTER);
        Label inputLabel = new Label("Tapez SUPPRIMER pour confirmer:");
        inputLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");
        TextField confirmField = new TextField();
        confirmField.setPromptText("SUPPRIMER");
        confirmField.setMaxWidth(200);
        confirmField.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 10 14; -fx-font-size: 13px; -fx-alignment: center;");
        inputBox.getChildren().addAll(inputLabel, confirmField);
        messageBox.getChildren().addAll(nameLabel, warningBox, inputBox);
        HBox buttons = new HBox(12);
        buttons.setAlignment(Pos.CENTER);
        buttons.setStyle("-fx-padding: 10 30 30 30;");
        Button cancelBtn = new Button("Annuler");
        cancelBtn.setPrefWidth(130);
        cancelBtn.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #64748b; -fx-font-size: 14px; -fx-font-weight: 600; -fx-padding: 12 20; -fx-background-radius: 8; -fx-cursor: hand;");
        cancelBtn.setOnAction(e -> dialog.close());
        Button deleteBtn = new Button("🗑️ Supprimer");
        deleteBtn.setPrefWidth(130);
        deleteBtn.setStyle("-fx-background-color: #dc2626; -fx-text-fill: white; -fx-font-size: 14px; -fx-font-weight: 600; -fx-padding: 12 20; -fx-background-radius: 8; -fx-cursor: hand;");
        deleteBtn.setDisable(true);
        confirmField.textProperty().addListener((obs, oldVal, newVal) -> {
            deleteBtn.setDisable(!newVal.equals("SUPPRIMER"));
        });
        deleteBtn.setOnAction(e -> {
            if (confirmField.getText().equals("SUPPRIMER")) {
                new Thread(() -> {
                    try {
                        boolean success = utilisateurService.deleteUser(user.getId());
                        Platform.runLater(() -> {
                            dialog.close();
                            if (success) {
                                showStyledAlert("Succès", "Le client a été supprimé définitivement.", "success");
                                loadData();
                            } else {
                                showStyledAlert("Erreur", "Impossible de supprimer le client.", "error");
                            }
                        });
                    } catch (Exception ex) {
                        Platform.runLater(() -> {
                            dialog.close();
                            showStyledAlert("Erreur", "Erreur: " + ex.getMessage(), "error");
                        });
                    }
                }).start();
            }
        });
        buttons.getChildren().addAll(cancelBtn, deleteBtn);
        content.getChildren().addAll(header, messageBox, buttons);
        mainContainer.getChildren().add(content);
        Scene scene = new Scene(mainContainer);
        scene.setFill(Color.TRANSPARENT);
        dialog.setScene(scene);
        dialog.showAndWait();
    }

    private void showStyledAlert(String title, String message, String type) {
        Stage alert = new Stage();
        alert.initStyle(StageStyle.TRANSPARENT);
        alert.initModality(Modality.APPLICATION_MODAL);
        VBox mainContainer = new VBox();
        mainContainer.setStyle("-fx-background-color: transparent; -fx-padding: 20;");
        HBox content = new HBox(15);
        content.setAlignment(Pos.CENTER_LEFT);
        content.setStyle("-fx-background-color: white; -fx-background-radius: 12; -fx-padding: 20 25; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.12), 15, 0, 0, 4);");
        content.setMaxWidth(380);
        StackPane iconCircle = new StackPane();
        iconCircle.setPrefSize(45, 45);
        iconCircle.setMinSize(45, 45);
        Label icon;
        String circleStyle;
        switch (type) {
            case "success":
                icon = new Label("✓");
                icon.setStyle("-fx-font-size: 20px; -fx-text-fill: #16a34a;");
                circleStyle = "-fx-background-color: #dcfce7; -fx-background-radius: 50;";
                break;
            case "error":
                icon = new Label("✗");
                icon.setStyle("-fx-font-size: 20px; -fx-text-fill: #dc2626;");
                circleStyle = "-fx-background-color: #fee2e2; -fx-background-radius: 50;";
                break;
            case "warning":
                icon = new Label("⚠️");
                icon.setStyle("-fx-font-size: 20px;");
                circleStyle = "-fx-background-color: #fef3c7; -fx-background-radius: 50;";
                break;
            default:
                icon = new Label("ℹ️");
                icon.setStyle("-fx-font-size: 20px;");
                circleStyle = "-fx-background-color: #dbeafe; -fx-background-radius: 50;";
        }
        iconCircle.setStyle(circleStyle);
        iconCircle.getChildren().add(icon);
        VBox textBox = new VBox(4);
        HBox.setHgrow(textBox, Priority.ALWAYS);
        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");
        Label messageLabel = new Label(message);
        messageLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: #64748b;");
        messageLabel.setWrapText(true);
        messageLabel.setMaxWidth(250);
        textBox.getChildren().addAll(titleLabel, messageLabel);
        Button closeBtn = new Button("✗");
        closeBtn.setStyle("-fx-background-color: transparent; -fx-padding: 5; -fx-cursor: hand; -fx-font-size: 12px; -fx-text-fill: #94a3b8;");
        closeBtn.setOnAction(e -> alert.close());
        content.getChildren().addAll(iconCircle, textBox, closeBtn);
        mainContainer.getChildren().add(content);
        Scene scene = new Scene(mainContainer);
        scene.setFill(Color.TRANSPARENT);
        alert.setScene(scene);
        new Thread(() -> {
            try {
                Thread.sleep(3000);
                Platform.runLater(() -> {
                    if (alert.isShowing()) alert.close();
                });
            } catch (InterruptedException ignored) {
            }
        }).start();
        alert.show();
    }

    private void showAlert(Alert.AlertType type, String title, String message) {
        String alertType = switch (type) {
            case INFORMATION -> "success";
            case ERROR -> "error";
            case WARNING -> "warning";
            default -> "info";
        };
        showStyledAlert(title, message, alertType);
    }

    // ==================== LOGIN HISTORY POPUP ====================
    private void showLoginHistory(Utilisateur user) {
        Stage dialog = new Stage();
        dialog.initStyle(StageStyle.TRANSPARENT);
        dialog.initModality(Modality.APPLICATION_MODAL);

        VBox overlay = new VBox();
        overlay.setAlignment(Pos.CENTER);
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.4);");

        VBox modal = new VBox(0);
        modal.setMaxWidth(700);
        modal.setMaxHeight(620);
        modal.setStyle("-fx-background-color: white; -fx-background-radius: 16; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.2), 25, 0, 0, 8);");

        VBox header = new VBox(6);
        header.setAlignment(Pos.CENTER);
        header.setStyle("-fx-background-color: linear-gradient(to bottom right, #8b5cf6, #a855f7); -fx-padding: 24 30; -fx-background-radius: 16 16 0 0;");
        Label icon = new Label("\uD83D\uDCCB");
        icon.setStyle("-fx-font-size: 32px;");
        Label title = new Label("Historique de Connexion");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: white;");
        Label subtitle = new Label(user.getFullName() + " — " + user.getEmail());
        subtitle.setStyle("-fx-font-size: 12px; -fx-text-fill: rgba(255,255,255,0.85);");
        header.getChildren().addAll(icon, title, subtitle);

        VBox contentBox = new VBox(16);
        contentBox.setAlignment(Pos.CENTER);
        contentBox.setStyle("-fx-padding: 24 30;");
        ProgressIndicator spinner = new ProgressIndicator();
        spinner.setPrefSize(40, 40);
        Label loadingLabel = new Label("Chargement de l'historique...");
        loadingLabel.setStyle("-fx-text-fill: #64748b; -fx-font-size: 13px;");
        contentBox.getChildren().addAll(spinner, loadingLabel);

        HBox btnBox = new HBox(12);
        btnBox.setAlignment(Pos.CENTER_RIGHT);
        btnBox.setStyle("-fx-padding: 0 30 24 30;");
        Button closeBtn = new Button("Fermer");
        closeBtn.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #64748b; -fx-font-size: 13px; -fx-font-weight: 600; -fx-padding: 10 24; -fx-background-radius: 8; -fx-cursor: hand;");
        closeBtn.setOnAction(e -> dialog.close());
        btnBox.getChildren().add(closeBtn);

        modal.getChildren().addAll(header, contentBox, btnBox);
        overlay.getChildren().add(modal);
        overlay.setOnMouseClicked(e -> {
            if (e.getTarget() == overlay) dialog.close();
        });

        Scene scene = new Scene(overlay, 760, 650);
        scene.setFill(Color.TRANSPARENT);
        dialog.setScene(scene);

        new Thread(() -> {
            try {
                List<HistoriqueConnexion> history = historiqueService.getHistoryByUser(user.getId());
                Platform.runLater(() -> {
                    contentBox.getChildren().clear();
                    contentBox.setAlignment(Pos.TOP_LEFT);

                    if (history.isEmpty()) {
                        contentBox.setAlignment(Pos.CENTER);
                        VBox emptyBox = new VBox(10);
                        emptyBox.setAlignment(Pos.CENTER);
                        Label emptyIcon = new Label("\uD83D\uDEAB");
                        emptyIcon.setStyle("-fx-font-size: 40px;");
                        Label emptyLabel = new Label("Aucun historique de connexion");
                        emptyLabel.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 14px;");
                        emptyBox.getChildren().addAll(emptyIcon, emptyLabel);
                        contentBox.getChildren().add(emptyBox);
                        return;
                    }

                    long successCount = history.stream().filter(HistoriqueConnexion::isSuccess).count();
                    long failCount = history.size() - successCount;

                    HBox statsRow = new HBox(12);
                    statsRow.setAlignment(Pos.CENTER);
                    statsRow.getChildren().addAll(
                            createHistoryStatCard("Total", String.valueOf(history.size()), "#2259d6", "\uD83D\uDD04"),
                            createHistoryStatCard("Réussies", String.valueOf(successCount), "#16a34a", "\u2705"),
                            createHistoryStatCard("Échouées", String.valueOf(failCount), "#dc2626", "\u274C"),
                            createHistoryStatCard("Dernière", history.get(0).getDateConnexion() != null
                                            ? history.get(0).getDateConnexion().format(DateTimeFormatter.ofPattern("dd/MM HH:mm")) : "-",
                                    "#7c3aed", "\uD83D\uDD51")
                    );

                    ScrollPane scrollPane = new ScrollPane();
                    scrollPane.setFitToWidth(true);
                    scrollPane.setStyle("-fx-background: transparent; -fx-background-color: transparent; -fx-border-color: transparent;");
                    scrollPane.setPrefHeight(340);
                    scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
                    scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

                    VBox historyList = new VBox(8);
                    historyList.setStyle("-fx-padding: 4 0;");

                    DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yyyy à HH:mm:ss", Locale.FRENCH);

                    for (HistoriqueConnexion h : history) {
                        HBox row = new HBox(14);
                        row.setAlignment(Pos.CENTER_LEFT);
                        boolean ok = h.isSuccess();
                        row.setStyle("-fx-background-color: " + (ok ? "#f0fdf4" : "#fef2f2") + "; -fx-padding: 12 16; -fx-background-radius: 10;");

                        Label statusIcon = new Label(ok ? "\u2705" : "\u274C");
                        statusIcon.setStyle("-fx-font-size: 16px;");
                        statusIcon.setMinWidth(24);

                        VBox details = new VBox(3);
                        HBox.setHgrow(details, Priority.ALWAYS);

                        HBox topRow = new HBox(8);
                        topRow.setAlignment(Pos.CENTER_LEFT);
                        Label statusLabel = new Label(ok ? "Connexion réussie" : "Connexion échouée");
                        statusLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: " + (ok ? "#16a34a" : "#dc2626") + ";");
                        Label dateLabel2 = new Label(h.getDateConnexion() != null ? h.getDateConnexion().format(dtf) : "-");
                        dateLabel2.setStyle("-fx-font-size: 11px; -fx-text-fill: #94a3b8;");
                        javafx.scene.layout.Region sp = new javafx.scene.layout.Region();
                        HBox.setHgrow(sp, Priority.ALWAYS);
                        topRow.getChildren().addAll(statusLabel, sp, dateLabel2);

                        HBox bottomRow = new HBox(16);
                        bottomRow.setAlignment(Pos.CENTER_LEFT);

                        if (h.getIpAddress() != null && !h.getIpAddress().isEmpty()) {
                            Label ipLabel = new Label("\uD83C\uDF10 " + h.getIpAddress());
                            ipLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
                            bottomRow.getChildren().add(ipLabel);
                        }
                        if (h.getDeviceInfo() != null && !h.getDeviceInfo().isEmpty()) {
                            Label deviceLabel = new Label("\uD83D\uDCBB " + h.getDeviceInfo());
                            deviceLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
                            bottomRow.getChildren().add(deviceLabel);
                        }
                        if (!ok && h.getRaisonEchec() != null && !h.getRaisonEchec().isEmpty()) {
                            Label reasonLabel = new Label("\u26A0 " + h.getRaisonEchec());
                            reasonLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #dc2626; -fx-font-weight: 500;");
                            bottomRow.getChildren().add(reasonLabel);
                        }

                        details.getChildren().addAll(topRow, bottomRow);
                        row.getChildren().addAll(statusIcon, details);
                        historyList.getChildren().add(row);
                    }

                    scrollPane.setContent(historyList);
                    contentBox.getChildren().addAll(statsRow, scrollPane);
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    contentBox.getChildren().clear();
                    Label err = new Label("Erreur: " + e.getMessage());
                    err.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 13px;");
                    err.setWrapText(true);
                    contentBox.getChildren().add(err);
                });
            }
        }).start();

        dialog.showAndWait();
    }

    private VBox createHistoryStatCard(String label, String value, String color, String emoji) {
        VBox card = new VBox(4);
        card.setAlignment(Pos.CENTER);
        card.setPrefWidth(150);
        card.setStyle("-fx-background-color: white; -fx-padding: 14 12; -fx-background-radius: 10; -fx-border-color: #e2e8f0; -fx-border-radius: 10;");
        Label emojiLabel = new Label(emoji);
        emojiLabel.setStyle("-fx-font-size: 18px;");
        Label valueLabel = new Label(value);
        valueLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: " + color + ";");
        Label nameLabel = new Label(label);
        nameLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #94a3b8; -fx-font-weight: 500;");
        card.getChildren().addAll(emojiLabel, valueLabel, nameLabel);
        return card;
    }


    /****************************************************************************************************/

    @FXML
    private VBox reclamationViewContainer;
    @FXML
    private Button btnReclamation;
    @FXML
    private VBox cartesView;
    @FXML
    private Button btnCartes;
    @FXML
    private AdminCarteController cartesViewController;

    private AfficherReclamationController reclamationViewController;

    @FXML
    public void showCartes(ActionEvent event) {
        setActiveButton(btnCartes);
        pageTitle.setText("Gestion des Cartes");
        showView(cartesView);
        if (cartesViewController != null) { cartesViewController.refreshTable(); }
    }

    @FXML
    public void showReclamation(ActionEvent event) {
        try {
            // Activer le bouton et changer le titre
            setActiveButton(btnReclamation);
            pageTitle.setText("Gestion des Réclamations");

            // Cacher toutes les autres vues
            dashboardView.setVisible(false);
            dashboardView.setManaged(false);
            pendingView.setVisible(false);
            pendingView.setManaged(false);
            clientsView.setVisible(false);
            clientsView.setManaged(false);
            creditsView.setVisible(false);
            creditsView.setManaged(false);
            contratsView.setVisible(false);
            contratsView.setManaged(false);
            comptesView.setVisible(false);
            comptesView.setManaged(false);
            transactionsAdminView.setVisible(false);
            transactionsAdminView.setManaged(false);
            profileView.setVisible(false);
            profileView.setManaged(false);

            // Chemin vers le fichier FXML
            String fxmlPath = "/views/admin/AfficherReclamation.fxml";

            System.out.println("Chargement du FXML: " + fxmlPath);
            System.out.println("URL: " + getClass().getResource(fxmlPath));

            // Vérifier si le fichier existe
            if (getClass().getResource(fxmlPath) == null) {
                throw new IOException("Fichier non trouvé: " + fxmlPath);
            }

            // Charger le FXML
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Parent reclamationView = loader.load();

            // Récupérer le controller
            reclamationViewController = loader.getController();

            // Vider et ajouter la nouvelle vue
            reclamationViewContainer.getChildren().clear();
            reclamationViewContainer.getChildren().add(reclamationView);

            // Rendre visible
            reclamationViewContainer.setVisible(true);
            reclamationViewContainer.setManaged(true);

            // Charger les données
            if (reclamationViewController != null) {
                reclamationViewController.loadReclamationsData();
            }

        } catch (IOException e) {
            e.printStackTrace();
            showStyledAlert("Erreur de chargement",
                    "Impossible de charger la vue des réclamations.\n" +
                            "Chemin: /views/admin/AfficherReclamation.fxml\n" +
                            "Erreur: " + e.getMessage(), "error");
        }
    }

}


