package utils;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import java.io.IOException;
public class NavigationManager {
    private static Stage primaryStage;
    private static final String APP_TITLE = "UniBank+";
    private static final int DEFAULT_WIDTH = 1200;
    private static final int DEFAULT_HEIGHT = 800;
    public static void setPrimaryStage(Stage stage) {
        primaryStage = stage;
        primaryStage.setTitle(APP_TITLE);
        try {
            primaryStage.getIcons().add(
                new Image(NavigationManager.class.getResourceAsStream("/assets/unibank-plus.png"))
            );
        } catch (Exception e) {
            System.err.println("[ERROR] Could not load app icon: " + e.getMessage());
        }
    }
    public static void navigateTo(String fxmlPath) {
        navigateTo(fxmlPath, DEFAULT_WIDTH, DEFAULT_HEIGHT);
    }
    public static void navigateTo(String fxmlPath, int width, int height) {
        try {
            Parent root = FXMLLoader.load(NavigationManager.class.getResource(fxmlPath));
            Scene scene = new Scene(root, width, height);
            scene.getStylesheets().add(
                NavigationManager.class.getResource("/styles/main.css").toExternalForm()
            );
            primaryStage.setScene(scene);
            primaryStage.centerOnScreen();
            primaryStage.show();
            System.out.println("[LOG] Navigated to: " + fxmlPath);
        } catch (IOException e) {
            System.err.println("[ERROR] Failed to navigate to " + fxmlPath + ": " + e.getMessage());
            e.printStackTrace();
        }
    }
    public static void navigateToLogin() {
        navigateTo("/views/auth/login.fxml", 900, 600);
    }
    public static void navigateToSignup() {
        navigateTo("/views/auth/signup.fxml", 900, 650);
    }
    public static void navigateToVerification() {
        navigateTo("/views/auth/verification.fxml", 600, 500);
    }
    public static void navigateToOffers() {
        navigateTo("/views/client/offers.fxml", 1100, 750);
    }
    public static void navigateToWaitingApproval() {
        navigateTo("/views/client/waiting_approval.fxml", 1100, 750);
    }
    public static void navigateToClientDashboard() {
        navigateTo("/views/client/client_dashboard.fxml", DEFAULT_WIDTH, DEFAULT_HEIGHT);
    }
    public static void navigateToAdminDashboard() {
        navigateTo("/views/admin/admin_dashboard.fxml", DEFAULT_WIDTH, DEFAULT_HEIGHT);
    }
    
    public static void navigateToForgotPassword() {
        navigateTo("/views/auth/forgot_password.fxml", 900, 550);
    }
    
    public static void navigateToResetPassword() {
        navigateTo("/views/auth/reset_password.fxml", 550, 700);
    }
    public static FXMLLoader getLoader(String fxmlPath) {
        return new FXMLLoader(NavigationManager.class.getResource(fxmlPath));
    }
    public static void showScene(Scene scene) {
        primaryStage.setScene(scene);
        primaryStage.centerOnScreen();
        primaryStage.show();
    }
    public static Stage getPrimaryStage() {
        return primaryStage;
    }
    public static void setTitle(String title) {
        if (primaryStage != null) {
            primaryStage.setTitle(APP_TITLE + " - " + title);
        }
    }
    public static void resetTitle() {
        if (primaryStage != null) {
            primaryStage.setTitle(APP_TITLE);
        }
    }
}
