package controllers.client;

import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import models.Credit;
import models.TypeContrat;
import services.credit.CreditService;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class ClientContratController {

    private final CreditService creditService;

    public ClientContratController(CreditService creditService) {
        this.creditService = creditService;
    }

    public void showContractDialog(Credit credit, Runnable onSuccess) {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.initStyle(StageStyle.TRANSPARENT);

        VBox overlay = new VBox();
        overlay.setAlignment(Pos.CENTER);
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.4); -fx-padding: 30;");

        VBox root = new VBox(0);
        root.setMaxWidth(580);
        root.setStyle("-fx-background-color: white; -fx-background-radius: 20; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.2), 30, 0, 0, 8);");

        StackPane header = new StackPane();
        header.setStyle("-fx-background-color: linear-gradient(to right, #7c3aed, #a855f7); -fx-background-radius: 20 20 0 0; -fx-padding: 28 30;");
        VBox headerContent = new VBox(6);
        headerContent.setAlignment(Pos.CENTER_LEFT);
        Label headerIcon = new Label("\uD83D\uDCDD");
        headerIcon.setStyle("-fx-font-size: 28px;");
        Label headerTitle = new Label("Choisir votre contrat");
        headerTitle.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: white;");
        Label headerSub = new Label("Credit #CRD-" + String.format("%06d", credit.getIdCredit()) + "  |  " + String.format("%,.2f DT", credit.getMontant()) + "  |  " + credit.getDureeEnMois() + " mois");
        headerSub.setStyle("-fx-font-size: 12px; -fx-text-fill: rgba(255,255,255,0.85);");
        headerContent.getChildren().addAll(headerIcon, headerTitle, headerSub);

        Button closeBtn = new Button("\u2715");
        closeBtn.setStyle("-fx-background-color: rgba(255,255,255,0.2); -fx-text-fill: white; -fx-font-size: 16px; -fx-font-weight: bold; -fx-padding: 6 12; -fx-background-radius: 50; -fx-cursor: hand;");
        closeBtn.setOnAction(e -> dialog.close());
        StackPane.setAlignment(closeBtn, Pos.TOP_RIGHT);

        header.getChildren().addAll(headerContent, closeBtn);

        VBox body = new VBox(20);
        body.setStyle("-fx-padding: 25 30 30 30;");

        HBox summaryRow = new HBox(0);
        summaryRow.setStyle("-fx-background-color: #f8fafc; -fx-background-radius: 12; -fx-border-color: #e2e8f0; -fx-border-radius: 12;");
        summaryRow.getChildren().addAll(
                createSummaryItem("\uD83D\uDCB0", "Mensualite", String.format("%,.2f DT", credit.getMensualite())),
                createSummaryItem("\uD83D\uDCC8", "Taux", String.format("%.2f%%", credit.getTauxInteret())),
                createSummaryItem("\uD83D\uDCBC", "Salaire", String.format("%,.2f DT", credit.getSalaireMensuel())),
                createSummaryItem("\uD83D\uDCCA", "Total", String.format("%,.2f DT", credit.getMontantTotal()))
        );

        Label sectionType = new Label("Type de contrat");
        sectionType.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");

        final int[] selectedTypeIdx = {-1};
        VBox typeCards = new VBox(10);

        Label typeDescDisplay = new Label();
        typeDescDisplay.setStyle("-fx-font-size: 12px; -fx-text-fill: #6366f1; -fx-wrap-text: true; -fx-padding: 10 14; -fx-background-color: #f5f3ff; -fx-background-radius: 8;");
        typeDescDisplay.setWrapText(true);
        typeDescDisplay.setVisible(false);
        typeDescDisplay.setManaged(false);

        Label typeErrorLabel = new Label();
        typeErrorLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 11px;");
        typeErrorLabel.setVisible(false);
        typeErrorLabel.setManaged(false);

        VBox[] cardRefs = new VBox[TypeContrat.values().length];
        for (int i = 0; i < TypeContrat.values().length; i++) {
            TypeContrat t = TypeContrat.values()[i];
            final int idx = i;

            VBox typeCard = new VBox(4);
            typeCard.setStyle("-fx-background-color: #f8fafc; -fx-padding: 14 18; -fx-background-radius: 10; -fx-border-color: #e2e8f0; -fx-border-radius: 10; -fx-cursor: hand;");

            HBox typeRow = new HBox(12);
            typeRow.setAlignment(Pos.CENTER_LEFT);

            String emoji = switch (t) {
                case PRELEVEMENT_AUTOMATIQUE -> "\uD83C\uDFE6";
                case PAIEMENT_MENSUEL -> "\uD83D\uDCB3";
                case PAIEMENT_DIFFERE -> "\u23F3";
            };
            Label typeEmoji = new Label(emoji);
            typeEmoji.setStyle("-fx-font-size: 22px;");

            VBox typeInfo = new VBox(2);
            HBox.setHgrow(typeInfo, Priority.ALWAYS);
            Label typeName = new Label(t.getDisplayName());
            typeName.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: #1e293b;");

            HBox badges = new HBox(8);
            Label penBadge = new Label("Penalite retard: " + String.format("%.1f%%", t.getPenaliteRetard()));
            penBadge.setStyle("-fx-font-size: 10px; -fx-text-fill: #dc2626; -fx-background-color: #fee2e2; -fx-padding: 2 8; -fx-background-radius: 10;");
            badges.getChildren().add(penBadge);
            if (t.getMajorationTaux() > 0) {
                Label majBadge = new Label("Taux +" + String.format("%.1f%%", t.getMajorationTaux()));
                majBadge.setStyle("-fx-font-size: 10px; -fx-text-fill: #d97706; -fx-background-color: #fef3c7; -fx-padding: 2 8; -fx-background-radius: 10;");
                badges.getChildren().add(majBadge);
            } else {
                Label noBadge = new Label("Pas de majoration");
                noBadge.setStyle("-fx-font-size: 10px; -fx-text-fill: #059669; -fx-background-color: #dcfce7; -fx-padding: 2 8; -fx-background-radius: 10;");
                badges.getChildren().add(noBadge);
            }
            typeInfo.getChildren().addAll(typeName, badges);

            Label radio = new Label("\u25CB");
            radio.setStyle("-fx-font-size: 18px; -fx-text-fill: #cbd5e1;");

            typeRow.getChildren().addAll(typeEmoji, typeInfo, radio);
            typeCard.getChildren().add(typeRow);
            cardRefs[idx] = typeCard;

            typeCard.setOnMouseClicked(ev -> {
                selectedTypeIdx[0] = idx;
                for (int j = 0; j < cardRefs.length; j++) {
                    if (j == idx) {
                        cardRefs[j].setStyle("-fx-background-color: #f5f3ff; -fx-padding: 14 18; -fx-background-radius: 10; -fx-border-color: #7c3aed; -fx-border-width: 2; -fx-border-radius: 10; -fx-cursor: hand;");
                        ((Label) ((HBox) cardRefs[j].getChildren().get(0)).getChildren().get(2)).setText("\u25C9");
                        ((Label) ((HBox) cardRefs[j].getChildren().get(0)).getChildren().get(2)).setStyle("-fx-font-size: 18px; -fx-text-fill: #7c3aed;");
                    } else {
                        cardRefs[j].setStyle("-fx-background-color: #f8fafc; -fx-padding: 14 18; -fx-background-radius: 10; -fx-border-color: #e2e8f0; -fx-border-radius: 10; -fx-cursor: hand;");
                        ((Label) ((HBox) cardRefs[j].getChildren().get(0)).getChildren().get(2)).setText("\u25CB");
                        ((Label) ((HBox) cardRefs[j].getChildren().get(0)).getChildren().get(2)).setStyle("-fx-font-size: 18px; -fx-text-fill: #cbd5e1;");
                    }
                }
                typeDescDisplay.setText(TypeContrat.values()[idx].getDescription());
                typeDescDisplay.setVisible(true);
                typeDescDisplay.setManaged(true);
                typeErrorLabel.setVisible(false);
                typeErrorLabel.setManaged(false);
            });

            typeCards.getChildren().add(typeCard);
        }

        VBox motifSection = new VBox(6);
        Label motifLabel = new Label("Motif du choix de contrat");
        motifLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");
        TextArea motifArea = new TextArea();
        motifArea.setPromptText("Expliquez pourquoi vous avez choisi ce type de contrat (min. 10 caracteres)...");
        motifArea.setPrefRowCount(3);
        motifArea.setStyle("-fx-font-size: 13px; -fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 10; -fx-background-radius: 10;");
        Label motifCounter = new Label("0 / 10 caracteres minimum");
        motifCounter.setStyle("-fx-font-size: 10px; -fx-text-fill: #94a3b8;");
        motifArea.textProperty().addListener((obs, o, n) -> {
            int len = n != null ? n.trim().length() : 0;
            motifCounter.setText(len + " / 10 caracteres minimum");
            motifCounter.setStyle("-fx-font-size: 10px; -fx-text-fill: " + (len >= 10 ? "#059669" : "#94a3b8") + ";");
        });
        Label motifErrorLbl = new Label();
        motifErrorLbl.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 11px;");
        motifErrorLbl.setVisible(false);
        motifErrorLbl.setManaged(false);
        motifSection.getChildren().addAll(motifLabel, motifArea, motifCounter, motifErrorLbl);

        Label datesSection = new Label("Dates du contrat");
        datesSection.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");

        HBox datesRow = new HBox(16);
        datesRow.setAlignment(Pos.CENTER_LEFT);

        VBox datePriseBox = new VBox(6);
        HBox.setHgrow(datePriseBox, Priority.ALWAYS);
        HBox datePriseHeader = new HBox(6);
        datePriseHeader.setAlignment(Pos.CENTER_LEFT);
        Label dpIcon = new Label("\uD83D\uDCC5");
        dpIcon.setStyle("-fx-font-size: 13px;");
        Label datePriseLabel = new Label("Date de prise");
        datePriseLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: #374151;");
        datePriseHeader.getChildren().addAll(dpIcon, datePriseLabel);
        DatePicker datePrisePkr = new DatePicker();
        datePrisePkr.setPromptText("Date future");
        datePrisePkr.setMaxWidth(Double.MAX_VALUE);
        datePrisePkr.setStyle("-fx-font-size: 12px;");
        Label datePriseErrLabel = new Label();
        datePriseErrLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 11px;");
        datePriseErrLabel.setVisible(false);
        datePriseErrLabel.setManaged(false);
        datePriseBox.getChildren().addAll(datePriseHeader, datePrisePkr, datePriseErrLabel);

        VBox dateDebutBox = new VBox(6);
        HBox.setHgrow(dateDebutBox, Priority.ALWAYS);
        HBox dateDebutHeader = new HBox(6);
        dateDebutHeader.setAlignment(Pos.CENTER_LEFT);
        Label ddIcon = new Label("\uD83D\uDCC6");
        ddIcon.setStyle("-fx-font-size: 13px;");
        Label dateDebutLabel = new Label("Debut paiement");
        dateDebutLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: #374151;");
        dateDebutHeader.getChildren().addAll(ddIcon, dateDebutLabel);
        DatePicker dateDebutPkr = new DatePicker();
        dateDebutPkr.setPromptText("Apres date de prise");
        dateDebutPkr.setMaxWidth(Double.MAX_VALUE);
        dateDebutPkr.setStyle("-fx-font-size: 12px;");
        Label dateDebutErrLabel = new Label();
        dateDebutErrLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 11px;");
        dateDebutErrLabel.setVisible(false);
        dateDebutErrLabel.setManaged(false);
        dateDebutBox.getChildren().addAll(dateDebutHeader, dateDebutPkr, dateDebutErrLabel);

        datesRow.getChildren().addAll(datePriseBox, dateDebutBox);

        Label dateHint = new Label("Le delai entre la prise et le debut de paiement ne peut pas depasser 3 mois.");
        dateHint.setStyle("-fx-font-size: 10px; -fx-text-fill: #94a3b8; -fx-font-style: italic;");

        Label dialogMessage = new Label();
        dialogMessage.setStyle("-fx-font-size: 12px;");
        dialogMessage.setWrapText(true);

        HBox buttonRow = new HBox(12);
        buttonRow.setAlignment(Pos.CENTER_RIGHT);
        buttonRow.setStyle("-fx-padding: 10 0 0 0;");

        Button cancelBtn = new Button("Annuler");
        cancelBtn.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #64748b; -fx-font-size: 13px; -fx-font-weight: 600; -fx-padding: 12 28; -fx-background-radius: 10; -fx-cursor: hand;");
        cancelBtn.setOnAction(e -> dialog.close());

        Button submitBtn = new Button();
        HBox submitGraphic = new HBox(8);
        submitGraphic.setAlignment(Pos.CENTER);
        Label submitIcon = new Label("\u2714");
        submitIcon.setStyle("-fx-font-size: 14px; -fx-text-fill: white;");
        Label submitText = new Label("Soumettre le contrat");
        submitText.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: white;");
        submitGraphic.getChildren().addAll(submitIcon, submitText);
        submitBtn.setGraphic(submitGraphic);
        submitBtn.setStyle("-fx-background-color: linear-gradient(to right, #7c3aed, #a855f7); -fx-padding: 12 28; -fx-background-radius: 10; -fx-cursor: hand;");

        submitBtn.setOnAction(e -> {
            typeErrorLabel.setVisible(false); typeErrorLabel.setManaged(false);
            motifErrorLbl.setVisible(false); motifErrorLbl.setManaged(false);
            datePriseErrLabel.setVisible(false); datePriseErrLabel.setManaged(false);
            dateDebutErrLabel.setVisible(false); dateDebutErrLabel.setManaged(false);
            dialogMessage.setText("");

            boolean valid = true;

            if (selectedTypeIdx[0] < 0) {
                typeErrorLabel.setText("Veuillez selectionner un type de contrat.");
                typeErrorLabel.setVisible(true); typeErrorLabel.setManaged(true);
                valid = false;
            }

            String motifText = motifArea.getText();
            if (motifText == null || motifText.trim().length() < 10) {
                motifErrorLbl.setText("Le motif doit contenir au moins 10 caracteres.");
                motifErrorLbl.setVisible(true); motifErrorLbl.setManaged(true);
                valid = false;
            }

            LocalDate dpVal = datePrisePkr.getValue();
            if (dpVal == null) {
                datePriseErrLabel.setText("Veuillez selectionner la date de prise.");
                datePriseErrLabel.setVisible(true); datePriseErrLabel.setManaged(true);
                valid = false;
            } else if (!dpVal.isAfter(LocalDate.now())) {
                datePriseErrLabel.setText("La date de prise doit etre dans le futur.");
                datePriseErrLabel.setVisible(true); datePriseErrLabel.setManaged(true);
                valid = false;
            }

            LocalDate ddVal = dateDebutPkr.getValue();
            if (ddVal == null) {
                dateDebutErrLabel.setText("Veuillez selectionner la date de debut.");
                dateDebutErrLabel.setVisible(true); dateDebutErrLabel.setManaged(true);
                valid = false;
            } else if (dpVal != null) {
                if (!ddVal.isAfter(dpVal)) {
                    dateDebutErrLabel.setText("Doit etre apres la date de prise.");
                    dateDebutErrLabel.setVisible(true); dateDebutErrLabel.setManaged(true);
                    valid = false;
                } else {
                    long monthsDiff = ChronoUnit.MONTHS.between(dpVal, ddVal);
                    if (monthsDiff > 3) {
                        dateDebutErrLabel.setText("Delai max: 3 mois.");
                        dateDebutErrLabel.setVisible(true); dateDebutErrLabel.setManaged(true);
                        valid = false;
                    }
                }
            }

            if (!valid) return;

            TypeContrat selectedType = TypeContrat.values()[selectedTypeIdx[0]];
            submitBtn.setDisable(true);
            dialogMessage.setText("Soumission en cours...");
            dialogMessage.setStyle("-fx-text-fill: #7c3aed; -fx-font-size: 12px; -fx-font-weight: 600;");

            new Thread(() -> {
                boolean success = creditService.submitContractChoice(
                        credit.getIdCredit(),
                        credit.getIdClient(),
                        selectedType,
                        motifText != null ? motifText.trim() : "",
                        dpVal,
                        ddVal
                );
                Platform.runLater(() -> {
                    submitBtn.setDisable(false);
                    if (success) {
                        dialog.close();
                        if (onSuccess != null) onSuccess.run();
                    } else {
                        dialogMessage.setText("Erreur lors de la soumission. Veuillez reessayer.");
                        dialogMessage.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 12px;");
                    }
                });
            }).start();
        });

        buttonRow.getChildren().addAll(cancelBtn, submitBtn);

        body.getChildren().addAll(
                summaryRow,
                sectionType, typeCards, typeDescDisplay, typeErrorLabel,
                motifSection,
                datesSection, datesRow, dateHint,
                dialogMessage, buttonRow
        );

        root.getChildren().addAll(header, body);

        ScrollPane scrollPane = new ScrollPane(root);
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(true);
        scrollPane.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setMaxWidth(580);
        scrollPane.setMaxHeight(680);

        overlay.getChildren().add(scrollPane);

        Scene scene = new Scene(overlay, 700, 740);
        scene.setFill(javafx.scene.paint.Color.TRANSPARENT);
        dialog.setScene(scene);
        dialog.showAndWait();
    }

    private VBox createSummaryItem(String icon, String label, String value) {
        VBox item = new VBox(4);
        item.setAlignment(Pos.CENTER);
        item.setStyle("-fx-padding: 12 0;");
        HBox.setHgrow(item, Priority.ALWAYS);
        Label iconLbl = new Label(icon);
        iconLbl.setStyle("-fx-font-size: 16px;");
        Label valLbl = new Label(value);
        valLbl.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");
        Label lblLbl = new Label(label);
        lblLbl.setStyle("-fx-font-size: 10px; -fx-text-fill: #94a3b8;");
        item.getChildren().addAll(iconLbl, valLbl, lblLbl);
        return item;
    }
}
