package ru.mcphere.discovery;

import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import ru.mcphere.identity.AccessPolicy;

import static org.junit.jupiter.api.Assertions.*;

class SearchCursorsTest {
    private static final Query QUERY = Query.from(Map.of("limit","1"));
    private static final AccessPolicy PUBLIC = new AccessPolicy(true);

    @Test void expiresAtFiveMinutesAndBindsScope() {
        var clock = org.mockito.Mockito.mock(Clock.class);
        org.mockito.Mockito.when(clock.instant()).thenReturn(Instant.EPOCH);
        var cursors = new SearchCursors(clock);
        String token = cursors.start(QUERY,PUBLIC,List.of("A","B"));
        assertThrows(IllegalArgumentException.class,()->cursors.resolve(token,QUERY,new AccessPolicy(false)));
        org.mockito.Mockito.when(clock.instant()).thenReturn(Instant.EPOCH.plusSeconds(299));
        assertEquals(1,cursors.resolve(token,QUERY,PUBLIC).index());
        org.mockito.Mockito.when(clock.instant()).thenReturn(Instant.EPOCH.plusSeconds(300));
        assertThrows(IllegalArgumentException.class,()->cursors.resolve(token,QUERY,PUBLIC));
    }

    @Test void sharesOnlyExactOrdersAndKeepsTokenLifetimesSeparate() {
        var clock = org.mockito.Mockito.mock(Clock.class);
        org.mockito.Mockito.when(clock.instant()).thenReturn(Instant.EPOCH);
        var cursors = new SearchCursors(clock);
        var ids = new ArrayList<>(List.of("A","BC","D"));
        String first = cursors.start(QUERY,PUBLIC,ids);
        var original = cursors.resolve(first,QUERY,PUBLIC).session();
        ids.set(0,"Z");
        assertEquals(List.of("A","BC","D"),original.order);
        org.mockito.Mockito.when(clock.instant()).thenReturn(Instant.EPOCH.plusSeconds(5));
        String second = cursors.start(QUERY,PUBLIC,List.of("A","BC","D"));
        var shared = cursors.resolve(second,QUERY,PUBLIC).session();
        assertSame(original.order,shared.order);
        assertNotEquals(first,second);
        assertNull(shared.lookup(first));
        assertEquals(first,original.token(1));
        var other = Query.from(Map.of("q","documents","limit","1"));
        assertThrows(IllegalArgumentException.class,()->cursors.resolve(second,other,PUBLIC));
        String split = cursors.start(QUERY,PUBLIC,List.of("AB","C","D"));
        assertEquals(List.of("AB","C","D"),cursors.resolve(split,QUERY,PUBLIC).session().order);
        var local = new AccessPolicy(false,false);
        String scoped = cursors.start(QUERY,local,original.order);
        assertNotSame(original.order,cursors.resolve(scoped,QUERY,local).session().order);
        org.mockito.Mockito.when(clock.instant()).thenReturn(Instant.EPOCH.plusSeconds(300));
        assertThrows(IllegalArgumentException.class,()->cursors.resolve(first,QUERY,PUBLIC));
        assertSame(shared,cursors.resolve(second,QUERY,PUBLIC).session());
        assertThrows(IllegalArgumentException.class,()->new SearchCursors(clock).resolve(second,QUERY,PUBLIC));
    }

    @Test void byteBudgetCountsSharedOrderUntilItsLastOwnerLeaves() {
        // Two one-byte IDs and three four-byte offsets per order.
        var cursors = new SearchCursors(Clock.systemUTC(),28);
        String first = cursors.start(QUERY,PUBLIC,List.of("A","B"));
        String second = cursors.start(QUERY,PUBLIC,List.of("A","B"));
        String reversed = cursors.start(QUERY,PUBLIC,List.of("B","A"));
        assertEquals("B",cursors.resolve(first,QUERY,PUBLIC).session().order.get(1));
        assertEquals("A",cursors.resolve(reversed,QUERY,PUBLIC).session().order.get(1));
        assertThrows(IllegalArgumentException.class,()->cursors.start(QUERY,PUBLIC,List.of("Z".repeat(17),"X")));
        assertNotNull(cursors.resolve(second,QUERY,PUBLIC));
        String latest = cursors.start(QUERY,PUBLIC,List.of("C","D"));
        assertThrows(IllegalArgumentException.class,()->cursors.resolve(first,QUERY,PUBLIC));
        assertThrows(IllegalArgumentException.class,()->cursors.resolve(second,QUERY,PUBLIC));
        assertNotNull(cursors.resolve(reversed,QUERY,PUBLIC));
        assertNotNull(cursors.resolve(latest,QUERY,PUBLIC));
    }

    @Test void threeDistinctFullOrdersFitAndKeepTheirBoundaries() {
        var cursors = new SearchCursors(Clock.systemUTC());
        var tokens = new ArrayList<String>();
        for (int n=0;n<3;n++) {
            int prefix = n;
            var order = new AbstractList<String>() {
                @Override public int size() { return 489_800; }
                @Override public String get(int i) { return prefix+"-profile-"+i; }
            };
            tokens.add(cursors.start(QUERY,PUBLIC,order));
        }
        for (int n=0;n<3;n++) {
            var session = cursors.resolve(tokens.get(n),QUERY,PUBLIC).session();
            assertEquals(n+"-profile-489799",session.order.getLast());
            assertEquals(n+"-profile-0",session.order.getFirst());
            assertEquals(n+"-profile-200001",session.order.get(200001));
        }
    }

    @Test void retriesRetainOnlyTheLast32Positions() {
        var cursors = new SearchCursors(Clock.systemUTC());
        String token = cursors.start(QUERY,PUBLIC,java.util.stream.IntStream.range(0,40)
                .mapToObj(Integer::toString).toList());
        var session = cursors.resolve(token,QUERY,PUBLIC).session();
        String next = session.token(2);
        for (int i=3;i<=33;i++) session.token(i);
        assertThrows(IllegalArgumentException.class,()->cursors.resolve(token,QUERY,PUBLIC));
        assertEquals(2,cursors.resolve(next,QUERY,PUBLIC).index());
        assertEquals(next,session.token(2));
    }

    @Test void evictsOldestTraversal() {
        var cursors = new SearchCursors(Clock.systemUTC());
        String token = cursors.start(QUERY,PUBLIC,List.of("A","B"));
        for (int n=0;n<64;n++) cursors.start(QUERY,PUBLIC,List.of("A","B"));
        assertThrows(IllegalArgumentException.class,()->cursors.resolve(token,QUERY,PUBLIC));
    }
}
