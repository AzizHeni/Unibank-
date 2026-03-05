package services.Reclamtion;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import org.json.JSONArray;
import org.json.JSONObject;

public class ToxicityService {

    private static final String API_URL =
            "https://router.huggingface.co/hf-inference/models/unitary/multilingual-toxic-xlm-roberta";

    private static final String TOKEN = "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";

    public boolean isToxic(String text) {
        HttpURLConnection conn = null;

        try {
            URL url = new URL(API_URL);
            conn = (HttpURLConnection) url.openConnection();

            conn.setRequestMethod("POST");
            conn.setRequestProperty("Authorization", "Bearer " + TOKEN);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Accept", "application/json");
            conn.setDoOutput(true);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);

            // UNIQUEMENT inputs - PAS de paramètres supplémentaires
            JSONObject json = new JSONObject();
            json.put("inputs", text);

            // Envoyer la requête
            try (OutputStream os = conn.getOutputStream()) {
                os.write(json.toString().getBytes());
                os.flush();
            }

            int responseCode = conn.getResponseCode();

            if (responseCode != 200) {
                // Lire l'erreur
                try (BufferedReader br = new BufferedReader(
                        new InputStreamReader(conn.getErrorStream()))) {
                    StringBuilder errorResponse = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) {
                        errorResponse.append(line);
                    }
                    System.err.println("API Error " + responseCode + ": " + errorResponse.toString());
                }
                return false;
            }

            // Lire la réponse
            StringBuilder response = new StringBuilder();
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(conn.getInputStream()))) {
                String line;
                while ((line = br.readLine()) != null) {
                    response.append(line);
                }
            }

            String responseStr = response.toString();
            System.out.println("API Response: " + responseStr);

            JSONArray result = new JSONArray(responseStr);

            if (result.length() > 0) {
                JSONArray scores = result.getJSONArray(0);

                for (int i = 0; i < scores.length(); i++) {
                    JSONObject obj = scores.getJSONObject(i);

                    String label = obj.getString("label");
                    double score = obj.getDouble("score");

                    if (label.equals("toxic") || label.equals("severe_toxic") ||
                            label.equals("insult") || label.equals("obscene") ||
                            label.equals("threat") || label.equals("identity_hate")) {

                        if (score > 0.5) {
                            System.out.println("Toxic detected: " + label + " with score: " + score);
                            return true;
                        }
                    }
                }
            }

        } catch (Exception e) {
            System.err.println("Error checking toxicity: " + e.getMessage());
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }

        return false;
    }
}