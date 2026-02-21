package com.espritwallet.utils;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import com.espritwallet.model.ChequeNumerique;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;

public class PDFGenerator {

    public static String generateReceipt(ChequeNumerique cheque) throws Exception {
        String fileName = "Reçu_Cheque_" + cheque.getNumeroCheque() + ".pdf";
        String directoryPath = "receipts";
        
        File directory = new File(directoryPath);
        if (!directory.exists()) {
            directory.mkdirs();
        }

        String filePath = directoryPath + File.separator + fileName;
        Document document = new Document();
        PdfWriter.getInstance(document, new FileOutputStream(filePath));

        document.open();

        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18);
        Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12);
        Font normalFont = FontFactory.getFont(FontFactory.HELVETICA, 12);
        Font keyFont = FontFactory.getFont(FontFactory.COURIER, 10);

        Paragraph title = new Paragraph("Reçu de Chèque Numérique", titleFont);
        title.setAlignment(Paragraph.ALIGN_CENTER);
        document.add(title);
        document.add(new Paragraph("\n"));

        addDetail(document, "Numéro de chèque:", cheque.getNumeroCheque(), labelFont, normalFont);
        addDetail(document, "Montant:", cheque.getMontant() + " " + cheque.getDevise(), labelFont, normalFont);
        addDetail(document, "Date d'émission:", cheque.getDateEmission().toString(), labelFont, normalFont);
        addDetail(document, "Bénéficiaire:", cheque.getBeneficiairenom(), labelFont, normalFont);
        addDetail(document, "Compte Bénéficiaire:", cheque.getBeneficiaireCompte(), labelFont, normalFont);
        addDetail(document, "Statut:", cheque.getStatut().toString(), labelFont, normalFont);

        document.add(new Paragraph("\nSignature Numérique:", labelFont));
        if (cheque.getSignatureNumerique() != null) {
            Paragraph signature = new Paragraph(cheque.getSignatureNumerique(), keyFont);
            signature.setAlignment(Paragraph.ALIGN_JUSTIFIED);
            document.add(signature);
        } else {
            document.add(new Paragraph("Non signé", normalFont));
        }

        document.add(new Paragraph("\nCe document est une preuve numérique de la transaction.", normalFont));

        document.close();
        return filePath;
    }

    private static void addDetail(Document doc, String label, String value, Font labelFont, Font valueFont) throws DocumentException {
        Paragraph p = new Paragraph();
        p.add(new Paragraph(label + " ", labelFont));
        p.add(new Paragraph(value, valueFont));
        doc.add(p);
    }
}
