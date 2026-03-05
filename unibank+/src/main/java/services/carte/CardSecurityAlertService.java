package services.carte;

import utils.MyDatabase;

import org.json.JSONObject;

import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.sql.*;
import java.time.LocalDateTime;

/**
 * Geographic security service for card usage.
 * Detects the user's country via IP geolocation and logs alerts when
 * the detected country differs from the registered one.
 */
public class CardSecurityAlertService {

    private Connection getConnection() {
        return MyDatabase.getInstance().getConnection();
    }

    // ──────────────────────────────────────────────────────────────────────────
    // GET COUNTRY from IP geolocation (ip-api.com, free tier)
    // ──────────────────────────────────────────────────────────────────────────
    public String getUserCountry() throws IOException, InterruptedException {
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://ip-api.com/json/"))
                .GET()
                .build();
        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString());
        JSONObject json = new JSONObject(response.body());
        return json.getString("country");
    }

    // ──────────────────────────────────────────────────────────────────────────
    // CREATE SECURITY ALERT record in DB
    // ──────────────────────────────────────────────────────────────────────────
    public void createSecurityAlert(int carteId, String detectedCountry) {
        String sql = "INSERT INTO security_alert " +
                     "(carte_id, detected_country, message, date_alert, status) " +
                     "VALUES (?, ?, ?, ?, ?)";
        try {
            PreparedStatement ps = getConnection().prepareStatement(sql);
            ps.setInt(1, carteId);
            ps.setString(2, detectedCountry);
            ps.setString(3, "Suspicious login from " + detectedCountry);
            ps.setObject(4, LocalDateTime.now());
            ps.setString(5, "OPEN");
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
