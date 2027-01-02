package ru.mcphere.catalog.internal;

import java.sql.Timestamp;
import java.util.*;
import java.util.function.Consumer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;
import ru.mcphere.catalog.*;
import ru.mcphere.catalog.Release.*;

@Repository
public class PostgresCatalog implements CatalogStore, CatalogImport {
    private final String environment;
    private final JdbcTemplate db;
    private final ObjectMapper json;
    public PostgresCatalog(JdbcTemplate db, ObjectMapper json) { this(db, json, ""); }

    @Autowired
    public PostgresCatalog(JdbcTemplate db, ObjectMapper json, @Value("${mcphere.environment:}") String environment) {
        this.db = db;
        this.json = json;
        this.environment = environment;
    }

    @Override @Transactional
    public int apply(List<Release> batch) {
        int changed = 0;
        for (var r : batch) {
            var id = r.serverId();
            var stamp = Timestamp.from(r.updatedAt());
            db.update("INSERT INTO catalog_server(server_id,source,name) VALUES (?,?,?) ON CONFLICT (server_id) DO NOTHING",
                    id,r.source().name(),r.name());
            int advanced = db.update("""
                INSERT INTO catalog_release(server_id,version,updated_at,status) VALUES (?,?,?,?)
                ON CONFLICT(server_id,version) DO UPDATE SET updated_at=excluded.updated_at, status=excluded.status
                WHERE catalog_release.status <> 'DELETED' AND
                 (excluded.updated_at > catalog_release.updated_at OR
                  (excluded.updated_at = catalog_release.updated_at AND excluded.status = 'DELETED'))
                """, id,r.version(),stamp,r.status().name());
            if (advanced == 0) continue;
            changed++;
            if (r.status() == Status.DELETED) {
                db.update("DELETE FROM profile_revision WHERE server_id=? AND version=?",id,r.version());
                // Keep the ID reservation. Old bookmarks must never point to a different release.
                event("ListingWithdrawn",r,null);
                continue;
            }
            event("ReleaseChanged",r,null);
            for (var p : r.profiles()) {
                db.update("""
                    INSERT INTO profile_owner(profile_id,server_id,version) VALUES (?,?,?)
                    ON CONFLICT (profile_id) DO NOTHING
                    """,p.id(),id,r.version());
                db.update("""
                    INSERT INTO profile_revision(profile_id,server_id,version,observed_at,payload,search_text)
                    VALUES (?,?,?,?,CAST(? AS jsonb),?)
                    """,p.id(),id,r.version(),stamp,json.writeValueAsString(p),Entry.of(r,p).document());
                event("ProfileChanged",r,p.id());
            }
        }
        return changed;
    }

    private void event(String name, Release r, String profile) {
        db.update("INSERT INTO catalog_event(event_type,server_id,version,profile_id) VALUES(?,?,?,?)",
                name,r.serverId(),r.version(),profile);
    }

    @Override @Transactional(readOnly = true)
    public void visit(Selection selection, Consumer<Entry> consumer) {
        if (selection.sources().isEmpty()) return;
        var bind = new ArrayList<Object>();
        var sql = new StringBuilder("""
                SELECT v.*, a.tested FROM visible_profile v
                LEFT JOIN (
                    SELECT profile_id AS reviewed_id, revision_at, candidate->'tested' AS tested
                    FROM evidence_review WHERE environment=? AND state='ACTIVE'
                ) a ON a.reviewed_id=v.profile_id AND a.revision_at=v.updated_at
                WHERE source IN (
                """);
        bind.add(environment);
        sql.append(placeholders(selection.sources().size())).append(")");
        selection.sources().forEach(s -> bind.add(s.name()));
        if (selection.server() != null) {
            sql.append(" AND server_id=?");
            bind.add(selection.server());
        }
        if (!selection.servers().isEmpty()) {
            sql.append(" AND server_id IN (").append(placeholders(selection.servers().size())).append(")");
            bind.addAll(selection.servers());
        }
        if (!selection.ids().isEmpty()) {
            sql.append(" AND profile_id IN (").append(placeholders(selection.ids().size())).append(")");
            bind.addAll(selection.ids());
        }
        appendTerms(sql, bind, selection.words());
        if (selection.card()) sql.append(" ORDER BY updated_at DESC,profile_id LIMIT 51");
        db.query(connection -> {
            var statement = connection.prepareStatement(sql.toString());
            statement.setFetchSize(200);
            for (int i=0; i<bind.size(); i++) statement.setObject(i+1,bind.get(i));
            return statement;
        }, (RowCallbackHandler) rs -> consumer.accept(new Entry(rs.getObject("server_id",UUID.class),
                Source.valueOf(rs.getString("source")),rs.getString("name"),rs.getString("version"),
                rs.getTimestamp("updated_at").toInstant(), Status.valueOf(rs.getString("status")),
                json.readValue(rs.getString("payload"), Profile.class),
                rs.getString("tested") == null ? null : json.readValue(rs.getString("tested"), Profile.class))));
    }

    @Override @Transactional(readOnly = true)
    public boolean visitBrowse(Set<Source> sources, Consumer<BrowseRow> consumer) {
        if (sources.isEmpty()) return true;
        // Registry releases cannot declare tools or permissions. Only a separate review can change their rank.
        String sql = """
                SELECT v.server_id,v.source,v.profile_id,v.updated_at,v.status,
                       CASE WHEN v.source <> 'REGISTRY' THEN v.payload END AS facts,
                       a.candidate->'tested' AS tested
                FROM visible_profile v LEFT JOIN evidence_review a
                  ON a.profile_id=v.profile_id AND a.revision_at=v.updated_at
                 AND a.environment=? AND a.state='ACTIVE'
                WHERE v.source IN (
                """ + placeholders(sources.size()) + ")";
        var reader = json.readerFor(BrowseFacts.class)
                .without(tools.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        db.query(connection -> {
            var statement = connection.prepareStatement(sql);
            statement.setFetchSize(1024);
            statement.setString(1,environment);
            int i = 2;
            for (var source : sources) statement.setString(i++,source.name());
            return statement;
        }, (RowCallbackHandler) rs -> {
            String tested = rs.getString("tested");
            String facts = rs.getString("facts");
            consumer.accept(new BrowseRow(rs.getObject("server_id",UUID.class),
                    Source.valueOf(rs.getString("source")),rs.getString("profile_id"),
                    rs.getTimestamp("updated_at").toInstant(), Status.valueOf(rs.getString("status")),
                    facts == null || tested != null ? null : reader.readValue(facts),
                    tested == null ? null : json.readValue(tested, Profile.class)));
        });
        return true;
    }

    private static String placeholders(int n) { return String.join(",",Collections.nCopies(n,"?")); }

    static void appendTerms(StringBuilder sql, List<Object> bind, List<String> terms) {
        for (var word : terms) {
            sql.append(" AND (search_text LIKE ?");
            bind.add("%" + word + "%");
            var forms = Text.alternatives(word);
            if (!forms.isEmpty()) {
                sql.append(" OR string_to_array(search_text, ' ') && ARRAY[")
                        .append(placeholders(forms.size())).append("]::text[]");
                bind.addAll(forms);
            }
            sql.append(")");
        }
    }
}
