package ru.mcphere.discovery;

import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import ru.mcphere.identity.AccessPolicy;

/** Process-local order only. Never retain profile contents or permission decisions. */
final class SearchCursors {
    static final int MAX_RESULTS = 500_000;
    private static final int MAX_ORDER_BYTES = 64 * 1024 * 1024;
    private static final int MAX_SESSIONS = 64;
    private final Clock clock;
    private final int orderBudget;
    private final Deque<Session> sessions = new ArrayDeque<>();

    SearchCursors(Clock clock) { this(clock,MAX_ORDER_BYTES); }

    SearchCursors(Clock clock, int orderBudget) {
        this.clock = clock;
        this.orderBudget = orderBudget;
    }

    /** Profile identifiers and canonical UUIDs are ASCII. Decode only the requested window. */
    static final class PackedOrder extends AbstractList<String> implements RandomAccess {
        private final byte[] ids;
        private final int[] offsets;
        private final int fingerprint;

        PackedOrder(List<String> order) {
            offsets = new int[order.size()+1];
            int i = 0;
            for (String id : order) {
                if (id.isEmpty() || id.length() > 100) throw new IllegalArgumentException("Invalid identity");
                offsets[i+1] = offsets[i] + id.length();
                i++;
            }
            ids = new byte[offsets[i]];
            int pos = 0;
            for (String id : order) {
                for (int j=0;j<id.length();j++) {
                    char c = id.charAt(j);
                    if (c > 127) throw new IllegalArgumentException("Invalid identity");
                    ids[pos++] = (byte)c;
                }
            }
            fingerprint = Arrays.hashCode(ids);
        }

        @Override public int size() { return offsets.length-1; }

        @Override public String get(int index) {
            Objects.checkIndex(index,size());
            return new String(ids,offsets[index],offsets[index+1]-offsets[index],StandardCharsets.US_ASCII);
        }

        int bytes() { return ids.length + Integer.BYTES * offsets.length; }

        boolean sameOrder(PackedOrder other) {
            return fingerprint == other.fingerprint && Arrays.equals(offsets,other.offsets)
                    && Arrays.equals(ids,other.ids);
        }
    }

    record Position(Session session, int index) {}

    static final class Session {
        final Query query;
        final AccessPolicy policy;
        final PackedOrder order;
        final Instant expires;
        private final LinkedHashMap<String,Integer> positions = new LinkedHashMap<>();

        Session(Query query, AccessPolicy policy, PackedOrder order, Instant expires) {
            this.query = query;
            this.policy = policy;
            this.order = order;
            this.expires = expires;
        }

        // Allow retries without making the token itself a client-controlled offset.
        synchronized String token(int index) {
            if (index >= order.size()) return null;
            for (var entry : positions.entrySet())
                if (entry.getValue() == index) return entry.getKey();
            if (positions.size() >= 32) positions.pollFirstEntry();
            String token = UUID.randomUUID().toString();
            positions.put(token,index);
            return token;
        }

        synchronized Integer lookup(String token) { return positions.get(token); }
    }

    private void expire() {
        var now = clock.instant();
        sessions.removeIf(s -> !now.isBefore(s.expires));
    }

    String start(Query query, AccessPolicy policy, List<String> order) {
        return start(query,policy,order,query.limit());
    }

    String start(Query query, AccessPolicy policy, List<String> order, int index) {
        if (order.size() <= index) return null;
        if (order.size() > MAX_RESULTS) throw new IllegalArgumentException("Narrow the search");
        // Pack outside the session lock so existing readers can continue.
        var packed = new PackedOrder(order);
        if (packed.bytes() > orderBudget) throw new IllegalArgumentException("Narrow the search");
        return register(query,policy,packed,index);
    }

    private synchronized String register(Query query, AccessPolicy policy, PackedOrder order, int index) {
        expire();
        if (sessions.size() >= MAX_SESSIONS) sessions.removeFirst();

        // At most 64 sessions. Rebuild ownership here so expiry cannot leave a stale cache entry.
        var owners = new IdentityHashMap<PackedOrder,Integer>();
        int used = 0;
        for (var session : sessions) {
            var existing = session.order;
            if (owners.merge(existing,1,Integer::sum) == 1) {
                used += existing.bytes();
                if (session.policy.equals(policy) && existing.sameOrder(order)) order = existing;
            }
        }
        if (!owners.containsKey(order)) {
            while (used + order.bytes() > orderBudget) {
                var removed = sessions.removeFirst().order;
                if (owners.merge(removed,-1,Integer::sum) == 0) used -= removed.bytes();
            }
        }
        var session = new Session(query,policy,order,clock.instant().plusSeconds(300));
        sessions.addLast(session);
        return session.token(index);
    }

    synchronized Position resolve(String token, Query query, AccessPolicy policy) {
        expire();
        if (token.length() == 36) {
            for (var session : sessions) {
                Integer index = session.lookup(token);
                if (index != null && session.query.equals(query) && session.policy.equals(policy))
                    return new Position(session,index);
            }
        }
        throw new IllegalArgumentException("Invalid or expired cursor");
    }
}
