package services.carte;

import utils.MyDatabase;

import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.sql.*;
import java.time.LocalDateTime;

import org.json.JSONObject;

/**
 * Forex / currency exchange service.
 * Fetches live exchange rates from open.er-api.com and saves them in the DB.
 */
public class ForexService {

    private Connection getConnection() {
        return MyDatabase.getInstance().getConnection();
    }

    /**
     * Fetches the exchange rate from base currency to target currency via free API.
     */
    public double getExchangeRate(String base, String target)
            throws IOException, InterruptedException {

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://open.er-api.com/v6/latest/" + base))
                .GET()
                .build();

        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString());

        JSONObject json  = new JSONObject(response.body());
        JSONObject rates = json.getJSONObject("rates");
        return rates.getDouble(target);
    }

    /**
     * Saves an exchange rate record to the exchange_rate table.
     */
    public void saveRate(String base, String target, double rate) {
        String sql = "INSERT INTO exchange_rate (base_currency, target_currency, rate, date_rate) " +
                     "VALUES (?, ?, ?, ?)";
        try {
            PreparedStatement ps = getConnection().prepareStatement(sql);
            ps.setString(1, base);
            ps.setString(2, target);
            ps.setDouble(3, rate);
            ps.setObject(4, LocalDateTime.now());
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
