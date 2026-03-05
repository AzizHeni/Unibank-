package controllers.client;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.Stage;
import models.Utilisateur;
import utils.SessionManager;

import org.bytedeco.opencv.opencv_core.Mat;
import org.bytedeco.opencv.opencv_videoio.VideoCapture;
import org.bytedeco.opencv.global.opencv_imgcodecs;

import static org.bytedeco.opencv.global.opencv_imgcodecs.imencode;
import org.bytedeco.javacpp.BytePointer;

import java.io.ByteArrayInputStream;
import java.io.File;

/**
 * Controller for registering a user's face reference photo.
 * Captures a frame from the webcam and saves it as faces/user_{id}.jpg.
 * Must be done once before Face ID transaction verification works.
 */
public class FaceRegistrationController {

    @FXML private ImageView cameraView;
    @FXML private Label     statusLabel;
    @FXML private Button    btnCapture;

    private VideoCapture camera;
    private volatile boolean running = true;

    @FXML
    public void initialize() {
        camera = new VideoCapture(0);
        if (!camera.isOpened()) {
            statusLabel.setText("❌ Caméra indisponible.");
            if (btnCapture != null) btnCapture.setDisable(true);
            return;
        }

        statusLabel.setText("Positionnez votre visage et cliquez sur Enregistrer.");

        Thread cameraThread = new Thread(() -> {
            Mat frame = new Mat();
            while (running) {
                if (camera.read(frame)) {
                    Image img = matToImage(frame);
                    if (img != null) Platform.runLater(() -> cameraView.setImage(img));
                }
                try { Thread.sleep(33); } catch (InterruptedException ignored) {}
            }
        });
        cameraThread.setDaemon(true);
        cameraThread.start();
    }

    @FXML
    public void handleRegister() {
        Utilisateur user = SessionManager.getInstance().getCurrentUser();
        if (user == null) {
            statusLabel.setText("❌ Aucun utilisateur connecté.");
            return;
        }

        try {
            Mat frame = new Mat();
            if (!camera.read(frame)) {
                statusLabel.setText("❌ Échec de la capture.");
                return;
            }

            File dir = new File("faces");
            dir.mkdirs();
            File out = new File("faces/user_" + user.getId() + ".jpg");
            opencv_imgcodecs.imwrite(out.getAbsolutePath(), frame);

            running = false;
            camera.release();

            Platform.runLater(() -> {
                statusLabel.setStyle("-fx-text-fill:#16a34a; -fx-font-weight:bold;");
                statusLabel.setText("✅ Visage enregistré — Face ID activé !");
                if (btnCapture != null) btnCapture.setDisable(true);

                // Close window after 1.5 s
                new Thread(() -> {
                    try { Thread.sleep(1500); } catch (InterruptedException ignored) {}
                    Platform.runLater(this::closeWindow);
                }).start();
            });

        } catch (Exception e) {
            e.printStackTrace();
            statusLabel.setText("❌ Erreur : " + e.getMessage());
        }
    }

    @FXML
    public void handleCancel() {
        running = false;
        if (camera != null && camera.isOpened()) camera.release();
        closeWindow();
    }

    private void closeWindow() {
        if (cameraView != null && cameraView.getScene() != null) {
            Stage stage = (Stage) cameraView.getScene().getWindow();
            if (stage != null) stage.close();
        }
    }

    private Image matToImage(Mat mat) {
        try {
            BytePointer buf = new BytePointer();
            imencode(".jpg", mat, buf);
            byte[] bytes = new byte[(int) buf.limit()];
            buf.get(bytes);
            return new Image(new ByteArrayInputStream(bytes));
        } catch (Exception e) {
            return null;
        }
    }
}
