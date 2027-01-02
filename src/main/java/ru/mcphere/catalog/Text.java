package ru.mcphere.catalog;

import java.util.*;
import java.util.regex.Pattern;

/** A deliberately small bilingual vocabulary shared by index construction and search. */
public final class Text {
    private static final Pattern SPLIT = Pattern.compile("[^\\p{L}\\p{N}]+");
    private static final Set<String> STOP = Set.of("по","к","в","для","с","на","из","и","the","for","in","a","to",
            "нужен","найти","сервер","mcp","хочу","как","мне");
    // Query-side expansion keeps existing search_text values valid across upgrades.
    private static final Map<String,List<String>> ALIASES = aliases();

    private static Map<String,List<String>> aliases() {
        var index = new HashMap<String,List<String>>();
        for (String group : List.of(
                "page pages страница страницы страницу страниц",
                "edit editing update modify change редактирование редактировать исправить изменение изменить",
                "application applications приложение приложений приложения",
                "service services сервис сервиса",
                "error errors ошибка ошибки ошибок",
                "schema schemas схема схемы",
                "database databases база базы",
                "row rows строка строки строкам",
                "create creating создать создание",
                "status статус статуса",
                "mail emails писем",
                "subject тема теме")) {
            var forms = List.of(group.split(" "));
            for (String form : forms) {
                if (index.put(form, forms) != null) throw new IllegalStateException(form);
            }
        }
        return Map.copyOf(index);
    }

    public static List<String> alternatives(String word) {
        return ALIASES.getOrDefault(word, List.of());
    }

    public static List<String> queryWords(String text) {
        var terms = words(text);
        return terms.size() > 1 ? terms.stream().filter(t -> !t.equals("by")).toList() : terms;
    }

    static boolean matches(String document, List<String> words) {
        String padded = " " + document + " ";
        return words.stream().allMatch(word -> document.contains(word)
                || alternatives(word).stream().anyMatch(form -> padded.contains(" " + form + " ")));
    }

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
