# [MCPH-15] Test a full Registry scan and recovery

After MCPH-02, measure adapter behavior against the full catalog in an isolated test database.

## Acceptance criteria

- [ ] Record page, version, profile and rejection counts, elapsed time and the final checkpoint.
- [ ] Test resumption after interruption, duplicate-free replay, deletion and a subsequent incremental scan.
- [ ] Verify diagnostics for incompatible pages without logging sensitive data.
