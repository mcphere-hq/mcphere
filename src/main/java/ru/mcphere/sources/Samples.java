package ru.mcphere.sources;

import java.time.*;
import java.util.*;
import ru.mcphere.catalog.*;
import ru.mcphere.compatibility.Verification;
import static ru.mcphere.catalog.Profile.*;
import static ru.mcphere.catalog.Profile.Action.*;
import static ru.mcphere.catalog.Profile.Auth.*;
import static ru.mcphere.catalog.Profile.Transport.*;
import static ru.mcphere.catalog.Profile.Evidence.*;
import static ru.mcphere.catalog.Release.*;

/** Synthetic data. Reserved .invalid addresses must not be used as live resources. */
public final class Samples {
    private Samples() {}
    public static List<Verification> verifications(String environment) {
        var documents = releases().getFirst();
        return documents.profiles().stream().map(p -> new Verification(environment,
                sample("documents",p),p)).toList();
    }

    public static List<Release> releases() {
        return List.of(
            sample("documents",
                profile("A", "Документы", "Поиск по документам и чтение найденных страниц.", "docs", HTTP, NONE,
                        "vscode", Map.of("search_documents",READ, "read_document",READ), List.of("documents.read"), TESTED),
                profile("B", "Документы", "Поиск по документам, чтение и редактирование страниц.", "docs", HTTP, OAUTH,
                        "vscode", Map.of("search_documents",READ,"read_document",READ,"edit_document",WRITE),
                        List.of("documents.read","documents.write"), TESTED)),
            sample("logs", profile("C", "Журналы приложений", "Поиск ошибок в логах сервиса по периоду и уровню события.",
                    "logs", STDIO, TOKEN, "desktop", Map.of("search_logs",READ,"get_log",READ),
                    List.of("logs.read"), PUBLISHER_DOCS)),
            sample("tables", profile("D", "Таблицы", "Чтение схемы базы данных и поиск по строкам таблиц.",
                    "data", STDIO, TOKEN, "vscode", Map.of("list_tables",READ,"query_table",READ),
                    List.of("tables.read"), PUBLISHER_DOCS)),
            sample("tasks", profile("E", "Задачи команды", "Создание задач и изменение их статуса в проекте.",
                    "tasks", HTTP, OAUTH, "desktop", Map.of("create_task",WRITE,"update_task",WRITE),
                    List.of("tasks.write"), PUBLISHER_DOCS)),
            sample("mail", profile("F", "Почта", "Поиск писем по отправителю и теме. Права пока не указаны.",
                    "mail", HTTP, Auth.UNKNOWN, "unknown", Map.of("search_mail",Action.UNKNOWN),
                    List.of(), Evidence.UNKNOWN))
        );
    }

    private static Release sample(String name, Profile... profiles) {
        return new Release(Source.DEMO,"example/" + name,"1.0.0",Instant.parse("2026-12-30T12:00:00Z"),
                Status.ACTIVE, List.of(profiles));
    }
    private static Profile profile(String id, String title, String description, String category,
                                   Transport transport, Auth auth, String client, Map<String,Action> tools,
                                   List<String> requires, Evidence evidence) {
        String base = "https://example.invalid/" + category + "/" + id;
        return new Profile(id, title, description, category, transport, transport == HTTP ? base + "/mcp"
                : "@example/" + category + "@1.0.0", auth, client, client.equals("unknown") ? "unknown" : "1.0",
                tools, requires, evidence, base + "/guide", LocalDate.of(2026,12,30), LocalDate.of(2036,12,30));
    }
}
