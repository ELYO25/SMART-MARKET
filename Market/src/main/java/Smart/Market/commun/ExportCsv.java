package Smart.Market.commun;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;

public final class ExportCsv {

    private final StringBuilder contenu = new StringBuilder("\uFEFF");

    public void ajouter(Object... cellules) {
        for (int i = 0; i < cellules.length; i++) {
            if (i > 0) {
                contenu.append(';');
            }

            String valeur = proteger(cellules[i]);

            contenu.append('"')
                    .append(valeur.replace("\"", "\"\""))
                    .append('"');
        }

        contenu.append("\r\n");
    }

    public byte[] octets() {
        return contenu.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String proteger(Object valeur) {
        if (valeur == null) {
            return "";
        }

        if (valeur instanceof BigDecimal decimal) {
            return decimal.toPlainString();
        }

        if (valeur instanceof Number) {
            return valeur.toString();
        }

        String texte = valeur.toString();
        int position = 0;
        boolean caractereSpecial = false;

        while (position < texte.length()) {
            int code = texte.codePointAt(position);

            if (Character.isISOControl(code)
                    || Character.getType(code) == Character.FORMAT) {
                caractereSpecial = true;
                position += Character.charCount(code);
            } else if (Character.isWhitespace(code) || Character.isSpaceChar(code)) {
                position += Character.charCount(code);
            } else {
                break;
            }
        }

        if (position < texte.length()) {
            int premier = texte.codePointAt(position);
            if (premier == '=' || premier == '+' || premier == '-' || premier == '@') {
                caractereSpecial = true;
            }
        }

        return caractereSpecial ? "'" + texte : texte;
    }
}