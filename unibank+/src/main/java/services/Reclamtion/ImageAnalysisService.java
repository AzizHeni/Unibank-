package services.Reclamtion;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

import org.json.JSONArray;
import org.json.JSONObject;

public class ImageAnalysisService {

    // 🔑 Token HuggingFace
    private static final String TOKEN = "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";

    // Use only the router endpoint which we know works for NSFW
    private static final String BASE_URL = "https://router.huggingface.co/hf-inference/models/";

    // Modèles - Using models that are known to work
    private static final String NSFW_MODEL = "Falconsai/nsfw_image_detection";

    // Try these specific models that are more likely to work
    private static final String[] CAPTION_MODELS = {
            "Salesforce/blip-image-captioning-base",      // BLIP
            "nlpconnect/vit-gpt2-image-captioning",       // ViT-GPT2
            "microsoft/git-base-coco",                     // Microsoft GIT
            "ydshieh/vit-gpt2-coco-en"                     // Alternative
    };

    // Cache for model availability
    private static final Map<String, Boolean> modelAvailabilityCache = new HashMap<>();

    // ==============================
    // 🔍 ANALYSE COMPLÈTE
    // ==============================
    public ImageAnalysisResult analyzeWithMetadata(String imagePath) throws Exception {
        ImageAnalysisResult result = new ImageAnalysisResult();

        try {
            boolean isAppropriate = isImageAppropriate(imagePath);
            String caption = getImageCaption(imagePath);

            boolean isFinancial = detectFinancialContent(caption);

            JSONObject json = new JSONObject();
            json.put("isAppropriate", isAppropriate);
            json.put("isFinancial", isFinancial);
            json.put("caption", caption != null ? caption : "No caption generated");
            json.put("analysis_date", LocalDateTime.now().toString());

            result.setJsonResult(json.toString(2));
            result.setAppropriate(isAppropriate);
            result.setFinancial(isFinancial);
            result.setCaption(caption);
            result.setAnalyseDate(LocalDateTime.now());

            System.out.println("=== DEBUG IMAGE ANALYSIS ===");
            System.out.println("NSFW (Appropriate): " + isAppropriate);
            System.out.println("Financial: " + isFinancial);
            System.out.println("Caption: " + caption);
            System.out.println("JSON Result: " + json.toString(2));
            System.out.println("============================");

        } catch (Exception e) {
            System.err.println("Error in analyzeWithMetadata: " + e.getMessage());
            e.printStackTrace();

            JSONObject errorJson = new JSONObject();
            errorJson.put("error", e.getMessage());
            errorJson.put("isAppropriate", false);
            errorJson.put("isFinancial", false);
            errorJson.put("caption", "");
            errorJson.put("analysis_date", LocalDateTime.now().toString());

            result.setJsonResult(errorJson.toString());
            result.setAppropriate(false);
            result.setFinancial(false);
            result.setCaption("");
            result.setAnalyseDate(LocalDateTime.now());
        }

        return result;
    }

    private boolean detectFinancialContent(String caption) {
        if (caption == null || caption.isEmpty()) return false;

        String[] keywords = {
                "banque", "compte", "solde", "crédit", "facture", "relevé", "virement",
                "euro", "dollar", "IBAN", "RIB", "invoice", "bank", "receipt", "chart",
                "financial", "money", "transaction", "payment", "check", "cheque", "cash",
                "budget", "finance", "account", "statement", "credit", "debit", "tax",
                "price", "cost", "bill", "fund", "loan", "mortgage", "interest", "investment",
                "€", "$", "£", "¥"
        };

        String captionLower = caption.toLowerCase();
        for (String k : keywords) {
            if (captionLower.contains(k.toLowerCase())) {
                System.out.println("Financial keyword detected: " + k);
                return true;
            }
        }
        return false;
    }

    // ==============================
    // 🌐 NSFW
    // ==============================
    public boolean isImageAppropriate(String imagePath) throws Exception {
        try {
            Boolean result = callHuggingFaceModel(imagePath, NSFW_MODEL, "nsfw");
            return result != null ? result : true;
        } catch (Exception e) {
            System.err.println("NSFW check failed, defaulting to appropriate: " + e.getMessage());
            return true; // Default to appropriate if NSFW check fails
        }
    }

    // ==============================
    // 🌐 CAPTION with fallback
    // ==============================
    public String getImageCaption(String imagePath) throws Exception {
        // First, check if any model is available
        Exception lastException = null;

        for (String model : CAPTION_MODELS) {
            // Skip if we know this model is unavailable
            if (modelAvailabilityCache.getOrDefault(model, true)) {
                try {
                    System.out.println("Trying caption model: " + model);
                    String result = callHuggingFaceModel(imagePath, model, "caption");

                    if (result != null && !result.isEmpty() && !result.startsWith("Error")) {
                        System.out.println("SUCCESS with model: " + model);
                        System.out.println("Caption: " + result);
                        return result;
                    }
                } catch (Exception e) {
                    System.err.println("Model " + model + " failed: " + e.getMessage());
                    modelAvailabilityCache.put(model, false); // Mark as unavailable
                    lastException = e;
                }
            } else {
                System.out.println("Skipping unavailable model: " + model);
            }
        }

        // If all models fail, return a generic caption based on file name
        System.out.println("All caption models failed, using fallback");
        return generateFallbackCaption(imagePath);
    }

    private String generateFallbackCaption(String imagePath) {
        try {
            Path path = Path.of(imagePath);
            String fileName = path.getFileName().toString();
            // Remove extension
            if (fileName.contains(".")) {
                fileName = fileName.substring(0, fileName.lastIndexOf('.'));
            }
            // Replace underscores and hyphens with spaces
            fileName = fileName.replace('_', ' ').replace('-', ' ');
            return "Image: " + fileName;
        } catch (Exception e) {
            return "Image uploaded for analysis";
        }
    }

    // ==============================
    // 🔧 Generic method to call Hugging Face models (CORRIGÉ)
    // ==============================
    private <T> T callHuggingFaceModel(String imagePath, String model, String type) throws Exception {
        byte[] imageData = Files.readAllBytes(Path.of(imagePath));
        String base64Image = Base64.getEncoder().encodeToString(imageData);

        System.out.println("Calling " + model + " with image size: " + imageData.length + " bytes");

        URL url = new URL(BASE_URL + model);

        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Authorization", "Bearer " + TOKEN);
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setRequestProperty("Accept", "application/json");
        conn.setDoOutput(true);
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(30000);

        // Créer le payload JSON avec l'image en Base64
        JSONObject payload = new JSONObject();
        payload.put("inputs", base64Image);

        // Ajouter des paramètres selon le type
        if ("caption".equals(type)) {
            // Pour le captioning
            JSONObject parameters = new JSONObject();
            parameters.put("max_new_tokens", 50);
            parameters.put("do_sample", false);
            payload.put("parameters", parameters);
        }

        // Envoyer la requête
        try (OutputStream os = conn.getOutputStream()) {
            os.write(payload.toString().getBytes("UTF-8"));
            os.flush();
        }

        int responseCode = conn.getResponseCode();

        // Lire la réponse
        InputStream stream = responseCode == 200 ? conn.getInputStream() : conn.getErrorStream();
        StringBuilder response = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(stream, "UTF-8"))) {
            String line;
            while ((line = br.readLine()) != null) {
                response.append(line);
            }
        }

        String responseStr = response.toString();

        // Vérifier si le modèle est en cours de chargement
        if (responseStr.contains("loading") || responseStr.contains("Loading")) {
            System.out.println("Model " + model + " is loading, waiting 5 seconds...");
            Thread.sleep(5000);
            return callHuggingFaceModel(imagePath, model, type);
        }

        if (responseCode != 200) {
            System.err.println("API Error (" + responseCode + ") for " + model + ": " +
                    (responseStr.length() > 200 ? responseStr.substring(0, 200) + "..." : responseStr));

            // Afficher l'erreur complète pour le débogage
            System.err.println("Complete error response: " + responseStr);

            if (responseCode == 404) {
                System.err.println("Model " + model + " not found (404)");
                return null;
            }

            throw new Exception("HF Error (" + responseCode + "): " + responseStr);
        }

        // Parse response
        return parseResponse(responseStr, type);
    }

    @SuppressWarnings("unchecked")
    private <T> T parseResponse(String responseStr, String type) {
        if ("nsfw".equals(type)) {
            try {
                JSONArray arr = new JSONArray(responseStr);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject obj = arr.getJSONObject(i);
                    String label = obj.getString("label");
                    double score = obj.getDouble("score");
                    System.out.println("DEBUG NSFW: " + label + " = " + score);
                    if ("nsfw".equalsIgnoreCase(label)) {
                        return (T) Boolean.valueOf(score < 0.6);
                    }
                }
                return (T) Boolean.TRUE;
            } catch (Exception e) {
                System.err.println("Error parsing NSFW response: " + responseStr);
                return (T) Boolean.TRUE;
            }
        } else {
            // Caption response parsing
            try {
                // Try as array first
                JSONArray arr = new JSONArray(responseStr);
                if (arr.length() > 0) {
                    Object first = arr.get(0);
                    if (first instanceof JSONObject) {
                        JSONObject obj = (JSONObject) first;
                        if (obj.has("generated_text")) {
                            return (T) obj.getString("generated_text");
                        }
                    } else if (first instanceof String) {
                        return (T) first;
                    }
                }
            } catch (Exception e) {
                try {
                    // Try as object
                    JSONObject obj = new JSONObject(responseStr);
                    if (obj.has("generated_text")) {
                        return (T) obj.getString("generated_text");
                    }
                } catch (Exception e2) {
                    // Return as is if it's a simple string
                    if (!responseStr.startsWith("<") && !responseStr.startsWith("{")) {
                        return (T) responseStr;
                    }
                    System.err.println("Unexpected response format: " + responseStr);
                }
            }
            return null;
        }
    }

    // ==============================
    // 🔍 TEST DE CONNEXION
    // ==============================
    public boolean testConnection() {
        try {
            URL url = new URL("https://router.huggingface.co/health");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(5000);

            int responseCode = conn.getResponseCode();
            System.out.println("HuggingFace API health check: " + responseCode);
            return responseCode == 200;
        } catch (Exception e) {
            System.err.println("HuggingFace API unreachable: " + e.getMessage());
            return false;
        }
    }

    // ==============================
    // 📦 RESULT OBJECT
    // ==============================
    public static class ImageAnalysisResult {
        private String jsonResult;
        private boolean appropriate;
        private boolean financial;
        private String caption;
        private LocalDateTime analyseDate;

        public String getJsonResult() { return jsonResult; }
        public void setJsonResult(String jsonResult) { this.jsonResult = jsonResult; }

        public boolean isAppropriate() { return appropriate; }
        public void setAppropriate(boolean appropriate) { this.appropriate = appropriate; }

        public boolean isFinancial() { return financial; }
        public void setFinancial(boolean financial) { this.financial = financial; }

        public String getCaption() { return caption; }
        public void setCaption(String caption) { this.caption = caption; }

        public LocalDateTime getAnalyseDate() { return analyseDate; }
        public void setAnalyseDate(LocalDateTime analyseDate) { this.analyseDate = analyseDate; }

        public String getAnalyseDateAsString() {
            return analyseDate != null ? analyseDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) : null;
        }
    }
}