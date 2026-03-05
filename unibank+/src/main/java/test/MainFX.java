package test;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import javafx.fxml.FXMLLoader;
import models.ClientStatus;
import models.Utilisateur;
import utils.DatabaseInitializer;
import utils.NavigationManager;
import utils.SessionManager;
import utils.TransactionQRServer;
public class MainFX extends Application {
    @Override
    public void init() throws Exception {
        super.init();
        System.out.println("Initializing database...");
        DatabaseInitializer.initialize();
        System.out.println("Database initialization complete.");
        TransactionQRServer.start();
    }
    @Override
    public void start(Stage primaryStage) {
        try {
            System.out.println("[DEBUG] Starting application...");
            NavigationManager.setPrimaryStage(primaryStage);
            System.out.println("[DEBUG] Primary stage set");
            primaryStage.setTitle("UniBank+");
            primaryStage.setMinWidth(900);
            primaryStage.setMinHeight(600);
            try {
                primaryStage.getIcons().add(new Image(getClass().getResourceAsStream("/assets/unibank-plus.png")));
            } catch (Exception e) {
                System.out.println("Could not load application icon: " + e.getMessage());
            }
            primaryStage.setOnCloseRequest(event -> {
                Platform.exit();
                System.exit(0);
            });
            Parent root = FXMLLoader.load(getClass().getResource("/views/auth/login.fxml"));
            Scene scene = new Scene(root, 1100, 750);
            primaryStage.setScene(scene);
            primaryStage.centerOnScreen();
            primaryStage.show();
            if (SessionManager.getInstance().restoreSession()) {
                System.out.println("[DEBUG] Session restored, navigating to appropriate page...");
                Utilisateur user = SessionManager.getInstance().getCurrentUser();
                System.out.println("[DEBUG] User: " + user.getEmail() + ", isClient: " + user.isClient() + ", status: " + user.getClientStatus() + ", offer: " + user.getSelectedOffer());
                if (user.isClient()) {
                    ClientStatus status = user.getClientStatus();
                    if (status == ClientStatus.APPROVED) {
                        System.out.println("[DEBUG] -> Client Dashboard");
                        NavigationManager.navigateToClientDashboard();
                    } else if (status == ClientStatus.PENDING) {
                        if (user.getSelectedOffer() == null || user.getSelectedOffer().isEmpty()) {
                            System.out.println("[DEBUG] -> Offers page (no offer selected)");
                            NavigationManager.navigateToOffers();
                        } else {
                            System.out.println("[DEBUG] -> Waiting Approval");
                            NavigationManager.navigateToWaitingApproval();
                        }
                    } else {
                        System.out.println("[DEBUG] -> Offers page (status: " + status + ")");
                        NavigationManager.navigateToOffers();
                    }
                } else {
                    System.out.println("[DEBUG] -> Admin Dashboard");
                    NavigationManager.navigateToAdminDashboard();
                }
            } else {
                System.out.println("[DEBUG] No valid session, showing login page");
            }
            System.out.println("[DEBUG] Application started successfully");
        } catch (Exception e) {
            System.err.println("=== EXCEPTION IN START METHOD ===");
            e.printStackTrace();
            System.err.println("Error starting application: " + e.getMessage());
            System.err.println("=================================");
        }
    }
    @Override
    public void stop() throws Exception {
        super.stop();
    }
    public static void main(String[] args) {
        launch(args);
    }
}
