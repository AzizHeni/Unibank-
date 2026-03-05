package controllers.client;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.Stage;
import models.Utilisateur;
import services.carte.FaceIDService;
import utils.SessionManager;

import org.bytedeco.opencv.opencv_core.Mat;
import org.bytedeco.opencv.opencv_videoio.VideoCapture;
import org.bytedeco.opencv.global.opencv_imgcodecs;

import java.io.ByteArrayInputStream;
import java.io.File;

import static org.bytedeco.opencv.global.opencv_imgcodecs.imencode;
import org.bytedeco.javacpp.BytePointer;

/**
 * Controller for face ID verification used before card transactions.
 * Uses OpenCV Bytedeco to stream the webcam and capture a photo for face matching.
 */
public class FaceIDController {

    @FXML private ImageView cameraView;
    @FXML private Label     resultLabel;

    private VideoCapture camera;
    private volatile boolean running = true;
    private boolean verified = false;
    private int userId = -1;

    public boolean isVerified() { return verified; }

    /** Optionally set userId before showing the dialog. Falls back to SessionManager. */
    public void setUserId(int id) { this.userId = id; }

    private int resolveUserId() {
        if (userId > 0) return userId;
        Utilisateur u = SessionManager.getInstance().getCurrentUser();
        return (u != null) ? u.getId() : -1;
    }

    @FXML
    public void initialize() {
        camera = new VideoCapture(0);
        if (!camera.isOpened()) {
            System.out.println("[FaceID] Camera not opened!");
            return;
        }
        System.out.println("[FaceID] Camera opened successfully.");

        Thread cameraThread = new Thread(() -> {
            Mat frame = new Mat();
            while (running) {
                if (camera.read(frame)) {
                    Image image = matToImage(frame);
                    Platform.runLater(() -> cameraView.setImage(image));
                }
            }
        });
        cameraThread.setDaemon(true);
        cameraThread.start();
    }

    @FXML
    private void handleCapture() {
        try {
            Mat frame = new Mat();
            if (!camera.read(frame)) {
                resultLabel.setText("❌ Capture failed");
                return;
            }

            File capturedFile = new File("faces/captured.jpg");
            capturedFile.getParentFile().mkdirs();
            opencv_imgcodecs.imwrite(capturedFile.getAbsolutePath(), frame);

            FaceIDService service = new FaceIDService();
            int uid = resolveUserId();
            if (uid < 0) {
                resultLabel.setText("❌ Utilisateur non connecté.");
                return;
            }
            boolean success = service.verifyFace(uid, capturedFile);

            if (success) {
                resultLabel.setText("✅ Face Verified");
                verified = true;
            } else {
                resultLabel.setText("❌ Face Not Recognized");
                verified = false;
            }

            running = false;
            camera.release();

        } catch (Exception e) {
            e.printStackTrace();
            resultLabel.setText("❌ Error: " + e.getMessage());
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // HELPER – convert OpenCV Mat to JavaFX Image
    // ──────────────────────────────────────────────────────────────────────────
    private Image matToImage(Mat mat) {
        try {
            BytePointer buf = new BytePointer();
            imencode(".jpg", mat, buf);
            byte[] bytes = new byte[(int) buf.limit()];
            buf.get(bytes);
            return new Image(new ByteArrayInputStream(bytes));
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    @FXML
    public void handleCancel() {
        running = false;
        if (camera != null && camera.isOpened()) {
            camera.release();
        }
        if (cameraView != null && cameraView.getScene() != null) {
            Stage stage = (Stage) cameraView.getScene().getWindow();
            if (stage != null) { stage.close(); }
        }
    }
}
