# [MCPH-17] Keep pagination stable during catalog updates

Use MCPH-15 measurements to evaluate pagination on large catalogs.

## Acceptance criteria

- [ ] Record PostgreSQL query plans and memory use for empty and narrow searches.
- [ ] Compare offset pagination with a cursor bound to filters and visibility scope.
- [ ] Test updates and withdrawals between pages. Check for skipped eligible results and hidden record exposure.
