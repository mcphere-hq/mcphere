package ru.mcphere.reviews;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;
import ru.mcphere.catalog.Release;
import ru.mcphere.compatibility.ProfileResolver;
import ru.mcphere.compatibility.Verification;
import ru.mcphere.discovery.CatalogQuery;
import ru.mcphere.identity.AccessPolicy;

@Service
public class Reviews {
    public static final class Unauthorized extends RuntimeException {}
    public static final class Forbidden extends RuntimeException {}
    public static final class Conflict extends RuntimeException {}
    public record Event(String actor, String action, String reason, Instant occurredAt) {}
    public record Details(UUID id, String state, Verification candidate, List<Event> events) {}
    private record Review(String state, Verification candidate) {}

    private final JdbcTemplate db;
    private final ObjectMapper json;
    private final ReviewAccounts accounts;
    private final AccessPolicy policy;
    private final ProfileResolver resolver;
    private final Clock clock;
    private final String environment;

    Reviews(JdbcTemplate db, ObjectMapper json, ReviewAccounts accounts, AccessPolicy policy,
            ProfileResolver resolver, Clock clock, @Value("${mcphere.environment}") String environment) {
        this.db = db;
        this.json = json;
        this.accounts = accounts;
        this.policy = policy;
        this.resolver = resolver;
        this.clock = clock;
        this.environment = environment;
    }

    @Transactional
    public UUID submit(String token, String profile, Verification candidate, String reason) {
        var actor = accounts.authenticate(token, false);
        if (candidate == null || !candidate.tested().id().equals(profile)) {
            throw new IllegalArgumentException();
        }
        checkRevision(candidate, true);
        UUID id = UUID.randomUUID();
        db.update("""
                INSERT INTO evidence_review(id,environment,profile_id,revision_at,candidate,state)
                VALUES (?,?,?,?,CAST(? AS jsonb),'PENDING')
                """, id, environment, profile, Timestamp.from(candidate.revision().updatedAt()),
                json.writeValueAsString(candidate));
        audit(id, actor, "SUBMIT", reason);
        return id;
    }

    @Transactional
    public Details inspect(String token, UUID id) {
        accounts.authenticate(token, true);
        var review = load(id);
        checkRevision(review.candidate(), false);
        var events = db.query("""
                SELECT actor, action, reason, occurred_at FROM review_event WHERE review_id=? ORDER BY sequence_id
                """, (rs, i) -> new Event(rs.getString(1), rs.getString(2), rs.getString(3),
                rs.getTimestamp(4).toInstant()), id);
        return new Details(id, review.state(), review.candidate(), events);
    }

    @Transactional
    public void decide(String token, UUID id, boolean approve, String reason) {
        var actor = accounts.authenticate(token, true);
        var review = load(id);
        var candidate = review.candidate();
        checkRevision(candidate, approve);
        if (!review.state().equals(approve ? "PENDING" : "ACTIVE")) {
            throw new Conflict();
        }
        if (approve && Boolean.TRUE.equals(db.queryForObject("""
                SELECT EXISTS(SELECT 1 FROM evidence_review
                    WHERE environment=? AND profile_id=? AND revision_at=? AND state='ACTIVE')
                """, Boolean.class, environment, candidate.tested().id(),
                Timestamp.from(candidate.revision().updatedAt())))) {
            throw new Conflict();
        }
        db.update("UPDATE evidence_review SET state=? WHERE id=?", approve ? "ACTIVE" : "REVOKED", id);
        audit(id, actor, approve ? "APPROVE" : "REVOKE", reason);
    }

    private Review load(UUID id) {
        return db.query("""
                SELECT state, candidate FROM evidence_review WHERE id=? AND environment=? FOR UPDATE
                """, (rs, i) -> new Review(rs.getString(1), json.readValue(rs.getString(2), Verification.class)),
                id, environment).stream().findFirst().orElseThrow(CatalogQuery.Missing::new);
    }

    private void checkRevision(Verification candidate, boolean requireFresh) {
        var entry = candidate.subject();
        if (!environment.equals(candidate.environment()) || entry.source() == Release.Source.DEMO
                || !policy.sources().contains(entry.source())) {
            throw new CatalogQuery.Missing();
        }
        // Serialize decisions with imports and other reviews of this release.
        var current = db.query("""
                SELECT updated_at FROM catalog_release
                WHERE server_id=? AND version=? AND status='ACTIVE' FOR UPDATE
                """, (rs, i) -> rs.getTimestamp(1).toInstant(), entry.serverId(), entry.version());
        if (!current.contains(entry.updatedAt()) || !Boolean.TRUE.equals(db.queryForObject("""
                SELECT EXISTS(SELECT 1 FROM visible_profile WHERE server_id=? AND version=? AND source=?
                    AND name=? AND profile_id=? AND payload=CAST(? AS jsonb))
                """, Boolean.class, entry.serverId(), entry.version(), entry.source().name(), entry.name(),
                entry.profile().id(), json.writeValueAsString(entry.profile())))) {
            throw new CatalogQuery.Missing();
        }
        var today = LocalDate.now(clock);
        if (requireFresh && (resolver.hasFileObservation(entry) || candidate.tested().checkedAt().isAfter(today)
                || candidate.tested().validUntil().isBefore(today))) {
            throw new Conflict();
        }
    }

    private void audit(UUID id, ReviewAccounts.Actor actor, String action, String reason) {
        if (reason == null || reason.isBlank() || reason.length() > 500
                || reason.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException();
        }
        db.update("INSERT INTO review_event(review_id,actor,action,reason) VALUES(?,?,?,?)",
                id, actor.name(), action, reason.strip());
    }
}
