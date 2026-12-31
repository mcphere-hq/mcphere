package ru.mcphere.catalog;

import java.util.*;
import java.util.regex.Pattern;

/** A deliberately small bilingual vocabulary shared by index construction and search. */
public final class Text {
    private static final Pattern SPLIT = Pattern.compile("[^\\p{L}\\p{N}]+");
    private static final Set<String> STOP = Set.of("по","к","в","для","с","на","из","и","the","for","in","a","to",
            "нужен","найти","сервер","mcp","хочу","как","мне");
    private Text() {}

    public static String normalize(String text) {
        return String.join(" ", words(text));
    }
    public static List<String> words(String text) {
        return SPLIT.splitAsStream(text.toLowerCase(Locale.ROOT).replace('ё','е'))
                .filter(s -> !s.isBlank() && !STOP.contains(s))
                .map(Text::term).distinct().toList();
    }

    private static String term(String word) {
        if (word.startsWith("документ") || word.startsWith("document") || word.equals("docs")) return "document";
        if (word.startsWith("поиск") || word.equals("искать") || word.equals("find")) return "search";
        if (word.startsWith("чита") || word.startsWith("чтен")) return "read";
        if (word.startsWith("журнал") || word.matches("лог(и|ам|ов|ах)?") || word.equals("logs")) return "log";
        if (word.startsWith("задач") || word.equals("tasks")) return "task";
        if (word.startsWith("письм") || word.startsWith("почт") || word.equals("email")) return "mail";
        if (word.startsWith("таблиц") || word.equals("tables")) return "table";
        return word;
    }
}
