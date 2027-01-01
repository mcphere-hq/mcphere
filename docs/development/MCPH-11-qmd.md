# MCPH-11 — Offline QMD review

[Task](../project/issues/MCPH-11.md) · [Plan](v0.4.0-plan.md) · [QMD v2.9.0](https://github.com/tobi/qmd/releases/tag/v2.9.0)

The review uses the public repository tobi/qmd (ID 1112365301, active at review), release ID 449500356, tag v2.9.0 and commit aa247d0ee2e5dc3b83e1270714c0f06ca94e2514. The [package version](https://github.com/tobi/qmd/blob/aa247d0ee2e5dc3b83e1270714c0f06ca94e2514/package.json#L2-L3) is 2.9.0. The catalog entry is synthetic. No registry identity or runtime permissions have been verified.

## Findings

| Scope | Publisher evidence | Interpretation |
|---|---|---|
| MCP tools | [Tool list](https://github.com/tobi/qmd/blob/aa247d0ee2e5dc3b83e1270714c0f06ca94e2514/README.md#L93-L98), [query](https://github.com/tobi/qmd/blob/aa247d0ee2e5dc3b83e1270714c0f06ca94e2514/src/mcp/server.ts#L335-L336), [get](https://github.com/tobi/qmd/blob/aa247d0ee2e5dc3b83e1270714c0f06ca94e2514/src/mcp/server.ts#L513-L518), [multi_get](https://github.com/tobi/qmd/blob/aa247d0ee2e5dc3b83e1270714c0f06ca94e2514/src/mcp/server.ts#L590-L595), [status](https://github.com/tobi/qmd/blob/aa247d0ee2e5dc3b83e1270714c0f06ca94e2514/src/mcp/server.ts#L663-L668), [metadata](https://github.com/tobi/qmd/blob/aa247d0ee2e5dc3b83e1270714c0f06ca94e2514/src/mcp/server.ts#L706-L707) | Five advertised tools cover search, retrieval and inspection. |
| Source documents | [Retrieval](https://github.com/tobi/qmd/blob/aa247d0ee2e5dc3b83e1270714c0f06ca94e2514/src/mcp/server.ts#L546), [batch retrieval](https://github.com/tobi/qmd/blob/aa247d0ee2e5dc3b83e1270714c0f06ca94e2514/src/mcp/server.ts#L604), [query hint](https://github.com/tobi/qmd/blob/aa247d0ee2e5dc3b83e1270714c0f06ca94e2514/src/mcp/server.ts#L399) | No document editing tool is listed. Process write access to originals is unknown. |
| HTTP | [Endpoint warning](https://github.com/tobi/qmd/blob/aa247d0ee2e5dc3b83e1270714c0f06ca94e2514/README.md#L182-L185) | The publisher warns that HTTP endpoints lack authentication. This says nothing about a deployment proxy or STDIO. |
| CLI and storage | [CLI refresh](https://github.com/tobi/qmd/blob/aa247d0ee2e5dc3b83e1270714c0f06ca94e2514/README.md#L919-L921), [index insertion](https://github.com/tobi/qmd/blob/aa247d0ee2e5dc3b83e1270714c0f06ca94e2514/src/store.ts#L4047), [cache persistence](https://github.com/tobi/qmd/blob/aa247d0ee2e5dc3b83e1270714c0f06ca94e2514/src/store.ts#L3595-L3597) | Index and cache writes exist. These lines establish neither source edits nor writes on every MCP call. |

## Reproduce

Obtain the [raw README](https://raw.githubusercontent.com/tobi/qmd/aa247d0ee2e5dc3b83e1270714c0f06ca94e2514/README.md) separately. Preserve the bytes in the ignored target/qmd-review directory. The raw ETag at review was `a6b2ffcb7d48a17274bd01ce00f599b00a154b7e064993223c9a14825393a618`. The replay compares the UTF-8 SHA-256 digest `4a23308a0cf56a8bd1269f41f77636f5afc120aa5bfed66d6229dd6451504ac3`. The ETag is metadata only.

```bash
./mvnw -B -ntp -Dtest=GitHubClaimsTest test
bash scripts/build-demo.sh
java -cp dist/mcphere-demo.jar demo.QmdPreview target/qmd-review/README.md
# Optional loopback catalog with a synthetic registry row
java -cp dist/mcphere-demo.jar demo.QmdPreview target/qmd-review/README.md 58340
```

Expect five tool citations, one HTTP warning and one CLI index update. The profile remains UNKNOWN and unverified. Standard tests use synthetic text and need no QMD checkout. The optional replay reads a local text file only.

The operator selects candidate ranges and labels for a reviewed snapshot. Recognition is deliberately narrow. A missing, archived, changed or mismatched snapshot yields no claims. The importer does not discover repositories or run code. A new revision needs a new review. The optional preview uses a synthetic registry on loopback. Independent observations remain pending.
