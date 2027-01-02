# Registry sync

If an import stops, start the app with the same PostgreSQL volume. MCPHere resumes at the first page it did not save. Imported profiles remain available during sync. Until the first scan finishes, searches cover only part of the Registry.

## Enable imports

Local Docker Compose installations disable imports by default. Sync requires access to the official MCP Registry. MCPHere downloads server descriptions without running the listed servers. The standalone demo has no PostgreSQL database and cannot sync.

After the initial `bash scripts/start.sh` run, set `MCPHERE_REGISTRY_ENABLED=true` in `.env`. Keep the other settings. Run these commands from the project directory.

```sh
docker compose up -d app
docker compose logs --tail=100 app
```

The first attempt starts about 15 seconds after application startup. Each run processes up to 2,000 pages. The next run starts one hour after the previous run ends. To disable imports, reset the value to `false` and repeat the first command.

## Check progress

On a default installation, this query shows UTC times and whether a continuation exists. The cursor identifies the next page. You do not need to copy or edit it.

```sh
docker compose exec -T db psql -U bootstrap -d mcphere -c "
SELECT started_at AT TIME ZONE 'UTC' AS started_utc,
       page_cursor IS NOT NULL AS pending,
       completed_since AT TIME ZONE 'UTC' AS covered_from_utc,
       last_success AT TIME ZONE 'UTC' AS finished_utc
FROM registry_checkpoint;"
```

- If all dates are empty, the first page has yet to commit. Check the setting and the application logs.
- With `pending = t`, the worker has saved a continuation. The value of `finished_utc` may refer to a previous scan.
- With `pending = f` and a populated `finished_utc`, the last recorded scan finished. The next update request starts five minutes before `covered_from_utc`, the start time of that completed scan. This includes changes made while the scan was running.

## Interpret the logs

**REGISTRY_PAGE_LIMIT_REACHED** means the worker reached the page limit. If a continuation exists, wait for the next run.

**REGISTRY_PAGE_NOT_APPLIED** means the worker could not commit the page. For HTTP 429, wait for the scheduled retry. If failures persist, check Registry availability and the error type in the logs. Missing version, status or update time stops the scan at that page. **REGISTRY_CURSOR_CYCLE** indicates a repeated position. Keep the cursor history intact.

**REGISTRY_UNSUPPORTED_SCHEMA** reports incompatible entries on a committed page. The worker processes the other entries. Profiles of the affected version with the same or an earlier timestamp disappear even from direct lookups. A newer supported revision can restore visibility. A withdrawal applies regardless of schema and is final for that version.

When restoring an older backup, reconcile subsequent withdrawals and quarantine decisions before reopening access. See the [recovery procedure](https://github.com/mcphere-hq/mcphere/blob/v0.7.0/docs/releases/v0.7.0.md#restore-or-roll-back).
