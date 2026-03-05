package services.Reclamtion;

import org.vosk.Model;
import org.vosk.Recognizer;

import javax.sound.sampled.*;
import java.nio.charset.StandardCharsets;

public class VoiceToText {

    private Model model;
    private Recognizer recognizer;
    private TargetDataLine microphone;
    private boolean isRecording = false;
    private Thread recordingThread;
    private StringBuilder fullResult = new StringBuilder();

    public VoiceToText() throws Exception {
        System.out.println("=== DÉMARRAGE INITIALISATION VOSK ===");
        System.out.println("📁 Chargement du modèle depuis: C:/vosk-model-fr");

        model = new Model("C:/vosk-model-fr");
        System.out.println("✅ Modèle chargé");

        // Essayer différents formats audio
        microphone = openMicrophone();

        if (microphone == null) {
            throw new Exception("Impossible d'ouvrir le microphone avec un format compatible");
        }

        System.out.println("✅ Microphone ouvert avec succès");

        recognizer = new Recognizer(model, 16000);
        System.out.println("✅ Recognizer initialisé");
        System.out.println("=== INITIALISATION TERMINÉE ===\n");
    }

    private TargetDataLine openMicrophone() {
        // Liste des formats à essayer (du plus spécifique au plus générique)
        AudioFormat[] formatsToTry = {
                // Format standard Vosk
                new AudioFormat(16000, 16, 1, true, false),
                // Autres formats courants
                new AudioFormat(16000, 8, 1, true, false),
                new AudioFormat(16000, 16, 1, true, true),
                new AudioFormat(16000, 8, 1, true, true),
                new AudioFormat(22050, 16, 1, true, false),
                new AudioFormat(44100, 16, 1, true, false),
                new AudioFormat(8000, 16, 1, true, false)
        };

        // Obtenir toutes les lignes de microphone disponibles
        Mixer.Info[] mixerInfos = AudioSystem.getMixerInfo();
        System.out.println("🎤 Microphones disponibles:");

        for (Mixer.Info mixerInfo : mixerInfos) {
            Mixer mixer = AudioSystem.getMixer(mixerInfo);
            Line.Info[] targetLines = mixer.getTargetLineInfo();

            for (Line.Info lineInfo : targetLines) {
                if (lineInfo instanceof DataLine.Info) {
                    DataLine.Info dataLineInfo = (DataLine.Info) lineInfo;
                    System.out.println("  - " + mixerInfo.getName());

                    // Essayer chaque format
                    for (AudioFormat format : formatsToTry) {
                        if (AudioSystem.isLineSupported(new DataLine.Info(TargetDataLine.class, format))) {
                            try {
                                System.out.println("    ✅ Format supporté: " + format);
                                TargetDataLine line = (TargetDataLine) mixer.getLine(dataLineInfo);
                                line.open(format);
                                System.out.println("    ✅ Ligne ouverte avec format: " + format);
                                return line;
                            } catch (Exception e) {
                                System.out.println("    ❌ Format échoué: " + format);
                            }
                        }
                    }
                }
            }
        }

        // Dernière tentative : laisser le système choisir le meilleur format
        try {
            System.out.println("🔄 Tentative avec format par défaut...");
            DataLine.Info defaultInfo = new DataLine.Info(TargetDataLine.class, null);
            TargetDataLine defaultLine = (TargetDataLine) AudioSystem.getLine(defaultInfo);

            // Essayer d'ouvrir avec le format supporté par défaut
            AudioFormat defaultFormat = getDefaultFormat();
            if (defaultFormat != null) {
                defaultLine.open(defaultFormat);
                System.out.println("✅ Microphone ouvert avec format par défaut: " + defaultFormat);
                return defaultLine;
            }
        } catch (Exception e) {
            System.out.println("❌ Échec format par défaut: " + e.getMessage());
        }

        return null;
    }

    private AudioFormat getDefaultFormat() {
        // Obtenir le format par défaut du microphone
        Mixer.Info[] mixerInfos = AudioSystem.getMixerInfo();
        for (Mixer.Info mixerInfo : mixerInfos) {
            Mixer mixer = AudioSystem.getMixer(mixerInfo);
            Line.Info[] targetLines = mixer.getTargetLineInfo();

            for (Line.Info lineInfo : targetLines) {
                if (lineInfo instanceof DataLine.Info) {
                    DataLine.Info dataLineInfo = (DataLine.Info) lineInfo;
                    AudioFormat[] formats = dataLineInfo.getFormats();
                    if (formats.length > 0) {
                        return formats[0];
                    }
                }
            }
        }
        return null;
    }

    public void startRecording() {
        if (isRecording) {
            System.out.println("⚠️ Déjà en enregistrement");
            return;
        }

        if (microphone == null) {
            System.out.println("❌ Microphone non initialisé");
            return;
        }

        isRecording = true;
        microphone.start();
        fullResult.setLength(0);

        System.out.println("\n🎤=== ENREGISTREMENT DÉMARRÉ ===🎤");
        System.out.println("Parlez maintenant...");

        recordingThread = new Thread(() -> {
            byte[] buffer = new byte[4096];
            int bytesRead;

            try {
                while (isRecording) {
                    bytesRead = microphone.read(buffer, 0, buffer.length);
                    if (bytesRead > 0) {
                        if (recognizer.acceptWaveForm(buffer, bytesRead)) {
                            // Résultat final d'un segment
                            String result = recognizer.getResult();
                            System.out.println("🔍 RAW JSON final: " + result);

                            String text = extractText(result);
                            if (!text.isEmpty()) {
                                fullResult.append(text).append(" ");
                                System.out.println("📝 Texte extrait final: \"" + text + "\"");
                            } else {
                                System.out.println("⚠️ Aucun texte extrait du JSON final");
                            }
                        } else {
                            // Résultat partiel
                            String partial = recognizer.getPartialResult();
                            String partialText = extractPartial(partial);
                            if (!partialText.isEmpty()) {
                                System.out.println("⏳ Partiel: \"" + partialText + "\"");
                            }
                        }
                    }
                }
            } catch (Exception e) {
                System.err.println("❌ Erreur thread enregistrement: " + e.getMessage());
                e.printStackTrace();
            }
        });

        recordingThread.setDaemon(true);
        recordingThread.start();
    }

    public String stopRecording() {
        if (!isRecording) {
            System.out.println("⚠️ Pas d'enregistrement en cours");
            return "";
        }

        System.out.println("\n🛑=== ARRÊT ENREGISTREMENT ===🛑");
        isRecording = false;

        try {
            if (recordingThread != null) {
                recordingThread.join(2000);
            }

            // Obtenir le résultat final global
            String finalResultJson = recognizer.getFinalResult();
            System.out.println("🔍 JSON FINAL GLOBAL: " + finalResultJson);

            String finalText = extractText(finalResultJson);
            if (!finalText.isEmpty()) {
                fullResult.append(finalText);
                System.out.println("📝 Texte final global: \"" + finalText + "\"");
            }

            String transcribedText = fullResult.toString().trim();

            // Nettoyer les caractères spéciaux
            transcribedText = transcribedText.replaceAll("[^\\p{Print}\\p{IsAlphabetic}\\p{Space}]", "");

            // CORRECTIONS D'ENCODAGE
            transcribedText = fixEncoding(transcribedText);
            transcribedText = fixFrenchDisplay(transcribedText);

            System.out.println("\n✅=== RÉSULTAT FINAL ===");
            System.out.println("📋 Texte brut: \"" + transcribedText + "\"");
            System.out.println("📊 Longueur: " + transcribedText.length() + " caractères");

            if (transcribedText.isEmpty()) {
                System.out.println("⚠️ ATTENTION: Aucun texte reconnu!");
                System.out.println("   Causes possibles:");
                System.out.println("   - Microphone ne fonctionne pas");
                System.out.println("   - Aucune parole détectée");
                System.out.println("   - Modèle Vosk non adapté");
                System.out.println("   - Problème d'encodage");
            }

            return transcribedText;

        } catch (Exception e) {
            System.err.println("❌ Erreur arrêt: " + e.getMessage());
            e.printStackTrace();
            return "Erreur: " + e.getMessage();
        }
    }

    /**
     * Corrige les problèmes d'encodage UTF-8 vs ISO-8859-1
     */
    private String fixEncoding(String text) {
        if (text == null || text.isEmpty()) return text;

        try {
            // Méthode 1: Conversion directe des bytes
            byte[] bytes = text.getBytes(StandardCharsets.ISO_8859_1);
            return new String(bytes, StandardCharsets.UTF_8);
        } catch (Exception e) {
            return text;
        }
    }

    /**
     * Corrige spécifiquement les caractères français pour l'affichage console
     */
    private String fixFrenchDisplay(String text) {
        if (text == null || text.isEmpty()) return text;

        String[][] replacements = {
                // Problèmes d'affichage console
                {"?", "ç"},
                {"Ã©", "é"},
                {"Ã¨", "è"},
                {"Ãª", "ê"},
                {"Ã«", "ë"},
                {"Ã ", "à"},
                {"Ã¢", "â"},
                {"Ã¤", "ä"},
                {"Ã§", "ç"},
                {"Ã®", "î"},
                {"Ã¯", "ï"},
                {"Ã´", "ô"},
                {"Ã¶", "ö"},
                {"Ã¹", "ù"},
                {"Ã»", "û"},
                {"Ã¼", "ü"},
                {"Å“", "œ"},
                // Majuscules
                {"Ã‰", "É"},
                {"Ãˆ", "È"},
                {"ÃŠ", "Ê"},
                {"Ã‹", "Ë"},
                {"Ã€", "À"},
                {"Ã‚", "Â"},
                {"Ã„", "Ä"},
                {"Ã‡", "Ç"},
                {"ÃŽ", "Î"},
                {"Ã", "Ï"},
                {"Ã”", "Ô"},
                {"Ã–", "Ö"},
                {"Ã™", "Ù"},
                {"Ã›", "Û"},
                {"Ãœ", "Ü"}
        };

        String result = text;
        for (String[] replacement : replacements) {
            result = result.replace(replacement[0], replacement[1]);
        }

        return result;
    }

    private String extractText(String json) {
        try {
            // Nettoyer le JSON des caractères de contrôle
            json = json.replaceAll("[\\x00-\\x1F\\x7F]", "");

            // Format standard: {"text": "bonjour comment ça va"}
            if (json.contains("\"text\"")) {
                int startIndex = json.indexOf("\"text\":\"") + 8;
                if (startIndex > 8) {
                    int endIndex = json.indexOf("\"", startIndex);
                    if (endIndex > startIndex) {
                        String extracted = json.substring(startIndex, endIndex);
                        // Décoder les caractères Unicode
                        extracted = decodeUnicode(extracted);
                        return extracted.trim();
                    }
                }
            }

            // Fallback: chercher entre guillemets après "text:"
            if (json.contains("text")) {
                String[] parts = json.split(":");
                for (int i = 0; i < parts.length; i++) {
                    if (parts[i].contains("text")) {
                        if (i + 1 < parts.length) {
                            String textPart = parts[i + 1];
                            textPart = textPart.replaceAll("[{}\"]", "");
                            textPart = decodeUnicode(textPart);
                            return textPart.trim();
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("❌ Erreur extraction texte: " + e.getMessage());
        }
        return "";
    }

    private String extractPartial(String json) {
        try {
            json = json.replaceAll("[\\x00-\\x1F\\x7F]", "");

            if (json.contains("\"partial\"")) {
                int startIndex = json.indexOf("\"partial\":\"") + 11;
                if (startIndex > 11) {
                    int endIndex = json.indexOf("\"", startIndex);
                    if (endIndex > startIndex) {
                        String extracted = json.substring(startIndex, endIndex);
                        extracted = decodeUnicode(extracted);
                        return extracted.trim();
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("❌ Erreur extraction partiel: " + e.getMessage());
        }
        return "";
    }

    private String decodeUnicode(String text) {
        try {
            // Convertir les séquences Unicode comme \u00e9 en é
            StringBuilder result = new StringBuilder();
            int i = 0;
            while (i < text.length()) {
                if (text.charAt(i) == '\\' && i + 5 < text.length() && text.charAt(i + 1) == 'u') {
                    String hex = text.substring(i + 2, i + 6);
                    try {
                        int code = Integer.parseInt(hex, 16);
                        result.append((char) code);
                        i += 6;
                    } catch (NumberFormatException e) {
                        result.append(text.charAt(i));
                        i++;
                    }
                } else {
                    result.append(text.charAt(i));
                    i++;
                }
            }
            return result.toString();
        } catch (Exception e) {
            return text;
        }
    }

    public void close() {
        System.out.println("\n🧹 Nettoyage des ressources...");
        try {
            if (microphone != null) {
                microphone.stop();
                microphone.close();
                System.out.println("✅ Microphone fermé");
            }
            if (recognizer != null) {
                recognizer.close();
                System.out.println("✅ Recognizer fermé");
            }
            if (model != null) {
                model.close();
                System.out.println("✅ Modèle fermé");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public boolean isRecording() {
        return isRecording;
    }
}