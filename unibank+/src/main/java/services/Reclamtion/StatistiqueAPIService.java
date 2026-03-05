package services.Reclamtion;

import models.Reclamation;
import java.util.List;
import java.util.Map;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class StatistiqueAPIService {

    private final ReclamationService reclamationService = new ReclamationService();

    // ================= GRAPHIQUE PAR STATUT (existant amélioré) =================
    public String genererURLBarChart() {
        List<Reclamation> list = reclamationService.getAll();

        long prioritaire = list.stream()
                .filter(r -> "PRIORITAIRE".equalsIgnoreCase(r.getStatut()))
                .count();

        long attente = list.stream()
                .filter(r -> "EN_ATTENTE".equalsIgnoreCase(r.getStatut()))
                .count();

        long normal = list.stream()
                .filter(r -> "NORMAL".equalsIgnoreCase(r.getStatut()))
                .count();

        long fermee = list.stream()
                .filter(r -> "FERMEE".equalsIgnoreCase(r.getStatut()))
                .count();

        String chartConfig = String.format(
                "{" +
                        "type:'bar'," +
                        "data:{" +
                        "labels:['PRIORITAIRE','EN ATTENTE','NORMAL','FERMEE']," +
                        "datasets:[{" +
                        "label:'Nombre de réclamations'," +
                        "backgroundColor:['#dc2626','#f59e0b','#10b981','#64748b']," +
                        "borderColor:'#ffffff'," +
                        "borderWidth:1," +
                        "data:[%d,%d,%d,%d]" +
                        "}]" +
                        "}," +
                        "options:{" +
                        "title:{" +
                        "display:true," +
                        "text:'Réclamations par statut'," +
                        "fontSize:16" +
                        "}," +
                        "legend:{display:false}," +
                        "scales:{" +
                        "yAxes:[{" +
                        "ticks:{" +
                        "beginAtZero:true," +
                        "precision:0" +
                        "}" +
                        "}]" +
                        "}" +
                        "}" +
                        "}",
                prioritaire, attente, normal, fermee
        );

        return "https://quickchart.io/chart?c=" + encodeURL(chartConfig);
    }

    // ================= GRAPHIQUE PAR SENTIMENT =================
    public String genererURLBarChartSentiment() {
        List<Reclamation> list = reclamationService.getAll();

        long positif = list.stream()
                .filter(r -> r.getSentiment() != null && "POSITIF".equalsIgnoreCase(r.getSentiment()))
                .count();

        long negatif = list.stream()
                .filter(r -> r.getSentiment() != null && "NEGATIF".equalsIgnoreCase(r.getSentiment()))
                .count();

        long neutre = list.stream()
                .filter(r -> r.getSentiment() != null && "NEUTRE".equalsIgnoreCase(r.getSentiment()))
                .count();

        String chartConfig = String.format(
                "{" +
                        "type:'pie'," +
                        "data:{" +
                        "labels:['POSITIF','NÉGATIF','NEUTRE']," +
                        "datasets:[{" +
                        "label:'Sentiment des réclamations'," +
                        "backgroundColor:['#10b981','#dc2626','#f59e0b']," +
                        "data:[%d,%d,%d]" +
                        "}]" +
                        "}," +
                        "options:{" +
                        "title:{" +
                        "display:true," +
                        "text:'Analyse des sentiments'," +
                        "fontSize:16" +
                        "}" +
                        "}" +
                        "}",
                positif, negatif, neutre
        );

        return "https://quickchart.io/chart?c=" + encodeURL(chartConfig);
    }

    // ================= GRAPHIQUE ÉVOLUTION TEMPORELLE =================
    public String genererURLGraphiqueEvolution() {
        // Récupérer les réclamations des 7 derniers jours
        List<Reclamation> list = reclamationService.getAll();

        // Créer les labels (J-6 à aujourd'hui)
        String[] labels = new String[7];
        long[] counts = new long[7];

        java.time.LocalDate today = java.time.LocalDate.now();

        for (int i = 6; i >= 0; i--) {
            java.time.LocalDate date = today.minusDays(i);
            labels[6-i] = date.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM"));

            // Compter les réclamations pour cette date
            counts[6-i] = list.stream()
                    .filter(r -> {
                        try {
                            String dateStr = r.getDateReclamation().split(" ")[0]; // Prendre seulement la date
                            return dateStr.equals(date.toString()) ||
                                    dateStr.equals(date.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd")));
                        } catch (Exception e) {
                            return false;
                        }
                    })
                    .count();
        }

        String labelsStr = String.join("','", labels);
        String dataStr = String.format("%d,%d,%d,%d,%d,%d,%d",
                counts[0], counts[1], counts[2], counts[3], counts[4], counts[5], counts[6]);

        String chartConfig = String.format(
                "{" +
                        "type:'line'," +
                        "data:{" +
                        "labels:['%s']," +
                        "datasets:[{" +
                        "label:'Nouvelles réclamations'," +
                        "backgroundColor:'#3b82f6'," +
                        "borderColor:'#3b82f6'," +
                        "data:[%s]," +
                        "fill:false," +
                        "tension:0.1" +
                        "}]" +
                        "}," +
                        "options:{" +
                        "title:{" +
                        "display:true," +
                        "text:'Évolution des réclamations (7 jours)'," +
                        "fontSize:16" +
                        "}" +
                        "}" +
                        "}",
                labelsStr, dataStr
        );

        return "https://quickchart.io/chart?c=" + encodeURL(chartConfig);
    }

    // ================= TABLEAU DE BORD COMPLET =================
    public Map<String, String> genererTousLesGraphiques() {
        return Map.of(
                "statut", genererURLBarChart(),
                "sentiment", genererURLBarChartSentiment(),
                "evolution", genererURLGraphiqueEvolution()
        );
    }

    // ================= STATISTIQUES TEXTUELLES =================
    public String genererResumeStatistiques() {
        List<Reclamation> list = reclamationService.getAll();

        long total = list.size();
        long prioritaire = list.stream().filter(r -> "PRIORITAIRE".equalsIgnoreCase(r.getStatut())).count();
        long attente = list.stream().filter(r -> "EN_ATTENTE".equalsIgnoreCase(r.getStatut())).count();
        long normal = list.stream().filter(r -> "NORMAL".equalsIgnoreCase(r.getStatut())).count();
        long fermee = list.stream().filter(r -> "FERMEE".equalsIgnoreCase(r.getStatut())).count();

        long positif = list.stream().filter(r -> "POSITIF".equalsIgnoreCase(r.getSentiment())).count();
        long negatif = list.stream().filter(r -> "NEGATIF".equalsIgnoreCase(r.getSentiment())).count();

        double pourcentagePrioritaire = total > 0 ? (prioritaire * 100.0 / total) : 0;
        double pourcentageNegatif = total > 0 ? (negatif * 100.0 / total) : 0;

        return String.format(
                "📊 RÉSUMÉ STATISTIQUE\n" +
                        "━━━━━━━━━━━━━━━━━━━\n" +
                        "Total réclamations : %d\n\n" +
                        "📌 PAR STATUT :\n" +
                        "• Prioritaires : %d (%.1f%%)\n" +
                        "• En attente : %d\n" +
                        "• Normales : %d\n" +
                        "• Fermées : %d\n\n" +
                        "😊 PAR SENTIMENT :\n" +
                        "• Positifs : %d\n" +
                        "• Négatifs : %d (%.1f%%)\n" +
                        "• Neutres : %d\n",
                total,
                prioritaire, pourcentagePrioritaire,
                attente,
                normal,
                fermee,
                positif,
                negatif, pourcentageNegatif,
                total - (positif + negatif)
        );
    }

    // ================= ENCODAGE URL =================
    private String encodeURL(String url) {
        try {
            return URLEncoder.encode(url, StandardCharsets.UTF_8.toString())
                    .replace("+", "%20")
                    .replace("%3A", ":")
                    .replace("%2C", ",")
                    .replace("%7B", "{")
                    .replace("%7D", "}")
                    .replace("%5B", "[")
                    .replace("%5D", "]")
                    .replace("%22", "'");
        } catch (Exception e) {
            System.out.println("❌ Erreur encodage URL: " + e.getMessage());
            return url;
        }
    }

    // ================= STATISTIQUES AVANCÉES =================
    public Map<String, Object> getStatistiquesAvancees() {
        List<Reclamation> list = reclamationService.getAll();

        Map<String, Object> stats = new java.util.HashMap<>();

        // Temps moyen de résolution (si vous avez une date de résolution)
        // À implémenter si vous avez ce champ

        // Réclamations par utilisateur
        Map<Integer, Long> parUser = list.stream()
                .collect(java.util.stream.Collectors.groupingBy(
                        Reclamation::getIdUser,
                        java.util.stream.Collectors.counting()
                ));
        stats.put("parUser", parUser);

        // Utilisateur le plus actif
        if (!parUser.isEmpty()) {
            Map.Entry<Integer, Long> maxUser = parUser.entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .orElse(null);
            stats.put("userPlusActif", maxUser);
        }

        // Tendance des sentiments
        Map<String, Long> sentimentTendance = list.stream()
                .filter(r -> r.getSentiment() != null)
                .collect(java.util.stream.Collectors.groupingBy(
                        Reclamation::getSentiment,
                        java.util.stream.Collectors.counting()
                ));
        stats.put("sentimentTendance", sentimentTendance);

        return stats;
    }
}