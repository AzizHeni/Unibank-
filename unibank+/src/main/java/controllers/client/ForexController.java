package controllers.client;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import services.carte.ForexService;

/**
 * Controller for the Currency Exchange (Forex) panel.
 */
public class ForexController {

    @FXML private ComboBox<String> baseCurrencyCombo;
    @FXML private ComboBox<String> targetCurrencyCombo;
    @FXML private TextField        amountField;
    @FXML private Label            resultLabel;

    private final ForexService forexService = new ForexService();

    @FXML
    public void initialize() {
        baseCurrencyCombo.setItems(FXCollections.observableArrayList("TND", "USD", "EUR", "GBP", "JPY"));
        targetCurrencyCombo.setItems(FXCollections.observableArrayList("USD", "EUR", "TND", "GBP", "JPY"));
        baseCurrencyCombo.setValue("TND");
        targetCurrencyCombo.setValue("EUR");
    }

    // ──────────────────────────────────────────────────────────────────────────
    // CONVERT
    // ──────────────────────────────────────────────────────────────────────────
    @FXML
    private void handleConvert() {
        try {
            String base   = baseCurrencyCombo.getValue();
            String target = targetCurrencyCombo.getValue();
            double amount = Double.parseDouble(amountField.getText());

            double rate   = forexService.getExchangeRate(base, target);
            double result = amount * rate;

            resultLabel.setText(String.format("%.4f %s", result, target));

            // Persist the rate
            forexService.saveRate(base, target, rate);

        } catch (NumberFormatException nfe) {
            resultLabel.setText("❌ Montant invalide");
        } catch (Exception e) {
            resultLabel.setText("❌ Erreur de conversion");
            e.printStackTrace();
        }
    }
}
