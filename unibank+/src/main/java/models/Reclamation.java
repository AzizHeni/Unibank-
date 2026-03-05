package models;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.json.JSONArray;
import org.json.JSONObject;

public class Reclamation {

    private int id;
    private String sujet;
    private String description;
    private String statut;
    private int idUser;
    private String dateReclamation;
    private String sentiment;

    // ===== NOUVEAUX CHAMPS POUR LES IMAGES =====
    private String imagePath;           // Chemin de l'image
    private String imageAnalyse;        // Résultats JSON de l'analyse
    private boolean imageAppropriate;   // TRUE si l'image est appropriée
    private String dateAnalyseImage;    // Date de l'analyse

    // ===== Constructeur complet avec tous les champs =====
    public Reclamation(String sujet,
                       String description,
                       String statut,
                       int idUser,
                       String dateReclamation,
                       String sentiment,
                       String imagePath,
                       String imageAnalyse,
                       boolean imageAppropriate,
                       String dateAnalyseImage) {

        this.sujet = sujet;
        this.description = description;
        this.statut = statut;
        this.idUser = idUser;
        this.dateReclamation = dateReclamation;
        this.sentiment = sentiment;
        this.imagePath = imagePath;
        this.imageAnalyse = imageAnalyse;
        this.imageAppropriate = imageAppropriate;
        this.dateAnalyseImage = dateAnalyseImage;
    }

    // ===== Constructeur pour ajout AVEC sentiment SANS image =====
    public Reclamation(String sujet,
                       String description,
                       String statut,
                       int idUser,
                       String dateReclamation,
                       String sentiment) {

        this.sujet = sujet;
        this.description = description;
        this.statut = statut;
        this.idUser = idUser;
        this.dateReclamation = dateReclamation;
        this.sentiment = sentiment;
        this.imagePath = null;
        this.imageAnalyse = null;
        this.imageAppropriate = true;
        this.dateAnalyseImage = null;
    }

    // ===== Constructeur pour ajout SANS sentiment SANS image =====
    public Reclamation(String sujet,
                       String description,
                       String statut,
                       int idUser,
                       String dateReclamation) {

        this.sujet = sujet;
        this.description = description;
        this.statut = statut;
        this.idUser = idUser;
        this.dateReclamation = dateReclamation;
        this.sentiment = null;
        this.imagePath = null;
        this.imageAnalyse = null;
        this.imageAppropriate = true;
        this.dateAnalyseImage = null;
    }

    // ===== Getters existants =====
    public int getId() { return id; }
    public String getSujet() { return sujet; }
    public String getDescription() { return description; }
    public String getStatut() { return statut; }
    public int getIdUser() { return idUser; }
    public String getDateReclamation() { return dateReclamation; }
    public String getSentiment() { return sentiment; }
    public String getDate() { return dateReclamation; }

    // ===== Setters existants =====
    public void setId(int id) { this.id = id; }
    public void setSujet(String sujet) { this.sujet = sujet; }
    public void setDescription(String description) { this.description = description; }
    public void setStatut(String statut) { this.statut = statut; }
    public void setIdUser(int idUser) { this.idUser = idUser; }
    public void setDateReclamation(String dateReclamation) { this.dateReclamation = dateReclamation; }
    public void setSentiment(String sentiment) { this.sentiment = sentiment; }

    // ===== NOUVEAUX Getters pour les images =====
    public String getImagePath() { return imagePath; }
    public String getImageAnalyse() { return imageAnalyse; }
    public boolean isImageAppropriate() { return imageAppropriate; }
    public String getDateAnalyseImage() { return dateAnalyseImage; }

    // ===== NOUVEAUX Setters pour les images =====
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }
    public void setImageAnalyse(String imageAnalyse) { this.imageAnalyse = imageAnalyse; }
    public void setImageAppropriate(boolean imageAppropriate) { this.imageAppropriate = imageAppropriate; }
    public void setDateAnalyseImage(String dateAnalyseImage) { this.dateAnalyseImage = dateAnalyseImage; }

    // ===== MÉTHODES UTILITAIRES =====

    /**
     * Vérifie si la réclamation a une image jointe
     */
    public boolean hasImage() {
        return imagePath != null && !imagePath.isEmpty();
    }

    /**
     * Récupère l'analyse de l'image sous forme d'objet JSON
     */
    public JSONObject getImageAnalyseAsJSON() {
        if (imageAnalyse == null || imageAnalyse.isEmpty()) {
            return null;
        }
        try {
            return new JSONObject(imageAnalyse);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Récupère le nom du fichier image (sans le chemin complet)
     */
    public String getImageFileName() {
        if (imagePath == null || imagePath.isEmpty()) {
            return null;
        }
        String[] parts = imagePath.split("[/\\\\]");
        return parts[parts.length - 1];
    }

    /**
     * Récupère le score de confiance de l'analyse NSFW
     */
    public double getNsfwConfidence() {
        JSONObject json = getImageAnalyseAsJSON();
        if (json != null && json.has("confidence")) {
            return json.getDouble("confidence");
        }
        return 0.0;
    }

    /**
     * Récupère le label principal de l'analyse
     */
    public String getImageAnalysisLabel() {
        JSONObject json = getImageAnalyseAsJSON();
        if (json != null && json.has("resultats")) {
            try {
                JSONArray resultats = json.getJSONArray("resultats");
                if (resultats.length() > 0) {
                    JSONObject premier = resultats.getJSONObject(0);
                    return premier.getString("label");
                }
            } catch (Exception e) {
                return "Inconnu";
            }
        }
        return "Inconnu";
    }

    /**
     * Formate l'affichage de la réclamation avec les informations d'image
     */
    public String toDisplayString() {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("📋 Réclamation #%d\n", id));
        sb.append(String.format("📌 Sujet: %s\n", sujet));
        sb.append(String.format("📊 Statut: %s\n", statut));
        sb.append(String.format("🎭 Sentiment: %s\n", sentiment != null ? sentiment : "Non analysé"));

        if (hasImage()) {
            sb.append(String.format("🖼️ Image: %s ", getImageFileName()));
            sb.append(imageAppropriate ? "✅ Appropriée" : "❌ Inappropriée");
            if (getNsfwConfidence() > 0) {
                sb.append(String.format(" (confiance: %.1f%%)", getNsfwConfidence() * 100));
            }
            sb.append("\n");
        }

        return sb.toString();
    }

    @Override
    public String toString() {
        return String.format(
                "Réclamation #%d: %s - %s [%s] %s",
                id,
                sujet,
                statut,
                sentiment != null ? sentiment : "N/A",
                hasImage() ? "🖼️" : ""
        );
    }
}