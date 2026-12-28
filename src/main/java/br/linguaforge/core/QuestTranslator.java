package br.linguaforge.core;

import java.util.function.UnaryOperator;
import java.util.regex.*;

/** Traduz só title, subtitle e description dos arquivos .snbt do FTB Quests. */
public final class QuestTranslator {
    private static final String STR = "\"(?:[^\"\\\\]|\\\\.)*\"";
    private static final Pattern FIELD = Pattern.compile(
        "(?m)^(\\s*(?:title|subtitle|description)\\s*:\\s*)(" + STR + "|\\[(?:\\s|,|" + STR + ")*\\])");
    private static final Pattern STRING = Pattern.compile(STR);

    public static String translate(String snbt, UnaryOperator<String> tr) {
        Matcher field = FIELD.matcher(snbt);
        StringBuffer out = new StringBuffer();
        while (field.find()) {
            Matcher s = STRING.matcher(field.group(2));
            StringBuffer value = new StringBuffer();
            while (s.find()) {
                String raw = s.group().substring(1, s.group().length() - 1);
                String text = raw.replace("\\\"", "\"").replace("\\\\", "\\");
                String pt = text.isEmpty() ? text : tr.apply(text);
                String escaped = pt.replace("\\", "\\\\").replace("\"", "\\\"");
                s.appendReplacement(value, Matcher.quoteReplacement("\"" + escaped + "\""));
            }
            s.appendTail(value);
            field.appendReplacement(out, Matcher.quoteReplacement(field.group(1) + value));
        }
        field.appendTail(out);
        return out.toString();
    }
}
