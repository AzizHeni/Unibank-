package utils;


import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.itextpdf.io.font.constants.StandardFonts;
import models.Credit;
import models.TypeContrat;

import java.io.File;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class ContractPDFGenerator {

    private static final DeviceRgb PRIMARY_COLOR = new DeviceRgb(34, 89, 214);
    private static final DeviceRgb DARK_TEXT = new DeviceRgb(30, 41, 59);
    private static final DeviceRgb GRAY_TEXT = new DeviceRgb(100, 116, 139);
    private static final DeviceRgb LIGHT_BG = new DeviceRgb(241, 245, 249);
    private static final DeviceRgb WHITE = new DeviceRgb(255, 255, 255);
    private static final DeviceRgb TABLE_HEADER_BG = new DeviceRgb(34, 89, 214);

    private static final String SUPABASE_URL = "https://hzrukulcbqlxrmdzgyiu.supabase.co";
    private static final String SUPABASE_ANON_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Imh6cnVrdWxjYnFseHJtZHpneWl1Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3NzA5MTI4NjUsImV4cCI6MjA4NjQ4ODg2NX0.ex-ENGuCn9hOL7gs91QrnH_dohjQJzTOTZ54BGiPyhk";
    private static final String BUCKET_NAME = "unibank+";
    private static final HttpClient httpClient = HttpClient.newHttpClient();

    public static String generateContract(Credit credit) {
        File tempFile = null;
        try {
            tempFile = File.createTempFile("Contrat_Credit_" + credit.getIdCredit() + "_", ".pdf");
            String filePath = tempFile.getAbsolutePath();

            PdfWriter writer = new PdfWriter(filePath);
            PdfDocument pdf = new PdfDocument(writer);
            Document document = new Document(pdf, PageSize.A4);
            document.setMargins(40, 50, 40, 50);

            PdfFont boldFont = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
            PdfFont regularFont = PdfFontFactory.createFont(StandardFonts.HELVETICA);
            PdfFont italicFont = PdfFontFactory.createFont(StandardFonts.HELVETICA_OBLIQUE);

            addHeader(document, boldFont, regularFont);

            document.add(new Paragraph("CONTRAT DE CREDIT BANCAIRE")
                    .setFont(boldFont).setFontSize(20)
                    .setFontColor(PRIMARY_COLOR)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginTop(20).setMarginBottom(5));

            document.add(new Paragraph("N° " + String.format("CRD-%06d", credit.getIdCredit()))
                    .setFont(regularFont).setFontSize(12)
                    .setFontColor(GRAY_TEXT)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginBottom(20));

            DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd MMMM yyyy 'a' HH:mm", Locale.FRENCH);
            String dateStr = credit.getDateTraitement() != null ?
                    credit.getDateTraitement().format(dateFormatter) :
                    LocalDateTime.now().format(dateFormatter);
            document.add(new Paragraph("Date d'emission: " + dateStr)
                    .setFont(regularFont).setFontSize(10)
                    .setFontColor(GRAY_TEXT)
                    .setTextAlignment(TextAlignment.RIGHT)
                    .setMarginBottom(15));

            addPartiesSection(document, credit, boldFont, regularFont);

            addArticle(document, boldFont, regularFont, "Article 1 - Objet du contrat",
                    "Le present contrat a pour objet de definir les conditions dans lesquelles UniBank+ " +
                    "accorde un credit au Client designe ci-dessus, conformement a la reglementation bancaire en vigueur en Tunisie.");

            document.add(new Paragraph("Article 2 - Conditions du Credit")
                    .setFont(boldFont).setFontSize(13)
                    .setFontColor(PRIMARY_COLOR)
                    .setMarginTop(15).setMarginBottom(10));

            addCreditDetailsTable(document, credit, boldFont, regularFont);

            if (credit.getMotifDemande() != null && !credit.getMotifDemande().isEmpty()) {
                addArticle(document, boldFont, regularFont, "Article 3 - Motif de la demande",
                        credit.getMotifDemande());
            }

            TypeContrat typeContrat = credit.getTypeContrat();
            if (typeContrat != null) {
                String modeDesc = switch (typeContrat) {
                    case PRELEVEMENT_AUTOMATIQUE ->
                            "Le remboursement s'effectue par prelevement automatique sur le compte bancaire " +
                            "de l'emprunteur le 5 de chaque mois. L'emprunteur s'engage a maintenir un solde " +
                            "suffisant sur son compte pour couvrir le montant de la mensualite. En cas de solde " +
                            "insuffisant, des frais de rejet de prelevement seront appliques.";
                    case PAIEMENT_MENSUEL ->
                            "Le remboursement s'effectue par versement direct ou cheque au guichet de la banque. " +
                            "L'emprunteur dispose d'un delai jusqu'au 10 de chaque mois pour effectuer son paiement. " +
                            "Les paiements par cheque doivent etre libelles a l'ordre de UniBank+ S.A. " +
                            "Un recu sera delivre pour chaque paiement effectue.";
                    case PAIEMENT_DIFFERE ->
                            "L'emprunteur beneficie d'un delai de grace avant le premier remboursement. " +
                            "Pendant cette periode, seuls les interets sont exigibles. Le remboursement " +
                            "du capital debute a la date de debut de paiement convenue dans le present contrat. " +
                            "Ce mode de paiement entraine une majoration du taux d'interet de " +
                            String.format("%.2f%%", typeContrat.getMajorationTaux()) + ".";
                };
                addArticle(document, boldFont, regularFont, "Article 4 - Mode de paiement", modeDesc);

                String penaliteDesc = "En cas de retard de paiement, des penalites de " +
                        String.format("%.1f%%", typeContrat.getPenaliteRetard()) +
                        " par mois de retard seront appliquees sur les montants impayes. " +
                        "La banque se reserve le droit d'exiger le remboursement anticipe " +
                        "de la totalite du credit en cas de defaut de paiement de trois mensualites consecutives.";
                addArticle(document, boldFont, regularFont, "Article 5 - Penalites de retard", penaliteDesc);
            } else {
                addArticle(document, boldFont, regularFont, "Article 4 - Penalites de retard",
                        "En cas de retard de paiement, des penalites de 1.5% par mois de retard seront appliquees " +
                        "sur les montants impayes. La banque se reserve le droit d'exiger le remboursement anticipe " +
                        "de la totalite du credit en cas de defaut de paiement de trois mensualites consecutives.");
            }

            document.add(new Paragraph(typeContrat != null ? "Article 6 - Tableau d'amortissement (extrait)" : "Article 5 - Tableau d'amortissement (extrait)")
                    .setFont(boldFont).setFontSize(13)
                    .setFontColor(PRIMARY_COLOR)
                    .setMarginTop(15).setMarginBottom(10));

            addAmortizationTable(document, credit, boldFont, regularFont);

            int nextArticle = credit.getTypeContrat() != null ? 7 : 6;

            addArticle(document, boldFont, regularFont, "Article " + nextArticle + " - Obligations de l'emprunteur",
                    "L'emprunteur s'engage a:\n" +
                    "- Rembourser les mensualites aux dates convenues\n" +
                    "- Informer la banque de tout changement de situation financiere\n" +
                    "- Ne pas affecter le montant du credit a des fins autres que celles declarees\n" +
                    "- Maintenir un compte actif chez UniBank+ pendant toute la duree du credit");

            addArticle(document, boldFont, regularFont, "Article " + (nextArticle + 1) + " - Remboursement anticipe",
                    "L'emprunteur peut proceder au remboursement anticipe, total ou partiel, du credit " +
                    "a tout moment, sous reserve d'un preavis de 30 jours. Des frais de remboursement anticipe " +
                    "de 2% du capital restant du peuvent etre appliques.");

            addSignaturesSection(document, credit, boldFont, regularFont, italicFont);

            addFooter(document, regularFont, italicFont);

            document.close();

            String fileName = "Contrat_Credit_" + credit.getIdCredit() + "_" +
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".pdf";

            String uploadPath = "contracts/" + fileName;
            String encodedPath = uploadPath.replace(" ", "%20");
            String uploadUrl = SUPABASE_URL + "/storage/v1/object/" + BUCKET_NAME + "/" + encodedPath;

            byte[] fileBytes = Files.readAllBytes(tempFile.toPath());

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(uploadUrl))
                    .header("Authorization", "Bearer " + SUPABASE_ANON_KEY)
                    .header("apikey", SUPABASE_ANON_KEY)
                    .header("Content-Type", "application/pdf")
                    .header("x-upsert", "true")
                    .POST(HttpRequest.BodyPublishers.ofByteArray(fileBytes))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                System.err.println("[PDF ERROR] Supabase upload failed: " + response.statusCode() + " - " + response.body());
                return null;
            }

            String publicUrl = SUPABASE_URL + "/storage/v1/object/public/" + BUCKET_NAME + "/" + encodedPath;
            System.out.println("[PDF] Contract uploaded to Supabase: " + publicUrl);
            return publicUrl;

        } catch (Exception e) {
            System.err.println("[PDF ERROR] Failed to generate/upload contract: " + e.getMessage());
            e.printStackTrace();
            return null;
        } finally {
            if (tempFile != null && tempFile.exists()) {
                tempFile.delete();
            }
        }
    }

    private static void addHeader(Document document, PdfFont boldFont, PdfFont regularFont) {
        Table headerTable = new Table(UnitValue.createPercentArray(new float[]{1, 1}))
                .useAllAvailableWidth();

        Cell leftCell = new Cell().setBorder(Border.NO_BORDER);
        leftCell.add(new Paragraph("UniBank+")
                .setFont(boldFont).setFontSize(24)
                .setFontColor(PRIMARY_COLOR));
        leftCell.add(new Paragraph("Votre partenaire bancaire de confiance")
                .setFont(regularFont).setFontSize(9)
                .setFontColor(GRAY_TEXT));

        Cell rightCell = new Cell().setBorder(Border.NO_BORDER)
                .setTextAlignment(TextAlignment.RIGHT);
        rightCell.add(new Paragraph("UniBank+ S.A.")
                .setFont(boldFont).setFontSize(10)
                .setFontColor(DARK_TEXT));
        rightCell.add(new Paragraph("Siege social: Tunis, Tunisie")
                .setFont(regularFont).setFontSize(9)
                .setFontColor(GRAY_TEXT));
        rightCell.add(new Paragraph("Tel: +216 71 000 000")
                .setFont(regularFont).setFontSize(9)
                .setFontColor(GRAY_TEXT));
        rightCell.add(new Paragraph("contact@unibank.tn")
                .setFont(regularFont).setFontSize(9)
                .setFontColor(GRAY_TEXT));

        headerTable.addCell(leftCell);
        headerTable.addCell(rightCell);
        document.add(headerTable);

        Table divider = new Table(1).useAllAvailableWidth();
        Cell dividerCell = new Cell().setBorder(Border.NO_BORDER)
                .setBorderBottom(new SolidBorder(PRIMARY_COLOR, 2))
                .setHeight(5);
        divider.addCell(dividerCell);
        document.add(divider);
    }

    private static void addPartiesSection(Document document, Credit credit, PdfFont boldFont, PdfFont regularFont) {
        document.add(new Paragraph("Entre les parties:")
                .setFont(boldFont).setFontSize(13)
                .setFontColor(PRIMARY_COLOR)
                .setMarginTop(10).setMarginBottom(10));

        Table partiesTable = new Table(UnitValue.createPercentArray(new float[]{1, 1}))
                .useAllAvailableWidth()
                .setMarginBottom(15);

        Cell bankCell = new Cell()
                .setBackgroundColor(LIGHT_BG)
                .setBorder(new SolidBorder(new DeviceRgb(226, 232, 240), 1))
                .setPadding(15);
        bankCell.add(new Paragraph("LA BANQUE").setFont(boldFont).setFontSize(11).setFontColor(PRIMARY_COLOR));
        bankCell.add(new Paragraph("UniBank+ S.A.").setFont(boldFont).setFontSize(10).setFontColor(DARK_TEXT));
        bankCell.add(new Paragraph("Representee par la Direction Generale").setFont(regularFont).setFontSize(9).setFontColor(GRAY_TEXT));
        bankCell.add(new Paragraph("Siege: Tunis, Tunisie").setFont(regularFont).setFontSize(9).setFontColor(GRAY_TEXT));

        Cell clientCell = new Cell()
                .setBackgroundColor(LIGHT_BG)
                .setBorder(new SolidBorder(new DeviceRgb(226, 232, 240), 1))
                .setPadding(15);
        clientCell.add(new Paragraph("L'EMPRUNTEUR").setFont(boldFont).setFontSize(11).setFontColor(PRIMARY_COLOR));
        clientCell.add(new Paragraph(credit.getClientFullName()).setFont(boldFont).setFontSize(10).setFontColor(DARK_TEXT));
        if (credit.getClientCin() != null) {
            clientCell.add(new Paragraph("CIN: " + credit.getClientCin()).setFont(regularFont).setFontSize(9).setFontColor(GRAY_TEXT));
        }
        if (credit.getClientEmail() != null) {
            clientCell.add(new Paragraph("Email: " + credit.getClientEmail()).setFont(regularFont).setFontSize(9).setFontColor(GRAY_TEXT));
        }

        partiesTable.addCell(bankCell);
        partiesTable.addCell(clientCell);
        document.add(partiesTable);
    }

    private static void addArticle(Document document, PdfFont boldFont, PdfFont regularFont, String title, String content) {
        document.add(new Paragraph(title)
                .setFont(boldFont).setFontSize(13)
                .setFontColor(PRIMARY_COLOR)
                .setMarginTop(15).setMarginBottom(5));
        document.add(new Paragraph(content)
                .setFont(regularFont).setFontSize(10)
                .setFontColor(DARK_TEXT)
                .setMultipliedLeading(1.4f)
                .setMarginBottom(5));
    }

    private static void addCreditDetailsTable(Document document, Credit credit, PdfFont boldFont, PdfFont regularFont) {
        Table table = new Table(UnitValue.createPercentArray(new float[]{1, 1}))
                .useAllAvailableWidth()
                .setMarginBottom(15);

        addDetailRow(table, "Montant du credit", String.format("%,.2f DT", credit.getMontant()), boldFont, regularFont);
        addDetailRow(table, "Taux d'interet annuel", String.format("%.2f %%", credit.getTauxEffectif()), boldFont, regularFont);
        if (credit.getTypeContrat() != null && credit.getTypeContrat().getMajorationTaux() > 0) {
            addDetailRow(table, "Taux de base", String.format("%.2f %%", credit.getTauxInteret()), boldFont, regularFont);
            addDetailRow(table, "Majoration contrat", String.format("+%.2f %%", credit.getTypeContrat().getMajorationTaux()), boldFont, regularFont);
        }
        addDetailRow(table, "Duree", credit.getDureeEnMois() + " mois (" + credit.getDureeEnAnnees() + " ans)", boldFont, regularFont);
        addDetailRow(table, "Mensualite", String.format("%,.2f DT", credit.getMensualite()), boldFont, regularFont);
        addDetailRow(table, "Montant total a rembourser", String.format("%,.2f DT", credit.getMontantTotal()), boldFont, regularFont);
        addDetailRow(table, "Cout total du credit", String.format("%,.2f DT", credit.getCoutCredit()), boldFont, regularFont);
        addDetailRow(table, "Salaire mensuel declare", String.format("%,.2f DT", credit.getSalaireMensuel()), boldFont, regularFont);
        if (credit.getTypeContrat() != null) {
            addDetailRow(table, "Type de contrat", credit.getTypeContrat().getDisplayName(), boldFont, regularFont);
        }
        if (credit.getDatePrise() != null) {
            addDetailRow(table, "Date de prise du credit", credit.getDatePrise().toString(), boldFont, regularFont);
        }
        if (credit.getDateDebutPaiement() != null) {
            addDetailRow(table, "Date de debut de paiement", credit.getDateDebutPaiement().toString(), boldFont, regularFont);
        }

        document.add(table);
    }

    private static void addDetailRow(Table table, String label, String value, PdfFont boldFont, PdfFont regularFont) {
        Cell labelCell = new Cell()
                .setBorder(new SolidBorder(new DeviceRgb(226, 232, 240), 0.5f))
                .setBackgroundColor(LIGHT_BG)
                .setPadding(8);
        labelCell.add(new Paragraph(label).setFont(regularFont).setFontSize(10).setFontColor(GRAY_TEXT));

        Cell valueCell = new Cell()
                .setBorder(new SolidBorder(new DeviceRgb(226, 232, 240), 0.5f))
                .setPadding(8);
        valueCell.add(new Paragraph(value).setFont(boldFont).setFontSize(10).setFontColor(DARK_TEXT));

        table.addCell(labelCell);
        table.addCell(valueCell);
    }

    private static void addAmortizationTable(Document document, Credit credit, PdfFont boldFont, PdfFont regularFont) {
        Table table = new Table(UnitValue.createPercentArray(new float[]{1, 1.5f, 1.5f, 1.5f, 1.5f}))
                .useAllAvailableWidth()
                .setMarginBottom(15);

        String[] headers = {"Mois", "Mensualite", "Capital", "Interets", "Capital restant"};
        for (String header : headers) {
            Cell cell = new Cell()
                    .setBackgroundColor(TABLE_HEADER_BG)
                    .setPadding(8)
                    .setBorder(Border.NO_BORDER);
            cell.add(new Paragraph(header).setFont(boldFont).setFontSize(9).setFontColor(WHITE));
            table.addHeaderCell(cell);
        }

        double capitalRestant = credit.getMontant();
        double tauxMensuel = credit.getTauxInteret() / 100.0 / 12.0;
        int maxRows = Math.min(credit.getDureeEnMois(), 12);

        for (int i = 1; i <= maxRows; i++) {
            double interets = capitalRestant * tauxMensuel;
            double capital = credit.getMensualite() - interets;
            capitalRestant -= capital;
            if (capitalRestant < 0) capitalRestant = 0;

            DeviceRgb rowBg = (i % 2 == 0) ? LIGHT_BG : WHITE;

            addAmortCell(table, String.valueOf(i), regularFont, rowBg);
            addAmortCell(table, String.format("%,.2f DT", credit.getMensualite()), regularFont, rowBg);
            addAmortCell(table, String.format("%,.2f DT", capital), regularFont, rowBg);
            addAmortCell(table, String.format("%,.2f DT", interets), regularFont, rowBg);
            addAmortCell(table, String.format("%,.2f DT", capitalRestant), regularFont, rowBg);
        }

        if (credit.getDureeEnMois() > 12) {
            Cell dotsCell = new Cell(1, 5)
                    .setBorder(new SolidBorder(new DeviceRgb(226, 232, 240), 0.5f))
                    .setPadding(8)
                    .setTextAlignment(TextAlignment.CENTER);
            dotsCell.add(new Paragraph("... " + (credit.getDureeEnMois() - 12) + " mensualites restantes ...")
                    .setFont(regularFont).setFontSize(9).setFontColor(GRAY_TEXT));
            table.addCell(dotsCell);
        }

        document.add(table);
    }

    private static void addAmortCell(Table table, String text, PdfFont font, DeviceRgb bgColor) {
        Cell cell = new Cell()
                .setBackgroundColor(bgColor)
                .setBorder(new SolidBorder(new DeviceRgb(226, 232, 240), 0.5f))
                .setPadding(6);
        cell.add(new Paragraph(text).setFont(font).setFontSize(9).setFontColor(DARK_TEXT));
        table.addCell(cell);
    }

    private static void addSignaturesSection(Document document, Credit credit, PdfFont boldFont, PdfFont regularFont, PdfFont italicFont) {
        document.add(new Paragraph("\n"));

        document.add(new Paragraph("Fait en deux exemplaires originaux a Tunis, le " +
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")))
                .setFont(regularFont).setFontSize(10)
                .setFontColor(DARK_TEXT)
                .setMarginBottom(20));

        Table sigTable = new Table(UnitValue.createPercentArray(new float[]{1, 1}))
                .useAllAvailableWidth();

        Cell bankSig = new Cell().setBorder(Border.NO_BORDER).setPadding(20);
        bankSig.add(new Paragraph("Pour UniBank+ S.A.").setFont(boldFont).setFontSize(11).setFontColor(DARK_TEXT));
        bankSig.add(new Paragraph("Le Directeur General").setFont(regularFont).setFontSize(9).setFontColor(GRAY_TEXT));
        bankSig.add(new Paragraph("\n\n").setFont(regularFont).setFontSize(10));
        bankSig.add(new Paragraph("_________________________").setFont(regularFont).setFontSize(10).setFontColor(GRAY_TEXT));
        bankSig.add(new Paragraph("Signature et cachet").setFont(italicFont).setFontSize(8).setFontColor(GRAY_TEXT));

        Cell clientSig = new Cell().setBorder(Border.NO_BORDER).setPadding(20)
                .setTextAlignment(TextAlignment.RIGHT);
        clientSig.add(new Paragraph("L'Emprunteur").setFont(boldFont).setFontSize(11).setFontColor(DARK_TEXT));
        clientSig.add(new Paragraph(credit.getClientFullName()).setFont(regularFont).setFontSize(9).setFontColor(GRAY_TEXT));
        clientSig.add(new Paragraph("\n\n").setFont(regularFont).setFontSize(10));
        clientSig.add(new Paragraph("_________________________").setFont(regularFont).setFontSize(10).setFontColor(GRAY_TEXT));
        clientSig.add(new Paragraph("Signature").setFont(italicFont).setFontSize(8).setFontColor(GRAY_TEXT));

        sigTable.addCell(bankSig);
        sigTable.addCell(clientSig);
        document.add(sigTable);
    }

    private static void addFooter(Document document, PdfFont regularFont, PdfFont italicFont) {
        Table divider = new Table(1).useAllAvailableWidth().setMarginTop(20);
        Cell dividerCell = new Cell().setBorder(Border.NO_BORDER)
                .setBorderTop(new SolidBorder(new DeviceRgb(226, 232, 240), 1))
                .setHeight(3);
        divider.addCell(dividerCell);
        document.add(divider);

        document.add(new Paragraph("UniBank+ S.A. - Capital social: 100.000.000 DT - RC: B123456789 - MF: 1234567/A/M/000")
                .setFont(regularFont).setFontSize(7)
                .setFontColor(GRAY_TEXT)
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginTop(10));
        document.add(new Paragraph("Siege social: Avenue Habib Bourguiba, 1001 Tunis, Tunisie - Tel: +216 71 000 000")
                .setFont(regularFont).setFontSize(7)
                .setFontColor(GRAY_TEXT)
                .setTextAlignment(TextAlignment.CENTER));
        document.add(new Paragraph("Ce document est un contrat officiel de credit bancaire. Toute reproduction non autorisee est interdite.")
                .setFont(italicFont).setFontSize(7)
                .setFontColor(GRAY_TEXT)
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginTop(5));
    }
}
