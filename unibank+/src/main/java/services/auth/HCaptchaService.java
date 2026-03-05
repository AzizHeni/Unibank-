package services.auth;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import com.sun.net.httpserver.HttpServer;

public class HCaptchaService {

    private static final String SECRET_KEY = "ES_973947c863cd4305a604e3ecdf8033ec";
    private static final String SITE_KEY = "07486fb3-0799-4d86-822e-b2ed2795b498";
    private static final String VERIFY_URL = "https://api.hcaptcha.com/siteverify";
    private static HttpServer localServer;
    private static int localPort = 0;

    public static String getSiteKey() {
        return SITE_KEY;
    }

    /**
     * Starts a tiny local HTTP server to serve the captcha HTML.
     * hCaptcha requires a real HTTP origin (file:// is rejected).
     * Returns the URL to load in the WebView.
     */
    public static synchronized String getCaptchaUrl() {
        if (localServer == null) {
            try {
                localServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
                localPort = localServer.getAddress().getPort();
                localServer.createContext("/captcha", exchange -> {
                    String html = buildCaptchaHtml();
                    byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
                    exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
                    exchange.sendResponseHeaders(200, bytes.length);
                    exchange.getResponseBody().write(bytes);
                    exchange.getResponseBody().close();
                });
                localServer.setExecutor(null);
                localServer.start();
                System.out.println("[HCAPTCHA] Local server started on port " + localPort);
            } catch (IOException e) {
                System.err.println("[HCAPTCHA] Failed to start local server: " + e.getMessage());
                return null;
            }
        }
        return "http://127.0.0.1:" + localPort + "/captcha";
    }

    public static boolean verify(String token) {
        if (token == null || token.isEmpty()) {
            System.err.println("[HCAPTCHA] Token is null or empty");
            return false;
        }
        try {
            String params = "response=" + URLEncoder.encode(token, StandardCharsets.UTF_8)
                    + "&secret=" + URLEncoder.encode(SECRET_KEY, StandardCharsets.UTF_8);
            URL url = new URL(VERIFY_URL);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
            conn.getOutputStream().write(params.getBytes(StandardCharsets.UTF_8));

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
            System.out.println("[HCAPTCHA] API response (code " + responseCode + "): " + response);
            return response.contains("\"success\":true") || response.contains("\"success\": true");
        } catch (Exception e) {
            System.err.println("[HCAPTCHA] Verification failed: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    public static String buildCaptchaHtml() {
        return "<!DOCTYPE html><html><head><meta charset='UTF-8'>" +
                "<meta http-equiv='Content-Security-Policy' content=\"default-src * 'unsafe-inline' 'unsafe-eval'; script-src * 'unsafe-inline' 'unsafe-eval'; frame-src *;\">" +
                "<script src='https://js.hcaptcha.com/1/api.js?host=localhost' async defer></script>" +
                "<style>" +
                "body{margin:0;padding:8px 0;display:flex;justify-content:center;background:transparent;overflow:hidden;}" +
                "</style></head><body>" +
                "<div class='h-captcha' data-sitekey='" + SITE_KEY + "' data-callback='onSuccess' data-expired-callback='onExpired'></div>" +
                "<script>" +
                "function onSuccess(token){console.log('hCaptcha token received');if(window.javaBridge){window.javaBridge.onToken(token);}}" +
                "function onExpired(){console.log('hCaptcha expired');if(window.javaBridge){window.javaBridge.onToken('');}}" +
                "</script></body></html>";
    }
}
