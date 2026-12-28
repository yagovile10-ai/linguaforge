package br.linguaforge.core;

import java.util.*;
import java.util.regex.*;

/** Esconde marcadores, códigos de cor e termos do glossário antes de traduzir. */
public final class Protector {
    private static final String FIXED =
        "%(?:\\d+\\$)?[-#+ 0,(]*\\d*(?:\\.\\d+)?[a-zA-Z%]|\u00a7.|\\$\\([^)]*\\)|\\{[^}]*\\}|&[0-9a-fk-or]|\n";
    private final Pattern pattern;
    private final Map<String, String> glossary = new HashMap<>();

    public Protector(Map<String, String> terms) {
        List<String> keys = new ArrayList<>(terms.keySet());
        keys.sort((a, b) -> b.length() - a.length());
        StringBuilder regex = new StringBuilder(FIXED);
        for (String k : keys) {
            glossary.put(k.toLowerCase(Locale.ROOT), terms.get(k));
            regex.append("|(?i:\\b").append(Pattern.quote(k)).append("\\b)");
        }
        pattern = Pattern.compile(regex.toString());
    }

    public static final class Masked {
        public final String text;
        private final List<String> parts;
        Masked(String text, List<String> parts) { this.text = text; this.parts = parts; }

        /** Devolve null se o tradutor perdeu ou duplicou algum marcador. */
        public String restore(String translated) {
            String out = translated;
            for (int i = 0; i < parts.size(); i++) {
                String token = "[#" + i + "]";
                int at = out.indexOf(token);
                if (at < 0 || out.indexOf(token, at + 1) >= 0) return null;
                out = out.replace(token, parts.get(i));
            }
            // %s sem índice depende da ordem: se mudou, rejeita.
            return order(out).equals(order(String.join("", parts))) ? out : null;
        }

        private static String order(String s) {
            Matcher m = Pattern.compile("%[sd]").matcher(s);
            StringBuilder b = new StringBuilder();
            while (m.find()) b.append(m.group());
            return b.toString();
        }
    }

    public Masked mask(String source) {
        Matcher m = pattern.matcher(source);
        List<String> parts = new ArrayList<>();
        StringBuffer out = new StringBuffer();
        while (m.find()) {
            String term = glossary.get(m.group().toLowerCase(Locale.ROOT));
            m.appendReplacement(out, Matcher.quoteReplacement("[#" + parts.size() + "]"));
            parts.add(term != null ? term : m.group());
        }
        m.appendTail(out);
        return new Masked(out.toString(), parts);
    }
}
