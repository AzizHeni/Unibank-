package controllers.admin;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import models.Contrat;
import models.TypeContrat;
import services.credit.ContratService;
import utils.CreditUtils;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class ContratAdminController {

    private ContratService contratService;
    @FXML private VBox contratsCardsContainer;
    @FXML private Label contratsCountLabel;
    @FXML private Label contratsTotalLabel;
    @FXML private Label contratsActiveLabel;
    @FXML private Button statsBtn;
    @FXML private ComboBox<String> contratStatusFilter;
    @FXML private TextField contratSearchField;

    private List<Contrat> allContrats;

    public void initData(ContratService contratService) {
        this.contratService = contratService;
        setupContratFilters();
    }

    private void setupContratFilters() {
        if (contratStatusFilter != null) {
            contratStatusFilter.getItems().addAll("Tous", "Actif", "Terminé", "Expiré", "Signé", "Annulé");
            contratStatusFilter.setValue("Tous");
            contratStatusFilter.setOnAction(e -> filterContrats());
        }
        if (contratSearchField != null) {
            contratSearchField.textProperty().addListener((obs, old, val) -> filterContrats());
        }
    }

    public void filterContrats() {
        if (allContrats == null) return;

        List<Contrat> filtered = allContrats;

        String statusVal = contratStatusFilter != null ? contratStatusFilter.getValue() : "Tous";
        if (statusVal != null && !"Tous".equals(statusVal)) {
            filtered = filtered.stream()
                    .filter(c -> statusVal.equalsIgnoreCase(c.getStatut()))
                    .collect(Collectors.toList());
        }

        if (contratSearchField != null && contratSearchField.getText() != null && !contratSearchField.getText().trim().isEmpty()) {
            String query = contratSearchField.getText().trim().toLowerCase();
            filtered = filtered.stream().filter(c -> {
                if (c.getClientFullName() != null && c.getClientFullName().toLowerCase().contains(query)) return true;
                if (c.getClientEmail() != null && c.getClientEmail().toLowerCase().contains(query)) return true;
                if (c.getNumeroContrat() != null && c.getNumeroContrat().toLowerCase().contains(query)) return true;
                return false;
            }).collect(Collectors.toList());
        }

        contratsCardsContainer.getChildren().clear();
        if (filtered.isEmpty()) {
            Label emptyLabel = new Label("Aucun contrat trouvé");
            emptyLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #94a3b8; -fx-padding: 40 0;");
            contratsCardsContainer.getChildren().add(emptyLabel);
        } else {
            for (Contrat contrat : filtered) {
                contratsCardsContainer.getChildren().add(createContratCard(contrat));
            }
        }
    }

    @FXML
    public void refreshContratsData(ActionEvent event) {
        loadContratsData();
    }

    public void loadContratsData() {
        new Thread(() -> {
            try {
                List<Contrat> contrats = contratService.getAllContrats();
                int totalCount = contratService.getTotalContratsCount();
                int activeCount = contratService.getActiveContratsCount();

                Platform.runLater(() -> {
                    contratsCountLabel.setText(contrats.size() + " contrat(s)");
                    contratsTotalLabel.setText(String.valueOf(totalCount));
                    contratsActiveLabel.setText(String.valueOf(activeCount));
                    allContrats = contrats;
                    filterContrats();
                });
            } catch (Exception e) {
                e.printStackTrace();
                Platform.runLater(() -> contratsCountLabel.setText("Erreur de chargement"));
            }
        }).start();
    }

    private HBox createContratCard(Contrat contrat) {
        HBox card = new HBox(0);
        card.setStyle("-fx-background-color: white; -fx-background-radius: 14; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.06), 10, 0, 0, 2); -fx-padding: 20;");
        card.setAlignment(Pos.CENTER_LEFT);

        StackPane avatar = new StackPane();
        avatar.setPrefSize(48, 48);
        avatar.setMinSize(48, 48);
        avatar.setStyle("-fx-background-color: linear-gradient(to bottom right, #2259d6, #2c83fe); -fx-background-radius: 50;");
        String initials = "";
        if (contrat.getClientPrenom() != null && !contrat.getClientPrenom().isEmpty())
            initials += contrat.getClientPrenom().charAt(0);
        if (contrat.getClientNom() != null && !contrat.getClientNom().isEmpty())
            initials += contrat.getClientNom().charAt(0);
        Label avatarText = new Label(initials.toUpperCase());
        avatarText.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: white;");
        avatar.getChildren().add(avatarText);

        VBox clientInfo = new VBox(3);
        clientInfo.setStyle("-fx-padding: 0 0 0 15;");
        clientInfo.setPrefWidth(160);
        Label nameLabel = new Label(contrat.getClientFullName());
        nameLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");
        Label emailLabel = new Label(contrat.getClientEmail() != null ? contrat.getClientEmail() : "N/A");
        emailLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #94a3b8;");
        Label cinLabel = new Label("CIN: " + (contrat.getClientCin() != null ? contrat.getClientCin() : "N/A"));
        cinLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #94a3b8;");
        clientInfo.getChildren().addAll(nameLabel, emailLabel, cinLabel);

        VBox contratDetails = new VBox(3);
        contratDetails.setStyle("-fx-padding: 0 15;");
        contratDetails.setPrefWidth(150);
        Label numLabel = new Label(contrat.getNumeroContrat());
        numLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #2259d6;");
        Label montantLabel = new Label(String.format("%,.2f DT", contrat.getMontantCredit()));
        montantLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #1e293b; -fx-font-weight: 600;");
        Label mensualiteLabel = new Label("Mensualite: " + String.format("%,.2f DT", contrat.getMensualite()));
        mensualiteLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
        contratDetails.getChildren().addAll(numLabel, montantLabel, mensualiteLabel);

        VBox datesBox = new VBox(3);
        datesBox.setPrefWidth(130);
        datesBox.setStyle("-fx-padding: 0 10;");
        Label debutLabel = new Label("Debut: " + (contrat.getDateDebut() != null ? contrat.getDateDebut().toString() : "N/A"));
        debutLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
        Label finLabel = new Label("Fin: " + (contrat.getDateFin() != null ? contrat.getDateFin().toString() : "N/A"));
        finLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
        Label dureeLabel = new Label(contrat.getDureeEnMois() + " mois");
        dureeLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
        datesBox.getChildren().addAll(debutLabel, finLabel, dureeLabel);

        VBox statusBox = new VBox(5);
        statusBox.setAlignment(Pos.CENTER);
        statusBox.setPrefWidth(90);
        String statutStyle = "-fx-font-size: 11px; -fx-font-weight: 600; -fx-padding: 6 12; -fx-background-radius: 20; ";
        String badgeStyle = "ACTIVE".equals(contrat.getStatut()) ?
                statutStyle + "-fx-background-color: #dcfce7; -fx-text-fill: #16a34a;" :
                statutStyle + "-fx-background-color: #f1f5f9; -fx-text-fill: #64748b;";
        Label statusBadge = new Label("ACTIVE".equals(contrat.getStatut()) ? "🟢 Actif" : contrat.getStatut());
        statusBadge.setStyle(badgeStyle);
        statusBox.getChildren().add(statusBadge);

        VBox actionsBox = new VBox(6);
        actionsBox.setAlignment(Pos.CENTER);
        actionsBox.setStyle("-fx-padding: 0 0 0 10;");
        if (contrat.getCheminFichier() != null && !contrat.getCheminFichier().isEmpty()) {
            Button downloadBtn = new Button("📄 Ouvrir PDF");
            downloadBtn.setStyle("-fx-background-color: #2259d6; -fx-text-fill: white; -fx-font-size: 11px; -fx-font-weight: 600; -fx-padding: 8 14; -fx-background-radius: 8; -fx-cursor: hand;");
            downloadBtn.setOnAction(e -> CreditUtils.openContractUrl(contrat.getCheminFichier()));
            actionsBox.getChildren().add(downloadBtn);
        }

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        card.getChildren().addAll(avatar, clientInfo, contratDetails, datesBox, spacer, statusBox, actionsBox);
        return card;
    }

    @FXML
    public void showContratsStats(ActionEvent event) {
        Stage dialog = new Stage();
        dialog.initStyle(StageStyle.TRANSPARENT);
        dialog.initModality(Modality.APPLICATION_MODAL);

        VBox overlay = new VBox();
        overlay.setAlignment(Pos.CENTER);
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.4);");

        VBox modal = new VBox(0);
        modal.setMaxWidth(520);
        modal.setStyle("-fx-background-color: white; -fx-background-radius: 16; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.2), 25, 0, 0, 8);");

        // header
        VBox header = new VBox(6);
        header.setAlignment(Pos.CENTER);
        header.setStyle("-fx-background-color: linear-gradient(to bottom right, #7c3aed, #a855f7); -fx-padding: 24 30; -fx-background-radius: 16 16 0 0;");
        Label icon = new Label("\ud83d\udcca");
        icon.setStyle("-fx-font-size: 32px;");
        Label title = new Label("Statistiques des Contrats");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: white;");
        Label subtitle = new Label("Répartition par type de contrat");
        subtitle.setStyle("-fx-font-size: 12px; -fx-text-fill: rgba(255,255,255,0.85);");
        header.getChildren().addAll(icon, title, subtitle);

        VBox contentBox = new VBox(20);
        contentBox.setAlignment(Pos.CENTER);
        contentBox.setStyle("-fx-padding: 30;");
        ProgressIndicator spinner = new ProgressIndicator();
        spinner.setPrefSize(40, 40);
        Label loadingLabel = new Label("Chargement des statistiques...");
        loadingLabel.setStyle("-fx-text-fill: #64748b; -fx-font-size: 13px;");
        contentBox.getChildren().addAll(spinner, loadingLabel);

        HBox buttons = new HBox(12);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        buttons.setStyle("-fx-padding: 0 30 24 30;");
        Button closeBtn = new Button("Fermer");
        closeBtn.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #64748b; -fx-font-size: 13px; -fx-font-weight: 600; -fx-padding: 10 24; -fx-background-radius: 8; -fx-cursor: hand;");
        closeBtn.setOnAction(e -> dialog.close());
        buttons.getChildren().add(closeBtn);

        modal.getChildren().addAll(header, contentBox, buttons);
        overlay.getChildren().add(modal);
        overlay.setOnMouseClicked(e -> { if (e.getTarget() == overlay) dialog.close(); });

        Scene scene = new Scene(overlay, 580, 620);
        scene.setFill(Color.TRANSPARENT);
        dialog.setScene(scene);

        new Thread(() -> {
            try {
                Map<String, Integer> typeDistribution = contratService.getContratTypeDistribution();
                int totalContrats = contratService.getTotalContratsCount();
                int activeContrats = contratService.getActiveContratsCount();
                double avgAmount = contratService.getAverageContratAmount();
                double avgDuration = contratService.getAverageContratDuration();
                double totalAmount = contratService.getTotalContratAmount();

                Platform.runLater(() -> {
                    contentBox.getChildren().clear();

                    if (totalContrats == 0) {
                        Label noData = new Label("Aucun contrat trouvé.");
                        noData.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 14px;");
                        contentBox.getChildren().add(noData);
                        return;
                    }

                    // donut chart for contract type distribution
                    int totalTyped = typeDistribution.values().stream().mapToInt(Integer::intValue).sum();

                    String[] colors = {"#7c3aed", "#2259d6", "#d97706", "#16a34a", "#dc2626"};
                    String[] typeNames = new String[typeDistribution.size()];
                    int[] typeCounts = new int[typeDistribution.size()];
                    int idx = 0;
                    for (Map.Entry<String, Integer> entry : typeDistribution.entrySet()) {
                        String raw = entry.getKey();
                        try {
                            typeNames[idx] = TypeContrat.valueOf(raw).getDisplayName();
                        } catch (Exception e) {
                            typeNames[idx] = raw;
                        }
                        typeCounts[idx] = entry.getValue();
                        idx++;
                    }

                    StackPane chartPane = new StackPane();
                    chartPane.setPrefSize(180, 180);
                    chartPane.setMaxSize(180, 180);

                    if (totalTyped > 0) {
                        double startAngle = 0;
                        for (int i = 0; i < typeNames.length; i++) {
                            double pct = typeCounts[i] * 100.0 / totalTyped;
                            double arcLen = pct * 3.6;
                            if (arcLen > 0) {
                                Arc arc = createArc(startAngle, arcLen, colors[i % colors.length]);
                                chartPane.getChildren().add(arc);
                                startAngle += arcLen;
                            }
                        }
                    }

                    javafx.scene.shape.Circle centerCircle = new javafx.scene.shape.Circle(50);
                    centerCircle.setFill(Color.WHITE);
                    Label centerLabel = new Label(totalTyped + "\ncontrats");
                    centerLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #1e293b; -fx-text-alignment: center;");
                    centerLabel.setAlignment(Pos.CENTER);
                    chartPane.getChildren().addAll(centerCircle, centerLabel);

                    // legend
                    VBox legend = new VBox(10);
                    legend.setAlignment(Pos.CENTER_LEFT);
                    for (int i = 0; i < typeNames.length; i++) {
                        double pct = totalTyped > 0 ? typeCounts[i] * 100.0 / totalTyped : 0;
                        legend.getChildren().add(createLegendItem(typeNames[i], typeCounts[i], pct, colors[i % colors.length]));
                    }

                    HBox chartRow = new HBox(30);
                    chartRow.setAlignment(Pos.CENTER);
                    chartRow.getChildren().addAll(chartPane, legend);

                    // summary stats cards
                    HBox statsRow = new HBox(12);
                    statsRow.setAlignment(Pos.CENTER);
                    statsRow.getChildren().addAll(
                        createStatCard("Total", String.valueOf(totalContrats), "#7c3aed"),
                        createStatCard("Actifs", String.valueOf(activeContrats), "#16a34a"),
                        createStatCard("Moy. montant", String.format("%,.0f DT", avgAmount), "#2259d6"),
                        createStatCard("Moy. durée", String.format("%.0f mois", avgDuration), "#d97706")
                    );

                    // total amount bar
                    Label totalBar = new Label(String.format("Montant total des contrats: %,.2f DT", totalAmount));
                    totalBar.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #1e293b; -fx-padding: 12 16; -fx-background-color: #f5f3ff; -fx-background-radius: 8;");
                    totalBar.setMaxWidth(Double.MAX_VALUE);
                    totalBar.setAlignment(Pos.CENTER);

                    contentBox.getChildren().addAll(chartRow, statsRow, totalBar);
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    contentBox.getChildren().clear();
                    Label err = new Label("Erreur: " + e.getMessage());
                    err.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 13px;");
                    contentBox.getChildren().add(err);
                });
            }
        }).start();

        dialog.showAndWait();
    }

    private Arc createArc(double startAngle, double length, String color) {
        Arc arc = new Arc(90, 90, 85, 85, startAngle, length);
        arc.setType(ArcType.ROUND);
        arc.setFill(Color.web(color));
        arc.setStroke(Color.WHITE);
        arc.setStrokeWidth(2);
        return arc;
    }

    private HBox createLegendItem(String label, int count, double pct, String color) {
        HBox item = new HBox(10);
        item.setAlignment(Pos.CENTER_LEFT);
        Label dot = new Label("\u25cf");
        dot.setStyle("-fx-text-fill: " + color + "; -fx-font-size: 16px;");
        VBox info = new VBox(2);
        Label nameLabel = new Label(label);
        nameLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: #1e293b;");
        nameLabel.setWrapText(true);
        nameLabel.setMaxWidth(140);
        Label detailLabel = new Label(count + " (" + String.format("%.1f%%", pct) + ")");
        detailLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
        info.getChildren().addAll(nameLabel, detailLabel);
        item.getChildren().addAll(dot, info);
        return item;
    }

    private VBox createStatCard(String label, String value, String color) {
        VBox card = new VBox(4);
        card.setAlignment(Pos.CENTER);
        card.setStyle("-fx-background-color: #f8fafc; -fx-padding: 12 10; -fx-background-radius: 10; -fx-min-width: 95;");
        Label valLabel = new Label(value);
        valLabel.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: " + color + ";");
        Label lblLabel = new Label(label);
        lblLabel.setStyle("-fx-font-size: 10px; -fx-text-fill: #64748b;");
        card.getChildren().addAll(valLabel, lblLabel);
        return card;
    }
}
