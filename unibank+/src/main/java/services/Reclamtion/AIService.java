package services.Reclamtion;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONException;

public class AIService {

    private static final String TOKEN = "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";
    // Utiliser un modèle de sentiment en français
    private static final String MODEL = "nlptown/bert-base-multilingual-uncased-sentiment";
    // Alternative: "cardiffnlp/twitter-xlm-roberta-base-sentiment"

    public String analyzeSentiment(String text) {
        try {
            System.out.println("🔍 Analyse sentiment pour: " + text);
            String response = callHuggingFaceAPI(text);
            System.out.println("📥 Réponse API: " + response);
            return extractSentimentFromResponse(response);
        } catch (Exception e) {
            System.out.println("❌ Error analyzing sentiment: " + e.getMessage());
            e.printStackTrace();
            return "NEUTRE";
        }
    }

    private String callHuggingFaceAPI(String text) throws IOException {
        URL url = new URL("https://router.huggingface.co/hf-inference/models/" + MODEL);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Authorization", "Bearer " + TOKEN);
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setRequestProperty("Accept", "application/json");
        conn.setDoOutput(true);
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(30000);

        // Créer le payload JSON correct
        JSONObject payload = new JSONObject();
        payload.put("inputs", text);

        // Ajouter des paramètres optionnels
        JSONObject parameters = new JSONObject();
        parameters.put("top_k", 3); // Retourner les top 3 prédictions
        payload.put("parameters", parameters);

        try (OutputStream os = conn.getOutputStream()) {
            os.write(payload.toString().getBytes("UTF-8"));
            os.flush();
        }

        int responseCode = conn.getResponseCode();

        // Lire la réponse
        InputStream is = (responseCode == 200) ? conn.getInputStream() : conn.getErrorStream();
        StringBuilder response = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, "UTF-8"))) {
            String line;
            while ((line = br.readLine()) != null) {
                response.append(line);
            }
        }

        String responseStr = response.toString();

        // Vérifier si le modèle est en cours de chargement
        if (responseStr.contains("loading")) {
            System.out.println("⏳ Modèle en chargement, attente de 5 secondes...");
            try {
                Thread.sleep(5000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return callHuggingFaceAPI(text); // Réessayer
        }

        if (responseCode != 200) {
            System.err.println("❌ API Error (" + responseCode + "): " + responseStr);
            throw new IOException("API returned error code: " + responseCode);
        }

        return responseStr;
    }

    private String extractSentimentFromResponse(String response) {
        if (response == null || response.isEmpty()) {
            return "NEUTRE";
        }

        // Vérifier si c'est une erreur
        if (response.contains("\"error\"")) {
            System.out.println("❌ API Error in response: " + response);
            return "NEUTRE";
        }

        try {
            // La réponse peut être un array
            JSONArray arr = new JSONArray(response);
            return extractSentimentFromArray(arr);
        } catch (JSONException e) {
            try {
                // Ou un objet
                JSONObject obj = new JSONObject(response);
                return extractSentimentFromObject(obj);
            } catch (JSONException e2) {
                System.out.println("❌ Impossible de parser la réponse: " + response);
                return "NEUTRE";
            }
        }
    }

    private String extractSentimentFromArray(JSONArray arr) {
        try {
            if (arr.length() == 0) return "NEUTRE";

            // Le modèle nlptown/bert-base-multilingual-uncased-sentiment retourne des scores de 1 à 5
            // 1-2: NEGATIF, 3: NEUTRE, 4-5: POSITIF
            if (arr.length() == 1) {
                Object first = arr.get(0);
                if (first instanceof JSONArray) {
                    // Format: [[{"label":"5 stars","score":0.85}, ...]]
                    JSONArray innerArr = (JSONArray) first;
                    return extractSentimentFromScoreArray(innerArr);
                } else if (first instanceof JSONObject) {
                    // Format: [{"label":"POSITIVE","score":0.95}]
                    JSONObject obj = (JSONObject) first;
                    return mapLabelToSentiment(obj.optString("label", ""));
                }
            } else {
                // Format: [{"label":"POSITIVE","score":0.95}, ...]
                return extractSentimentFromScoreArray(arr);
            }
        } catch (JSONException e) {
            System.out.println("❌ Erreur parsing array: " + e.getMessage());
        }
        return "NEUTRE";
    }

    private String extractSentimentFromScoreArray(JSONArray arr) {
        try {
            double maxScore = -1;
            String bestLabel = "NEUTRE";

            for (int i = 0; i < arr.length(); i++) {
                JSONObject item = arr.getJSONObject(i);
                String label = item.optString("label", "");
                double score = item.optDouble("score", 0);

                if (score > maxScore) {
                    maxScore = score;
                    bestLabel = label;
                }
            }

            return mapLabelToSentiment(bestLabel);
        } catch (JSONException e) {
            System.out.println("❌ Erreur parsing scores: " + e.getMessage());
            return "NEUTRE";
        }
    }

    private String extractSentimentFromObject(JSONObject obj) {
        try {
            // Chercher les champs communs
            if (obj.has("label")) {
                return mapLabelToSentiment(obj.getString("label"));
            }
            if (obj.has("sentiment")) {
                return mapLabelToSentiment(obj.getString("sentiment"));
            }

            // Chercher dans les résultats
            if (obj.has("result") || obj.has("results")) {
                JSONArray results = obj.optJSONArray("result") != null ?
                        obj.getJSONArray("result") : obj.getJSONArray("results");
                return extractSentimentFromArray(results);
            }
        } catch (JSONException e) {
            System.out.println("❌ Erreur parsing object: " + e.getMessage());
        }
        return "NEUTRE";
    }

    private String mapLabelToSentiment(String label) {
        if (label == null || label.isEmpty()) return "NEUTRE";

        String upperLabel = label.toUpperCase();

        // Pour le modèle nlptown/bert-base-multilingual-uncased-sentiment
        if (upperLabel.contains("5 STARS") || upperLabel.contains("4 STARS") ||
                upperLabel.contains("POSITIVE") || upperLabel.startsWith("4") || upperLabel.startsWith("5")) {
            return "POSITIF";
        }

        if (upperLabel.contains("1 STAR") || upperLabel.contains("2 STARS") ||
                upperLabel.contains("NEGATIVE") || upperLabel.startsWith("1") || upperLabel.startsWith("2")) {
            return "NEGATIF";
        }

        if (upperLabel.contains("3 STARS") || upperLabel.contains("NEUTRAL") || upperLabel.startsWith("3")) {
            return "NEUTRE";
        }

        // Fallback
        return "NEUTRE";
    }

    // Méthode utilitaire pour tester
    public static void main(String[] args) {
        AIService service = new AIService();

        // Tests
        String[] tests = {
                "Je suis très content de ce service",
                "C'est une expérience horrible",
                "Le service est correct sans plus",
                "Problème de carte bancaire"
        };

        for (String test : tests) {
            String result = service.analyzeSentiment(test);
            System.out.println("Texte: " + test + " -> Sentiment: " + result);
        }
    }
}