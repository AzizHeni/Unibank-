package utils;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import models.Compte;
import models.TransactionBancaire;
import models.Utilisateur;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class TransactionQRServer {

    private static final String SUPABASE_URL = "https://hzrukulcbqlxrmdzgyiu.supabase.co";
    private static final String SUPABASE_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Imh6cnVrdWxjYnFseHJtZHpneWl1Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3NzA5MTI4NjUsImV4cCI6MjA4NjQ4ODg2NX0.ex-ENGuCn9hOL7gs91QrnH_dohjQJzTOTZ54BGiPyhk";
    private static final String BUCKET = "unibank+";
    private static final HttpClient HTTP = HttpClient.newHttpClient();

    public static void start() {}

    private static String uploadToSupabase(byte[] pdfBytes, int transactionId) throws Exception {
        String fileName = "Recu_TXN_" + String.format("%08d", transactionId)
                + "_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))
                + ".pdf";
        String uploadPath  = "transactions/" + fileName;
        String encodedPath = URLEncoder.encode(uploadPath, StandardCharsets.UTF_8).replace("+", "%20");
        String uploadUrl   = SUPABASE_URL + "/storage/v1/object/" + BUCKET + "/" + encodedPath;

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(uploadUrl))
                .header("Authorization", "Bearer " + SUPABASE_KEY)
                .header("apikey", SUPABASE_KEY)
                .header("Content-Type", "application/pdf")
                .header("x-upsert", "true")
                .POST(HttpRequest.BodyPublishers.ofByteArray(pdfBytes))
                .build();

        HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200 && response.statusCode() != 201) {
            throw new Exception("Supabase upload failed (" + response.statusCode() + "): " + response.body());
        }
        return SUPABASE_URL + "/storage/v1/object/public/" + BUCKET + "/" + encodedPath;
    }

    public static void showQRDialog(Window owner, TransactionBancaire t, Compte compte, Utilisateur user) {
        Stage dialog = new Stage(StageStyle.TRANSPARENT);
        dialog.initModality(Modality.APPLICATION_MODAL);
        if (owner != null) dialog.initOwner(owner);

        VBox root = new VBox(16);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(28));
        root.setPrefWidth(300);
        root.setStyle("-fx-background-color: white; -fx-background-radius: 16; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.18), 20, 0, 0, 4);");

        Label title = new Label("📱 QR Code - Télécharger le reçu");
        title.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");
        title.setWrapText(true);
        title.setMaxWidth(250);

        Label sub = new Label("TXN-" + String.format("%08d", t.getIdTransaction()) + "  ·  " + String.format("%.2f DT", t.getMontant()));
        sub.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");

        Label statusLabel = new Label("⏳ Upload en cours sur Supabase...");
        statusLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #2259d6;");

        ImageView qrView = new ImageView();
        qrView.setFitWidth(200);
        qrView.setFitHeight(200);
        qrView.setVisible(false);

        Label hintLabel = new Label();
        hintLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
        hintLabel.setWrapText(true);
        hintLabel.setMaxWidth(260);
        hintLabel.setVisible(false);

        Button closeBtn = new Button("Fermer");
        closeBtn.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #64748b; -fx-font-size: 13px; -fx-font-weight: 600; -fx-padding: 10 30; -fx-background-radius: 8; -fx-cursor: hand;");
        closeBtn.setOnAction(e -> dialog.close());

        root.getChildren().addAll(title, sub, statusLabel, qrView, hintLabel, closeBtn);

        StackPane overlay = new StackPane(root);
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.4);");
        overlay.setOnMouseClicked(e -> { if (e.getTarget() == overlay) dialog.close(); });

        Scene scene = new Scene(overlay, 360, 460);
        scene.setFill(Color.TRANSPARENT);
        dialog.setScene(scene);
        dialog.show();

        new Thread(() -> {
            try {
                byte[] pdfBytes = TransactionPDFExporter.generateReceiptBytes(t, compte, user);
                Platform.runLater(() -> statusLabel.setText("⬆️ PDF généré, envoi vers Supabase..."));
                String publicUrl = uploadToSupabase(pdfBytes, t.getIdTransaction());
                Platform.runLater(() -> {
                    statusLabel.setText("✅ Prêt ! Scannez pour télécharger");
                    statusLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #16a34a;");
                    try {
                        String encoded = URLEncoder.encode(publicUrl, StandardCharsets.UTF_8.name());
                        String qrUrl = "https://api.qrserver.com/v1/create-qr-code/?data=" + encoded + "&size=200x200&margin=10";
                        Image qrImage = new Image(qrUrl, 200, 200, true, true, true);
                        qrImage.progressProperty().addListener((obs, old, val) -> {
                            if (val.doubleValue() >= 1.0) {
                                Platform.runLater(() -> {
                                    qrView.setImage(qrImage);
                                    qrView.setVisible(true);
                                    hintLabel.setText("Scannez avec votre téléphone pour télécharger le PDF de la transaction");
                                    hintLabel.setVisible(true);
                                });
                            }
                        });
                    } catch (Exception ex) {
                        statusLabel.setText("❌ Erreur QR: " + ex.getMessage());
                        statusLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #dc2626;");
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    statusLabel.setText("❌ Erreur: " + e.getMessage());
                    statusLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #dc2626;");
                });
            }
        }).start();
    }
}
