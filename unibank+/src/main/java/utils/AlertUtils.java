package utils;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DialogPane;
import javafx.scene.image.Image;

import javafx.stage.Stage;
import java.util.Optional;
public class AlertUtils {
    public static void showSuccess(String title, String message) {
        Alert alert = createStyledAlert(AlertType.INFORMATION, title, message);
        alert.setHeaderText("Succès");
        alert.showAndWait();
    }
    public static void showError(String title, String message) {
        Alert alert = createStyledAlert(AlertType.ERROR, title, message);
        alert.setHeaderText("Erreur");
        alert.showAndWait();
    }
    public static void showWarning(String title, String message) {
        Alert alert = createStyledAlert(AlertType.WARNING, title, message);
        alert.setHeaderText("Attention");
        alert.showAndWait();
    }
    public static void showInfo(String title, String message) {
        Alert alert = createStyledAlert(AlertType.INFORMATION, title, message);
        alert.setHeaderText("Information");
        alert.showAndWait();
    }
    public static boolean showConfirmation(String title, String message) {
        Alert alert = createStyledAlert(AlertType.CONFIRMATION, title, message);
        alert.setHeaderText("Confirmation");
        ButtonType yesButton = new ButtonType("Oui", ButtonBar.ButtonData.YES);
        ButtonType noButton = new ButtonType("Non", ButtonBar.ButtonData.NO);
        alert.getButtonTypes().setAll(yesButton, noButton);
        Optional<ButtonType> result = alert.showAndWait();
        return result.isPresent() && result.get() == yesButton;
    }
    public static void showSessionExpired(Runnable onConfirm) {
        Alert alert = createStyledAlert(AlertType.WARNING, "Session Expirée",
            "Votre session a expiré pour des raisons de sécurité.\nVeuillez vous reconnecter.");
        alert.setHeaderText("Session Expirée");
        DialogPane dialogPane = alert.getDialogPane();
        dialogPane.getStyleClass().add("session-expired-dialog");
        alert.showAndWait().ifPresent(response -> {
            if (onConfirm != null) {
                onConfirm.run();
            }
        });
    }
    public static void showValidationError(String message) {
        Alert alert = createStyledAlert(AlertType.WARNING, "Erreur de validation", message);
        alert.setHeaderText("Veuillez corriger les erreurs suivantes");
        alert.showAndWait();
    }
    private static Alert createStyledAlert(AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setContentText(content);
        DialogPane dialogPane = alert.getDialogPane();
        try {
            dialogPane.getStylesheets().add(
                AlertUtils.class.getResource("/styles/main.css").toExternalForm()
            );
        } catch (Exception e) {
        }
        dialogPane.getStyleClass().add("custom-alert");
        try {
            Stage stage = (Stage) dialogPane.getScene().getWindow();
            stage.getIcons().add(
                new Image(AlertUtils.class.getResourceAsStream("/assets/unibank-plus.png"))
            );
        } catch (Exception e) {
        }
        return alert;
    }
}
