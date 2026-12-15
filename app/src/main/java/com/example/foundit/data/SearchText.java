package com.example.foundit.data;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Makes search work the same for Macedonian written in Cyrillic or in Latin script.
 *
 * Both the stored text and the search words are "folded" into one plain Latin form:
 * lower case, Cyrillic letters spelled in Latin, accents removed, and the common
 * ways of writing ч/ш/ж/џ/ѓ/ќ/љ/њ in Latin made equal. So „Клучеви“, "klucevi",
 * "ključevi" and "kluchevi" all become "klucevi" and find each other.
 */
public final class SearchText {

    private SearchText() {
    }

    public static String fold(String text) {
        if (text == null || text.isEmpty()) return "";
        // NFD splits letters such as ѓ, ќ, č, š, ž into a base letter plus an accent; the accents are dropped.
        String plain = Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
        StringBuilder sb = new StringBuilder(plain.length());
        for (int i = 0; i < plain.length(); i++) {
            sb.append(latin(plain.charAt(i)));
        }
        // Latin spellings of the same sounds: dzh/dj → dz, ch → c, sh → s, zh → z, gj → g, kj → k, lj → l, nj → n
        return sb.toString()
                .replace("dzh", "dz").replace("dj", "dz")
                .replace("ch", "c").replace("sh", "s").replace("zh", "z")
                .replace("gj", "g").replace("kj", "k").replace("lj", "l").replace("nj", "n");
    }

    /** One lower-case character in its Latin form (already without accents). */
    private static String latin(char c) {
        switch (c) {
            case 'а': return "a";
            case 'б': return "b";
            case 'в': return "v";
            case 'г': return "g";
            case 'д': return "d";
            case 'е': return "e";
            case 'ж': return "z";
            case 'з': return "z";
            case 'ѕ': return "dz";
            case 'и': return "i";
            case 'ј': return "j";
            case 'к': return "k";
            case 'л': return "l";
            case 'љ': return "l";
            case 'м': return "m";
            case 'н': return "n";
            case 'њ': return "n";
            case 'о': return "o";
            case 'п': return "p";
            case 'р': return "r";
            case 'с': return "s";
            case 'т': return "t";
            case 'у': return "u";
            case 'ф': return "f";
            case 'х': return "h";
            case 'ц': return "c";
            case 'ч': return "c";
            case 'џ': return "dz";
            case 'ш': return "s";
            case 'đ': return "dz";
            default: return String.valueOf(c);
        }
    }
}
