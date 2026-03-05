package services.credit;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

public class NewsService {

    private static final String API_KEY = loadApiKey();
    private static final String HEADLINES_URL = "https://gnews.io/api/v4/top-headlines";
    private static final String SEARCH_URL = "https://gnews.io/api/v4/search";

    private static String loadApiKey() {
        try {
            java.io.File envFile = new java.io.File(".env");
            if (!envFile.exists()) envFile = new java.io.File(System.getProperty("user.dir"), ".env");
            if (envFile.exists()) {
                try (BufferedReader br = new BufferedReader(new java.io.FileReader(envFile))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        line = line.trim();
                        if (line.startsWith("GNEWS_API_KEY=")) {
                            return line.substring("GNEWS_API_KEY=".length()).trim();
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("[NewsService] Could not load API key from .env: " + e.getMessage());
        }
        return "a571e8b93e0ce61e76169192a564c8ef";
    }
    private static final long CACHE_DURATION_MS = 15 * 60 * 1000; // 15 minutes

    private static List<Article> cachedArticles = null;
    private static long lastFetchTime = 0;

    public static class Article {
        public final String title;
        public final String description;
        public final String url;
        public final String imageUrl;
        public final String sourceName;
        public final String publishedAt;

        public Article(String title, String description, String url, String imageUrl,
                       String sourceName, String publishedAt) {
            this.title = title;
            this.description = description;
            this.url = url;
            this.imageUrl = imageUrl;
            this.sourceName = sourceName;
            this.publishedAt = publishedAt;
        }
    }

    public static List<Article> getFinancialNews() throws Exception {
        if (cachedArticles != null && (System.currentTimeMillis() - lastFetchTime) < CACHE_DURATION_MS) {
            return cachedArticles;
        }

        // Use top-headlines with business topic — works reliably on free plan
        String urlStr = HEADLINES_URL + "?topic=business&lang=fr&max=10&apikey=" + API_KEY;

        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(10000);

        if (conn.getResponseCode() != 200) {
            throw new RuntimeException("GNews API returned HTTP " + conn.getResponseCode());
        }

        StringBuilder response = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
            String line;
            while ((line = br.readLine()) != null) {
                response.append(line);
            }
        }

        List<Article> articles = parseArticles(response.toString());
        cachedArticles = articles;
        lastFetchTime = System.currentTimeMillis();
        System.out.println("[NewsService] Fetched " + articles.size() + " articles from GNews API");
        return articles;
    }

    public static List<Article> searchNews(String query) throws Exception {
        if (cachedArticles != null && (System.currentTimeMillis() - lastFetchTime) < CACHE_DURATION_MS) {
            return cachedArticles;
        }

        String encoded = URLEncoder.encode(query, "UTF-8");
        String urlStr = SEARCH_URL + "?q=" + encoded + "&lang=fr&max=10&apikey=" + API_KEY;

        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(10000);

        if (conn.getResponseCode() != 200) {
            throw new RuntimeException("GNews API returned HTTP " + conn.getResponseCode());
        }

        StringBuilder response = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
            String line;
            while ((line = br.readLine()) != null) {
                response.append(line);
            }
        }

        List<Article> articles = parseArticles(response.toString());
        cachedArticles = articles;
        lastFetchTime = System.currentTimeMillis();
        System.out.println("[NewsService] Fetched " + articles.size() + " articles from GNews API");
        return articles;
    }

    private static List<Article> parseArticles(String json) {
        List<Article> articles = new ArrayList<>();
        int articlesIdx = json.indexOf("\"articles\":[");
        if (articlesIdx < 0) return articles;

        String rest = json.substring(articlesIdx + 12);
        int depth = 0;
        int start = -1;
        for (int i = 0; i < rest.length(); i++) {
            char c = rest.charAt(i);
            if (c == '{') {
                if (depth == 0) start = i;
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0 && start >= 0) {
                    String articleJson = rest.substring(start, i + 1);
                    Article article = parseSingleArticle(articleJson);
                    if (article != null) articles.add(article);
                    start = -1;
                }
            }
        }
        return articles;
    }

    private static Article parseSingleArticle(String json) {
        String title = extractJsonString(json, "title");
        String description = extractJsonString(json, "description");
        String url = extractJsonString(json, "url");
        String imageUrl = extractJsonString(json, "image");
        String publishedAt = extractJsonString(json, "publishedAt");

        String sourceName = "Inconnu";
        int srcIdx = json.indexOf("\"source\":");
        if (srcIdx >= 0) {
            String srcBlock = json.substring(srcIdx);
            sourceName = extractJsonString(srcBlock, "name");
            if (sourceName.isEmpty()) sourceName = "Inconnu";
        }

        if (title == null || title.isEmpty()) return null;

        if (publishedAt != null && publishedAt.length() >= 10) {
            publishedAt = publishedAt.substring(0, 10);
        }

        return new Article(
                title,
                description != null ? description : "",
                url != null ? url : "",
                imageUrl,
                sourceName,
                publishedAt != null ? publishedAt : ""
        );
    }

    private static String extractJsonString(String json, String key) {
        String search = "\"" + key + "\":\"";
        int idx = json.indexOf(search);
        if (idx < 0) return "";
        int start = idx + search.length();
        StringBuilder sb = new StringBuilder();
        for (int i = start; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '"' && (i == start || json.charAt(i - 1) != '\\')) break;
            sb.append(c);
        }
        return sb.toString()
                .replace("\\n", "\n")
                .replace("\\\"", "\"")
                .replace("\\/", "/")
                .replace("\\u0027", "'");
    }
}
