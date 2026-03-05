package utils;

import com.itextpdf.io.font.constants.StandardFonts;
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
import java.io.ByteArrayOutputStream;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import models.Compte;
import models.TransactionBancaire;
import models.TransactionType;
import models.Utilisateur;

import java.io.File;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Generates PDF extraits and single-transaction receipts for UniBank+.
 */
public class TransactionPDFExporter {

    private static final DeviceRgb PRIMARY  = new DeviceRgb(34,  89,  214);
    private static final DeviceRgb DARK     = new DeviceRgb(30,  41,  59);
    private static final DeviceRgb GRAY     = new DeviceRgb(100, 116, 139);
    private static final DeviceRgb LIGHT    = new DeviceRgb(241, 245, 249);
    private static final DeviceRgb WHITE    = new DeviceRgb(255, 255, 255);
    private static final DeviceRgb GREEN    = new DeviceRgb(22,  163, 74);
    private static final DeviceRgb RED      = new DeviceRgb(220, 38,  38);
    private static final DeviceRgb BLUE     = new DeviceRgb(34,  89,  214);

    /**
     * Opens a FileChooser then generates a full extrait PDF for the given account.
     * dateDebut and dateFin may be null (meaning "no date restriction").
     */
    public static void exportExtrait(Window owner,
                                     Utilisateur user,
                                     Compte compte,
                                     List<TransactionBancaire> transactions,
                                     LocalDate dateDebut,
                                     LocalDate dateFin) {
        FileChooser fc = buildChooser("Enregistrer l'extrait de compte",
                "Extrait_" + (compte != null ? compte.getNumeroCompte() : "compte")
                + "_" + LocalDate.now() + ".pdf");
        File file = fc.showSaveDialog(owner);
        if (file == null) return;

        List<TransactionBancaire> filtered = filterByDate(transactions, dateDebut, dateFin);
        try {
            generateExtraitPDF(file.getAbsolutePath(), user, compte, filtered, dateDebut, dateFin);
            AlertUtils.showSuccess("Export reussi",
                    "L'extrait a ete enregistre :\n" + file.getAbsolutePath());
        } catch (Exception e) {
            AlertUtils.showError("Erreur export", e.getMessage());
        }
    }

    /**
     * Opens a FileChooser then generates a single-transaction receipt PDF.
     */
    public static void exportSingleTransaction(Window owner,
                                               TransactionBancaire t,
                                               Compte compte,
                                               Utilisateur user) {
        FileChooser fc = buildChooser("Enregistrer le recu",
                "Recu_TXN_" + t.getIdTransaction() + ".pdf");
        File file = fc.showSaveDialog(owner);
        if (file == null) return;

        try {
            generateReceiptPDF(file.getAbsolutePath(), t, compte, user);
            AlertUtils.showSuccess("Export reussi",
                    "Le recu a ete enregistre :\n" + file.getAbsolutePath());
        } catch (Exception e) {
            AlertUtils.showError("Erreur export", e.getMessage());
        }
    }


    public static byte[] generateReceiptBytes(TransactionBancaire t,
                                               Compte compte,
                                               Utilisateur user) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PdfWriter   writer = new PdfWriter(baos);
        PdfDocument pdf    = new PdfDocument(writer);
        Document    doc    = new Document(pdf, PageSize.A5);
        doc.setMargins(30, 40, 30, 40);
        PdfFont bold    = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
        PdfFont regular = PdfFontFactory.createFont(StandardFonts.HELVETICA);
        addBankHeader(doc, bold, regular);
        doc.add(new Paragraph("RECU DE TRANSACTION")
                .setFont(bold).setFontSize(17).setFontColor(PRIMARY)
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginTop(10).setMarginBottom(4));
        doc.add(new Paragraph("N TXN-" + String.format("%08d", t.getIdTransaction()))
                .setFont(regular).setFontSize(10).setFontColor(GRAY)
                .setTextAlignment(TextAlignment.CENTER).setMarginBottom(12));
        boolean   isIn  = isIncoming(t, compte);
        DeviceRgb color = isIn ? GREEN : RED;
        String    sign  = isIn ? "+"   : "-";
        doc.add(new Paragraph(sign + String.format("%.2f DT", t.getMontant()))
                .setFont(bold).setFontSize(30).setFontColor(color)
                .setTextAlignment(TextAlignment.CENTER).setMarginBottom(14));
        Table table = new Table(UnitValue.createPercentArray(new float[]{1, 1.6f}))
                .useAllAvailableWidth().setMarginBottom(10);
        addInfoRow(table, "Type", t.getType().name(), bold, regular);
        addInfoRow(table, "Date", t.getDateCreation().format(
                DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")), bold, regular);
        if (t.getDescription() != null && !t.getDescription().isEmpty())
            addInfoRow(table, "Description", t.getDescription(), bold, regular);
        if (compte != null)
            addInfoRow(table, "Compte source", compte.getNumeroCompte(), bold, regular);
        if (t.getSourceNomClient() != null)
            addInfoRow(table, "Emetteur", t.getSourceNomClient(), bold, regular);
        if (t.getType() == TransactionType.VIREMENT) {
            if (t.getDestinationNomClient() != null)
                addInfoRow(table, "Beneficiaire", t.getDestinationNomClient(), bold, regular);
            if (t.getDestinationNumeroCompte() != null)
                addInfoRow(table, "N dest.", t.getDestinationNumeroCompte(), bold, regular);
        }
        if (user != null)
            addInfoRow(table, "Titulaire", user.getPrenom() + " " + user.getNom(), bold, regular);
        doc.add(table);
        doc.add(new Paragraph("Ce recu est genere electroniquement et fait foi.")
                .setFont(regular).setFontSize(8).setFontColor(GRAY)
                .setTextAlignment(TextAlignment.CENTER).setMarginTop(16));
        doc.close();
        return baos.toByteArray();
    }

    private static void generateExtraitPDF(String path,
                                            Utilisateur user,
                                            Compte compte,
                                            List<TransactionBancaire> transactions,
                                            LocalDate dateDebut,
                                            LocalDate dateFin) throws Exception {
        PdfWriter  writer = new PdfWriter(path);
        PdfDocument pdf   = new PdfDocument(writer);
        Document   doc    = new Document(pdf, PageSize.A4);
        doc.setMargins(40, 50, 40, 50);

        PdfFont bold    = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
        PdfFont regular = PdfFontFactory.createFont(StandardFonts.HELVETICA);

        addBankHeader(doc, bold, regular);

        // ---- Title ----
        doc.add(new Paragraph("EXTRAIT DE COMPTE")
                .setFont(bold).setFontSize(22).setFontColor(PRIMARY)
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginTop(10).setMarginBottom(4));

        DateTimeFormatter dateFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        String periode;
        if (dateDebut != null || dateFin != null) {
            String d1 = dateDebut != null ? dateDebut.format(dateFmt) : "debut";
            String d2 = dateFin   != null ? dateFin.format(dateFmt)   : "aujourd'hui";
            periode = "Periode : " + d1 + "  -  " + d2;
        } else {
            periode = "Toutes les transactions";
        }
        doc.add(new Paragraph(periode)
                .setFont(regular).setFontSize(11).setFontColor(GRAY)
                .setTextAlignment(TextAlignment.CENTER).setMarginBottom(6));

        doc.add(new Paragraph("Genere le " + LocalDateTime.now().format(
                DateTimeFormatter.ofPattern("dd/MM/yyyy a HH:mm")))
                .setFont(regular).setFontSize(9).setFontColor(GRAY)
                .setTextAlignment(TextAlignment.RIGHT).setMarginBottom(12));

        // ---- Account info block ----
        Table infoTable = new Table(UnitValue.createPercentArray(new float[]{1, 1}))
                .useAllAvailableWidth().setMarginBottom(18);
        if (user != null) {
            addInfoRow(infoTable, "Titulaire", user.getPrenom() + " " + user.getNom(), bold, regular);
            addInfoRow(infoTable, "Email",    user.getEmail(), bold, regular);
        }
        if (compte != null) {
            addInfoRow(infoTable, "N Compte", compte.getNumeroCompte(), bold, regular);
            addInfoRow(infoTable, "Type",     compte.getTypeCompte().name(), bold, regular);
            addInfoRow(infoTable, "Solde actuel",
                    String.format("%.2f DT", compte.getSolde()), bold, regular);
        }
        doc.add(infoTable);

        // ---- Transactions table ----
        if (transactions.isEmpty()) {
            doc.add(new Paragraph("Aucune transaction pour cette periode.")
                    .setFont(regular).setFontSize(12).setFontColor(GRAY)
                    .setTextAlignment(TextAlignment.CENTER).setMarginTop(20));
        } else {
            Table table = new Table(
                    UnitValue.createPercentArray(new float[]{1.8f, 1.4f, 3f, 1.8f, 0.6f}))
                    .useAllAvailableWidth();

            String[] headers = {"Date & Heure", "Type", "Description", "Montant", "+/-"};
            for (String h : headers) {
                table.addHeaderCell(new Cell()
                        .add(new Paragraph(h).setFont(bold).setFontSize(10).setFontColor(WHITE))
                        .setBackgroundColor(PRIMARY).setBorder(Border.NO_BORDER).setPadding(8));
            }

            boolean shade = false;
            double totalEntrees = 0, totalSorties = 0;
            DateTimeFormatter rowFmt = DateTimeFormatter.ofPattern("dd/MM/yy HH:mm");

            for (TransactionBancaire t : transactions) {
                boolean isIn = isIncoming(t, compte);
                DeviceRgb rowColor = isIn ? GREEN : RED;
                String    sign     = isIn ? "+"  : "-";
                DeviceRgb bg       = shade ? new DeviceRgb(248,250,252) : WHITE;
                shade = !shade;

                if (isIn) totalEntrees += t.getMontant();
                else       totalSorties += t.getMontant();

                table.addCell(cell(t.getDateCreation().format(rowFmt), regular, 9, DARK, bg));
                table.addCell(cellBold(t.getType().name(), bold, 9, rowColor, bg));
                table.addCell(cell(t.getDescription() != null ? t.getDescription() : "-",
                        regular, 9, DARK, bg));
                table.addCell(cellBold(
                        String.format("%.2f DT", t.getMontant()), bold, 9, rowColor, bg)
                        .setTextAlignment(TextAlignment.RIGHT));
                table.addCell(cellBold(sign, bold, 11, rowColor, bg)
                        .setTextAlignment(TextAlignment.CENTER));
            }
            doc.add(table);

            // ---- Summary ----
            doc.add(new Paragraph(" ").setMarginBottom(8));
            Table summary = new Table(UnitValue.createPercentArray(new float[]{1, 1, 1}))
                    .useAllAvailableWidth();
            summary.addCell(summaryCell("Total entrees",
                    String.format("%.2f DT", totalEntrees), GREEN, bold, regular));
            summary.addCell(summaryCell("Total sorties",
                    String.format("%.2f DT", totalSorties), RED, bold, regular));
            summary.addCell(summaryCell("Nb transactions",
                    String.valueOf(transactions.size()), BLUE, bold, regular));
            doc.add(summary);
        }

        // ---- Footer ----
        doc.add(new Paragraph(" ").setMarginTop(20));
        doc.add(new Paragraph("UniBank+ - Document genere automatiquement - " +
                LocalDate.now().format(dateFmt))
                .setFont(regular).setFontSize(8).setFontColor(GRAY)
                .setTextAlignment(TextAlignment.CENTER)
                .setBorderTop(new SolidBorder(GRAY, 0.5f)).setPaddingTop(6));

        doc.close();
    }

    private static void generateReceiptPDF(String path,
                                            TransactionBancaire t,
                                            Compte compte,
                                            Utilisateur user) throws Exception {
        PdfWriter   writer = new PdfWriter(path);
        PdfDocument pdf    = new PdfDocument(writer);
        Document    doc    = new Document(pdf, PageSize.A5);
        doc.setMargins(30, 40, 30, 40);

        PdfFont bold    = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
        PdfFont regular = PdfFontFactory.createFont(StandardFonts.HELVETICA);

        addBankHeader(doc, bold, regular);

        doc.add(new Paragraph("RECU DE TRANSACTION")
                .setFont(bold).setFontSize(17).setFontColor(PRIMARY)
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginTop(10).setMarginBottom(4));

        doc.add(new Paragraph("N TXN-" + String.format("%08d", t.getIdTransaction()))
                .setFont(regular).setFontSize(10).setFontColor(GRAY)
                .setTextAlignment(TextAlignment.CENTER).setMarginBottom(12));

        boolean   isIn  = isIncoming(t, compte);
        DeviceRgb color = isIn ? GREEN : RED;
        String    sign  = isIn ? "+"   : "-";

        doc.add(new Paragraph(sign + String.format("%.2f DT", t.getMontant()))
                .setFont(bold).setFontSize(30).setFontColor(color)
                .setTextAlignment(TextAlignment.CENTER).setMarginBottom(14));

        Table table = new Table(UnitValue.createPercentArray(new float[]{1, 1.6f}))
                .useAllAvailableWidth().setMarginBottom(10);

        addInfoRow(table, "Type", t.getType().name(), bold, regular);
        addInfoRow(table, "Date", t.getDateCreation().format(
                DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")), bold, regular);
        if (t.getDescription() != null && !t.getDescription().isEmpty())
            addInfoRow(table, "Description", t.getDescription(), bold, regular);
        if (compte != null)
            addInfoRow(table, "Compte source", compte.getNumeroCompte(), bold, regular);
        if (t.getSourceNomClient() != null)
            addInfoRow(table, "Emetteur", t.getSourceNomClient(), bold, regular);
        if (t.getSourceNumeroCompte() != null)
            addInfoRow(table, "N source", t.getSourceNumeroCompte(), bold, regular);
        if (t.getType() == TransactionType.VIREMENT) {
            if (t.getDestinationNomClient() != null)
                addInfoRow(table, "Beneficiaire", t.getDestinationNomClient(), bold, regular);
            if (t.getDestinationNumeroCompte() != null)
                addInfoRow(table, "N dest.", t.getDestinationNumeroCompte(), bold, regular);
        }
        if (user != null)
            addInfoRow(table, "Titulaire", user.getPrenom() + " " + user.getNom(), bold, regular);
        doc.add(table);

        doc.add(new Paragraph("Ce recu est genere electroniquement et fait foi.")
                .setFont(regular).setFontSize(8).setFontColor(GRAY)
                .setTextAlignment(TextAlignment.CENTER).setMarginTop(16));

        doc.close();
    }

    private static boolean isIncoming(TransactionBancaire t, Compte compte) {
        return t.getType() == TransactionType.DEPOT
                || (t.getType() == TransactionType.VIREMENT
                    && compte != null
                    && t.getIdCompteDestination() != null
                    && t.getIdCompteDestination() == compte.getIdCompte());
    }

    private static List<TransactionBancaire> filterByDate(List<TransactionBancaire> list,
                                                            LocalDate debut,
                                                            LocalDate fin) {
        if (debut == null && fin == null) return list;
        return list.stream().filter(t -> {
            LocalDate d  = t.getDateCreation().toLocalDate();
            boolean   ok = true;
            if (debut != null) ok = !d.isBefore(debut);
            if (fin   != null) ok = ok && !d.isAfter(fin);
            return ok;
        }).collect(Collectors.toList());
    }

    private static FileChooser buildChooser(String title, String initialName) {
        FileChooser fc = new FileChooser();
        fc.setTitle(title);
        fc.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Fichiers PDF (*.pdf)", "*.pdf"));
        fc.setInitialFileName(initialName);
        return fc;
    }

    private static void addBankHeader(Document doc, PdfFont bold, PdfFont regular)
            throws Exception {
        doc.add(new Paragraph("UniBank+")
                .setFont(bold).setFontSize(22).setFontColor(PRIMARY));
        doc.add(new Paragraph("Votre banque de confiance en Tunisie")
                .setFont(regular).setFontSize(10).setFontColor(GRAY)
                .setMarginBottom(6));
        doc.add(new Paragraph("")
                .setBorderBottom(new SolidBorder(PRIMARY, 2))
                .setMarginBottom(10));
    }

    private static void addInfoRow(Table table, String label, String value,
                                   PdfFont bold, PdfFont regular) {
        table.addCell(new Cell()
                .add(new Paragraph(label).setFont(bold).setFontSize(10).setFontColor(GRAY))
                .setBackgroundColor(LIGHT).setBorder(Border.NO_BORDER).setPadding(6));
        table.addCell(new Cell()
                .add(new Paragraph(value).setFont(regular).setFontSize(10).setFontColor(DARK))
                .setBackgroundColor(LIGHT).setBorder(Border.NO_BORDER).setPadding(6));
    }

    private static Cell cell(String text, PdfFont font, int size, DeviceRgb color, DeviceRgb bg) {
        return new Cell()
                .add(new Paragraph(text).setFont(font).setFontSize(size).setFontColor(color))
                .setBackgroundColor(bg).setBorder(Border.NO_BORDER).setPadding(6);
    }

    private static Cell cellBold(String text, PdfFont font, int size, DeviceRgb color, DeviceRgb bg) {
        return new Cell()
                .add(new Paragraph(text).setFont(font).setFontSize(size).setFontColor(color))
                .setBackgroundColor(bg).setBorder(Border.NO_BORDER).setPadding(6);
    }

    private static Cell summaryCell(String label, String value,
                                     DeviceRgb valueColor, PdfFont bold, PdfFont regular) {
        Cell c = new Cell().setBorder(Border.NO_BORDER).setPadding(10)
                .setBackgroundColor(LIGHT);
        c.add(new Paragraph(label).setFont(regular).setFontSize(9).setFontColor(GRAY));
        c.add(new Paragraph(value).setFont(bold).setFontSize(14).setFontColor(valueColor));
        return c;
    }
}
