package utils;

import javafx.animation.PauseTransition;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;

public class FormValidationUtils {

    private static final String ERROR_BORDER = "-fx-border-color: #dc2626; -fx-border-width: 1.5; -fx-border-radius: 8;";
    private static final String ERROR_LABEL_STYLE = "-fx-text-fill: #dc2626; -fx-font-size: 11px; -fx-font-weight: 500; -fx-padding: 2 0 0 4;";
    private static final String SUCCESS_BORDER = "-fx-border-color: #16a34a; -fx-border-width: 1.5; -fx-border-radius: 8;";

    public static void setFieldError(TextField field, String message) {
        String baseStyle = field.getStyle().replaceAll("-fx-border-color:[^;]+;", "").replaceAll("-fx-border-width:[^;]+;", "");
        field.setStyle(baseStyle + ERROR_BORDER);

        VBox parent = findParentVBox(field);
        if (parent != null) {
            removeErrorLabel(parent, field);
            Label errorLabel = new Label(message);
            errorLabel.setStyle(ERROR_LABEL_STYLE);
            errorLabel.setUserData("error-" + field.getId());
            int idx = parent.getChildren().indexOf(field) + 1;
            if (idx > 0 && idx <= parent.getChildren().size()) {
                parent.getChildren().add(idx, errorLabel);
            } else {
                parent.getChildren().add(errorLabel);
            }
        }
    }

    public static void setComboError(ComboBox<?> combo, String message) {
        String baseStyle = combo.getStyle().replaceAll("-fx-border-color:[^;]+;", "").replaceAll("-fx-border-width:[^;]+;", "");
        combo.setStyle(baseStyle + ERROR_BORDER);

        VBox parent = findParentVBox(combo);
        if (parent != null) {
            removeErrorLabel(parent, combo);
            Label errorLabel = new Label(message);
            errorLabel.setStyle(ERROR_LABEL_STYLE);
            errorLabel.setUserData("error-" + combo.getId());
            int idx = parent.getChildren().indexOf(combo) + 1;
            if (idx > 0 && idx <= parent.getChildren().size()) {
                parent.getChildren().add(idx, errorLabel);
            } else {
                parent.getChildren().add(errorLabel);
            }
        }
    }

    public static void clearFieldError(TextField field) {
        String baseStyle = field.getStyle().replaceAll("-fx-border-color:[^;]+;", "").replaceAll("-fx-border-width:[^;]+;", "");
        field.setStyle(baseStyle + "-fx-border-color: #e2e8f0; -fx-border-radius: 8;");

        VBox parent = findParentVBox(field);
        if (parent != null) {
            removeErrorLabel(parent, field);
        }
    }

    public static void clearComboError(ComboBox<?> combo) {
        String baseStyle = combo.getStyle().replaceAll("-fx-border-color:[^;]+;", "").replaceAll("-fx-border-width:[^;]+;", "");
        combo.setStyle(baseStyle + "-fx-border-color: #e2e8f0; -fx-border-radius: 8;");

        VBox parent = findParentVBox(combo);
        if (parent != null) {
            removeErrorLabel(parent, combo);
        }
    }

    public static void setFieldSuccess(TextField field) {
        String baseStyle = field.getStyle().replaceAll("-fx-border-color:[^;]+;", "").replaceAll("-fx-border-width:[^;]+;", "");
        field.setStyle(baseStyle + SUCCESS_BORDER);

        VBox parent = findParentVBox(field);
        if (parent != null) {
            removeErrorLabel(parent, field);
        }

        PauseTransition pause = new PauseTransition(Duration.seconds(2));
        pause.setOnFinished(e -> clearFieldError(field));
        pause.play();
    }

    public static void showInlineError(VBox container, String message) {
        removeInlineMessage(container);
        Label errorLabel = new Label("⚠ " + message);
        errorLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 12px; -fx-font-weight: 500; -fx-padding: 8 12; " +
                "-fx-background-color: #fef2f2; -fx-background-radius: 8; -fx-border-color: #fecaca; -fx-border-radius: 8;");
        errorLabel.setUserData("inline-message");
        errorLabel.setMaxWidth(Double.MAX_VALUE);
        container.getChildren().add(0, errorLabel);

        PauseTransition pause = new PauseTransition(Duration.seconds(5));
        pause.setOnFinished(e -> removeInlineMessage(container));
        pause.play();
    }

    public static void showInlineSuccess(VBox container, String message) {
        removeInlineMessage(container);
        Label successLabel = new Label("✓ " + message);
        successLabel.setStyle("-fx-text-fill: #16a34a; -fx-font-size: 12px; -fx-font-weight: 500; -fx-padding: 8 12; " +
                "-fx-background-color: #f0fdf4; -fx-background-radius: 8; -fx-border-color: #bbf7d0; -fx-border-radius: 8;");
        successLabel.setUserData("inline-message");
        successLabel.setMaxWidth(Double.MAX_VALUE);
        container.getChildren().add(0, successLabel);

        PauseTransition pause = new PauseTransition(Duration.seconds(4));
        pause.setOnFinished(e -> removeInlineMessage(container));
        pause.play();
    }

    public static boolean validateMontant(TextField field, String value) {
        if (value == null || value.trim().isEmpty()) {
            setFieldError(field, "Le montant est requis");
            return false;
        }
        try {
            double montant = Double.parseDouble(value.trim());
            if (montant <= 0) {
                setFieldError(field, "Le montant doit etre superieur a 0");
                return false;
            }
            clearFieldError(field);
            return true;
        } catch (NumberFormatException e) {
            setFieldError(field, "Montant invalide (ex: 100.50)");
            return false;
        }
    }

    public static boolean validateRequired(TextField field, String fieldName) {
        if (field.getText() == null || field.getText().trim().isEmpty()) {
            setFieldError(field, fieldName + " est requis");
            return false;
        }
        clearFieldError(field);
        return true;
    }

    public static boolean validateComboRequired(ComboBox<?> combo, String fieldName) {
        if (combo.getSelectionModel().getSelectedItem() == null) {
            setComboError(combo, fieldName + " est requis");
            return false;
        }
        clearComboError(combo);
        return true;
    }

    public static void clearAllErrors(Node... nodes) {
        for (Node node : nodes) {
            if (node instanceof TextField) {
                clearFieldError((TextField) node);
            } else if (node instanceof ComboBox) {
                clearComboError((ComboBox<?>) node);
            }
        }
    }

    public static void addLiveValidation(TextField field, String fieldName) {
        field.textProperty().addListener((obs, old, val) -> {
            if (val != null && !val.trim().isEmpty()) {
                clearFieldError(field);
            }
        });
    }

    public static void addMontantLiveValidation(TextField field) {
        field.textProperty().addListener((obs, old, val) -> {
            if (val != null && !val.trim().isEmpty()) {
                try {
                    double d = Double.parseDouble(val.trim());
                    if (d > 0) {
                        clearFieldError(field);
                    }
                } catch (NumberFormatException ignored) {}
            }
        });
    }

    private static VBox findParentVBox(Node node) {
        Node parent = node.getParent();
        while (parent != null) {
            if (parent instanceof VBox) {
                return (VBox) parent;
            }
            parent = parent.getParent();
        }
        return null;
    }

    private static void removeErrorLabel(VBox parent, Node field) {
        String errorId = "error-" + (field.getId() != null ? field.getId() : field.hashCode());
        List<Node> toRemove = new ArrayList<>();
        for (Node child : parent.getChildren()) {
            if (child instanceof Label && errorId.equals(child.getUserData())) {
                toRemove.add(child);
            }
        }
        parent.getChildren().removeAll(toRemove);
    }

    private static void removeInlineMessage(VBox container) {
        List<Node> toRemove = new ArrayList<>();
        for (Node child : container.getChildren()) {
            if ("inline-message".equals(child.getUserData())) {
                toRemove.add(child);
            }
        }
        container.getChildren().removeAll(toRemove);
    }
}
