# Search without write access

Enter **document search** in the catalog. Profiles A and B belong to the same server. Choose **Сравнить** on each card and open the comparison.

| Profile | Required permissions |
|---|---|
| A | documents.read |
| B | documents.read, documents.write |

Enable **Только чтение** (read only). Only A remains. Try **mail** with the same filter. An empty result means the sample mail profile has unknown permissions. It cannot qualify for read-only access.

The catalog checks stored metadata. Verify the source and date before trusting a real profile.

For verified read access, also enable **Проверенные** (Verified). The demo uses simulated checks. A local installation requires a separate operator review for the exact revision and environment. A `TESTED` label in an import is insufficient.

A check can also confirm write access. To find a document, combine `verified=true` and `access=read-only` in the API. This excludes writes, unknown permissions, expired checks and checks for a different revision or environment. The filters do not restrict the server itself.

## Check the source of a permission claim

Open a profile and look for **По данным автора** (Publisher claims). Each link points to the reviewed README lines at a specific GitHub commit. A tool for reading a document does not tell you whether the process can edit the original. Updating a search index is a separate operation.

- **Нет подтверждения** means no current verification applies. This includes expired or revoked evidence.
- **Проверено** means an independent check applies to this revision and environment. Review the permissions too. A verified profile may require writes.
- **Проверка не пройдена** means a current check recorded a mismatch. Setup previews and read-only results exclude the profile.

The optional publisher section requires an operator-provided snapshot. Missing links do not establish that a permission is absent.

## Browse by server

Select **Серверы** (Servers) to see one matching profile per server. Apply filters first. Permissions on a card belong to the displayed profile only. **Все подходящие профили** opens the matching profiles of that server with your filters intact. Choose **Профили** (Profiles) for a flat list. The Registry-only web view starts in server mode. The demo starts in profile mode.

## Review connection requirements

Open **Данные реестра** (Registry data) and select **Секрет обязателен** (Secret required) to find profiles whose publisher marks an input as both secret and required. This tells you what to prepare for setup. It does not establish what the server can read or change. Missing information leaves the access level unknown.

For an active Registry profile with a known transport, open **Подробнее** (Details) and select **Скачать черновик проверки** (Download review draft). Keep the original revision intact. Record the observed permissions only after an independent check. Keep credentials out of the draft.

## Search in English and Russian

Clear the filters. Enter `database schema`, then «схема базы данных». Both queries find profile D in the sample catalog. Try `application logs` to find the Russian log profile.

The vocabulary covers selected terms. Every significant word must match, so unfamiliar wording can return no results. Set permissions with the access filter. The query `edit pages` finds profile B. With read-only enabled the list is empty.

## Continue after the catalog changes

Suppose the results are A, B, C and D. You read A and B. While you inspect their cards, X moves to the front as a new entry. Load two more results and you see C and D. Start a new search to see X. If C was withdrawn, the catalog skips it and shows D.

The web catalog remembers the order automatically. For REST, start with `GET /api/v1/servers?q=document&limit=1&cursor=start`. Replace `start` with the returned `nextCursor` for the next request. Keep the filters, grouping and limit unchanged. Omit `offset`.
