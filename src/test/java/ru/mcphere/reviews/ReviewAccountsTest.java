package ru.mcphere.reviews;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ReviewAccountsTest {
    @Test
    void disabledByDefault() {
        var accounts = new ReviewAccounts("");
        assertThrows(Reviews.Unauthorized.class, () -> accounts.authenticate("Bearer " + "a".repeat(64), false));
        assertThrows(Reviews.Unauthorized.class, () -> accounts.authenticate(null, true));
    }

    @Test
    void rejectsAmbiguousOrMalformedConfiguration() {
        String first = "sam:EDITOR:" + "a".repeat(64);
        assertThrows(IllegalArgumentException.class, () -> new ReviewAccounts(first + ",kim:OPERATOR:" + "a".repeat(64)));
        assertThrows(IllegalArgumentException.class, () -> new ReviewAccounts(first + ",sam:OPERATOR:" + "b".repeat(64)));
        assertThrows(IllegalArgumentException.class, () -> new ReviewAccounts("sam:ADMIN:" + "b".repeat(64)));
        assertThrows(IllegalArgumentException.class, () -> new ReviewAccounts("sam:EDITOR:short"));
    }
}
