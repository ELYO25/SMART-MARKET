package Smart.Market.commun;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class DocumentWord {

    private final List<String> lignes = new ArrayList<>();

    public DocumentWord ajouter(String texte) {
        if (texte == null) {
            throw new IllegalArgumentException("Ligne obligatoire.");
        }

        for (String ligne : texte.split("\\R", -1)) {
            lignes.add(ligne);
        }

        return this;
    }

    public byte[] produire() {
        StringBuilder xml = new StringBuilder(
                "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\">"
                + "<w:body>");

        for (String ligne : lignes) {
            xml.append("<w:p><w:r><w:t xml:space=\"preserve\">")
                    .append(echapper(ligne))
                    .append("</w:t></w:r></w:p>");
        }

        xml.append("<w:sectPr/></w:body></w:document>");

        try {
            ByteArrayOutputStream sortie = new ByteArrayOutputStream();

            try (ZipOutputStream zip = new ZipOutputStream(
                    sortie, StandardCharsets.UTF_8)) {

                entree(zip, "[Content_Types].xml",
                        "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                        + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                        + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                        + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                        + "<Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/>"
                        + "</Types>");

                entree(zip, "_rels/.rels",
                        "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                        + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                        + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"word/document.xml\"/>"
                        + "</Relationships>");

                entree(zip, "word/document.xml", xml.toString());
            }

            return sortie.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Impossible de produire le document Word.", e);
        }
    }

    private static void entree(
            ZipOutputStream zip, String nom, String valeur) throws IOException {
        zip.putNextEntry(new ZipEntry(nom));
        zip.write(valeur.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private static String echapper(String texte) {
        StringBuilder resultat = new StringBuilder();

        texte.codePoints().forEach(code -> {
            if (code == 0x9 || code == 0xA || code == 0xD
                    || (code >= 0x20 && code <= 0xD7FF)
                    || (code >= 0xE000 && code <= 0xFFFD)
                    || (code >= 0x10000 && code <= 0x10FFFF)) {
                switch (code) {
                    case '&' -> resultat.append("&amp;");
                    case '<' -> resultat.append("&lt;");
                    case '>' -> resultat.append("&gt;");
                    default -> resultat.appendCodePoint(code);
                }
            } else {
                resultat.append('\uFFFD');
            }
        });

        return resultat.toString();
    }
}