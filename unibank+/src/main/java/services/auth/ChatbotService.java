package services.auth;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

// chatbot service - communicates with the local AI server
public class ChatbotService {

    private static final String BASE_URL = "http://localhost:8000";

    // send message to chatbot
    public static String chat(String message) {
        try {
            String jsonBody = "{\"message\": " + escapeJson(message) + "}";

            HttpURLConnection conn = createConnection("/chat", "POST");
            conn.getOutputStream().write(jsonBody.getBytes(StandardCharsets.UTF_8));

            int code = conn.getResponseCode();
            String response = readStream(code >= 400 ? conn.getErrorStream() : conn.getInputStream());
            conn.disconnect();

            if (code >= 400) {
                System.err.println("[CHATBOT] Error " + code + ": " + response);
                return "Désolé, une erreur est survenue. Réessayez.";
            }

            return extractField(response, "response");

        } catch (java.net.ConnectException e) {
            return "Le serveur IA n'est pas disponible. Assurez-vous que le serveur est démarré (python server.py).";
        } catch (Exception e) {
            System.err.println("[CHATBOT] Error: " + e.getMessage());
            return "Erreur de connexion au chatbot: " + e.getMessage();
        }
    }

    // send audio file for transcription
    public static String transcribe(File audioFile) {
        try {
            String boundary = "----UniBankBoundary" + System.currentTimeMillis();

            HttpURLConnection conn = (HttpURLConnection) new URL(BASE_URL + "/transcribe").openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
            conn.setConnectTimeout(30000);
            conn.setReadTimeout(120000);

            try (OutputStream out = conn.getOutputStream()) {
                out.write(("--" + boundary + "\r\n").getBytes());
                out.write(("Content-Disposition: form-data; name=\"file\"; filename=\"" + audioFile.getName() + "\"\r\n").getBytes());
                out.write(("Content-Type: application/octet-stream\r\n\r\n").getBytes());

                try (FileInputStream fis = new FileInputStream(audioFile)) {
                    byte[] buf = new byte[8192];
                    int len;
                    while ((len = fis.read(buf)) != -1) {
                        out.write(buf, 0, len);
                    }
                }

                out.write(("\r\n--" + boundary + "--\r\n").getBytes());
            }

            int code = conn.getResponseCode();
            String response = readStream(code >= 400 ? conn.getErrorStream() : conn.getInputStream());
            conn.disconnect();

            if (code >= 400) {
                System.err.println("[CHATBOT] Transcribe error " + code + ": " + response);
                return null;
            }

            return extractField(response, "text");

        } catch (java.net.ConnectException e) {
            return null;
        } catch (Exception e) {
            System.err.println("[CHATBOT] Transcribe error: " + e.getMessage());
            return null;
        }
    }

    // check if AI server is running
    public static boolean isServerAvailable() {
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL(BASE_URL + "/health").openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(3000);
            conn.setReadTimeout(3000);
            int code = conn.getResponseCode();
            conn.disconnect();
            return code == 200;
        } catch (Exception e) {
            return false;
        }
    }

    private static HttpURLConnection createConnection(String path, String method) throws IOException {
        URL url = new URL(BASE_URL + path);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod(method);
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(60000);
        return conn;
    }

    private static String readStream(InputStream is) throws IOException {
        if (is == null) return "";
        BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            sb.append(line);
        }
        reader.close();
        return sb.toString();
    }

    // extract field from json
    private static String extractField(String json, String field) {
        String key = "\"" + field + "\":";
        int idx = json.indexOf(key);
        if (idx == -1) return json;

        int startQuote = json.indexOf("\"", idx + key.length());
        if (startQuote == -1) return json;

        StringBuilder sb = new StringBuilder();
        int i = startQuote + 1;
        while (i < json.length()) {
            char ch = json.charAt(i);
            if (ch == '\\' && i + 1 < json.length()) {
                char next = json.charAt(i + 1);
                switch (next) {
                    case 'n': sb.append('\n'); break;
                    case 't': sb.append('\t'); break;
                    case '"': sb.append('"'); break;
                    case '\\': sb.append('\\'); break;
                    default: sb.append(next); break;
                }
                i += 2;
            } else if (ch == '"') {
                break;
            } else {
                sb.append(ch);
                i++;
            }
        }
        return sb.toString();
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
