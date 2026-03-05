package services.auth;

import io.github.cdimascio.dotenv.Dotenv;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class GrokService {

    private static final Dotenv dotenv = Dotenv.configure()
            .ignoreIfMissing()
            .load();

    private static final String API_KEY = dotenv.get("GROK_API_KEY", "");
    private static final String API_URL = "https://api.groq.com/openai/v1/chat/completions";

    // send prompt to Groq API
    public static String chat(String prompt) {
        if (API_KEY.isEmpty()) {
            return "Erreur: Clé API Grok non configurée dans le fichier .env";
        }
        try {
            String jsonBody = """
                {
                    "model": "llama-3.3-70b-versatile",
                    "messages": [
                        {"role": "system", "content": "Tu es un analyste bancaire expert. Tu génères des rapports professionnels en français sur les comptes bancaires. Sois concis, précis et utilise des bullet points. Ne dépasse pas 300 mots."},
                        {"role": "user", "content": %s}
                    ],
                    "temperature": 0.7,
                    "max_tokens": 1000
                }
                """.formatted(escapeJson(prompt));

            URL url = new URL(API_URL);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Authorization", "Bearer " + API_KEY);
            conn.setConnectTimeout(30000);
            conn.setReadTimeout(60000);

            conn.getOutputStream().write(jsonBody.getBytes(StandardCharsets.UTF_8));

            int responseCode = conn.getResponseCode();
            InputStream is = (responseCode >= 400) ? conn.getErrorStream() : conn.getInputStream();
            BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            reader.close();
            conn.disconnect();

            String response = sb.toString();
            System.out.println("[GROK] API response code: " + responseCode);

            if (responseCode >= 400) {
                System.err.println("[GROK] Error response: " + response);
                return "Erreur API (code " + responseCode + "): Impossible de générer le rapport.";
            }

            return extractContent(response);

        } catch (Exception e) {
            System.err.println("[GROK] Request failed: " + e.getMessage());
            e.printStackTrace();
            return "Erreur de connexion à l'API Grok: " + e.getMessage();
        }
    }

    // extract content from API response
    private static String extractContent(String json) {
        try {
            int contentIdx = json.indexOf("\"content\":");
            if (contentIdx == -1) return "Réponse invalide de l'API.";

            int startQuote = json.indexOf("\"", contentIdx + 10);
            if (startQuote == -1) return "Réponse invalide de l'API.";

            StringBuilder content = new StringBuilder();
            int i = startQuote + 1;
            while (i < json.length()) {
                char ch = json.charAt(i);
                if (ch == '\\' && i + 1 < json.length()) {
                    char next = json.charAt(i + 1);
                    switch (next) {
                        case 'n': content.append('\n'); break;
                        case 't': content.append('\t'); break;
                        case '"': content.append('"'); break;
                        case '\\': content.append('\\'); break;
                        default: content.append(next); break;
                    }
                    i += 2;
                } else if (ch == '"') {
                    break;
                } else {
                    content.append(ch);
                    i++;
                }
            }
            return content.toString();
        } catch (Exception e) {
            return "Erreur lors de l'analyse de la réponse.";
        }
    }

    private static String escapeJson(String text) {
        StringBuilder sb = new StringBuilder("\"");
        for (char c : text.toCharArray()) {
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default: sb.append(c);
            }
        }
        sb.append("\"");
        return sb.toString();
    }
}
