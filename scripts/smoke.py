#!/usr/bin/env python3
"""Exercise the same HTTP contracts in the loopback demo and the Spring Boot application."""
import argparse
import json
import re
import subprocess
from pathlib import Path
from urllib import error, parse, request

ROOT = Path(__file__).resolve().parents[1]
args = argparse.ArgumentParser()
source = args.add_mutually_exclusive_group(required=True)
source.add_argument("--demo", action="store_true")
source.add_argument("--url")
options = args.parse_args()
client = request.build_opener(request.ProxyHandler({}))
base = (options.url or "").rstrip("/")
protocol = None
n = 0


def check(ok, label):
    global n
    if not ok:
        raise AssertionError(label)
    n += 1
    print(f"ok {n} - {label}")


def call(path, body=None, expected=200, origin=None):
    headers = {"Accept": "application/json, text/event-stream" if path == "/mcp" else "*/*"}
    if origin:
        headers["Origin"] = origin
    if protocol and path == "/mcp":
        headers["MCP-Protocol-Version"] = protocol
    if body is not None:
        headers["Content-Type"] = "application/json"
    req = request.Request(base + path, json.dumps(body).encode() if body is not None else None, headers)
    try:
        response = client.open(req, timeout=12)
    except error.HTTPError as ex:
        response = ex
    with response:
        payload = response.read().decode()
        if response.status != expected:
            raise AssertionError(f"{path}: HTTP {response.status}, wanted {expected}")
        if expected != 200:
            return response.status
        if response.headers.get_content_type() == "text/html":
            return payload
        if response.headers.get_content_type() == "text/event-stream":
            payload = next(line[5:].strip() for line in payload.splitlines()
                           if line.startswith("data:") and line[5:].strip().startswith("{"))
        return json.loads(payload)


def rpc(method, params=None):
    result = call("/mcp", {"jsonrpc":"2.0", "id":n + 1, "method":method, "params":params or {}})
    if "error" in result:
        raise AssertionError(result["error"])
    return result["result"]


def tool(name, **kwargs):
    response = rpc("tools/call", {"name":name, "arguments":kwargs})
    if response.get("isError"):
        raise AssertionError(f"{name} returned isError")
    data = response.get("structuredContent")
    if data is None:
        data = json.loads(response["content"][0]["text"])
    if isinstance(data, str):
        data = json.loads(data)
    return data


def run():
    global protocol
    check(call("/actuator/health")["status"] == "UP","health")
    check("Что вы хотите сделать?" in call("/"),"web page")
    query = "поиск по документам"
    def search(**kwargs):
        return call("/api/v1/servers?" + parse.urlencode(kwargs))["matches"]
    check([m["profileId"] for m in search(q="database schema")] == ["D"], "bilingual schema search")
    check(not search(q="edit pages",access="read-only"), "expanded terms retain access filter")
    both = search(q=query)
    check([m["profileId"] for m in both] == ["A","B"],"unfiltered profiles")
    check(all(m["verified"] and m["verificationStatus"] == "VERIFIED" for m in both), "verified status")
    mail = search(q="почта")[0]
    check(not mail["verified"] and mail["verificationStatus"] == "NOT_VERIFIED"
          and not mail["publisherClaims"], "missing verification is not a failure")
    only = search(q=query,access="read-only")
    check([m["profileId"] for m in only] == ["A"],"strict search")
    check(only[0]["reason"]=="READ_ONLY_MATCH","read-only reason")
    check(not search(q="почта",access="read-only"),"no false positive when scope unknown")
    check(not search(q="document",transport="stdio"),"no filter fallback")
    check(search(q="search_documents",verified="true")==both,"exact tool search")
    check(call("/api/v1/servers?access=bad",expected=400)==400,"invalid filter")
    check(call("/api/v1/servers?access=write&access=read-only",expected=400)==400,"duplicate filter")
    check(call("/?access=write&access=read-only", expected=400)==400, "duplicate web filter")
    check(call("/api/v1/compare?profiles=A&profiles=B", expected=400)==400, "duplicate profiles")
    check(call("/api/v1/profiles/A/setup?client=vscode&client=vscode", expected=400)==400, "duplicate client")
    check(call("/api/v1/profiles/MISSING/setup?client=vscode",expected=404)==404,"missing profile")
    check(call("/api/v1/compare?profiles=A,A",expected=400)==400,"invalid comparison")
    card=call("/api/v1/servers/"+only[0]["serverId"])
    check(len(card["profiles"])==2,"card")
    grouped=call("/api/v1/servers?group=server&q=document")
    server=only[0]["serverId"]
    check(grouped["total"]==1 and grouped["profileCounts"]=={server:2},"one server for two profiles")
    check(search(serverId=server,access="read-only")==only,"drill down preserves access")
    check(call("/api/v1/servers?group=bad",expected=400)==400,"unknown grouping")
    pair=call("/api/v1/compare?profiles=A,B")
    check(pair["additionalPermissions"]["B"]==["documents.write"],"additional permission")
    setup_path="/api/v1/profiles/A/setup?client=vscode"
    revision=only[0]["updatedAt"]
    preview=call(setup_path+"&"+parse.urlencode({"updatedAt":revision}))
    for suffix in ["", "&updatedAt=2000-01-01T00:00:00Z"]:
        stale=call(setup_path+suffix)
        check(stale["reason"]=="REFRESH_REQUIRED" and not stale["configuration"],"unbound setup withheld")
    check(preview["mode"]=="PREVIEW" and "example.invalid" in str(preview["configuration"]),"sample preview")
    check(not call("/api/v1/profiles/B/setup?client=vscode&"+parse.urlencode({"updatedAt":both[1]["updatedAt"]}))["configuration"],"manual OAuth")
    check(call("/mcp",{"jsonrpc":"2.0","id":9,"method":"tools/list"},expected=403,
               origin="https://other.invalid")==403,"Origin rejection")
    init = rpc("initialize",{"protocolVersion":"2025-11-25","capabilities":{},
                             "clientInfo":{"name":"mcphere-test","version":"1.0"}})
    protocol=init["protocolVersion"]
    check("tools" in init["capabilities"],"MCP initialization")
    call("/mcp",{"jsonrpc":"2.0","method":"notifications/initialized"},expected=202)
    tools=rpc("tools/list")["tools"]
    check({t["name"] for t in tools}=={"search_servers","get_server","compare_profiles","get_setup"},
          "only four tools")
    check(all(t.get("annotations",{}).get("readOnlyHint") for t in tools),"read-only hints")
    first=call("/api/v1/servers?q=document&limit=1&cursor=start")
    check(first["matches"]==both[:1] and first.get("nextCursor") and first.get("nextOffset") is None,
          "REST starts stable traversal")
    token=first["nextCursor"]
    second=tool("search_servers",q="document",limit=1,cursor=token)
    check(second["matches"]==both[1:] and second.get("nextCursor") is None,"MCP continues REST cursor")
    start=tool("search_servers",q="document",limit=1,cursor="start")
    check(call("/api/v1/servers?q=document&limit=1&cursor="+start["nextCursor"])["matches"]==both[1:],
          "REST continues MCP cursor")
    for suffix in ("&offset=0","&access=write","&group=server"):
        call("/api/v1/servers?q=document&limit=1&cursor="+token+suffix,expected=400)
    check(True,"cursor rejects changed filters and offset")
    check(tool("search_servers",q=query,access="read-only")["matches"]==only,"MCP search equals REST")
    check(tool("search_servers",q="document",group="server")==grouped,"MCP groups equal REST")
    check(tool("search_servers",serverId=server,profileId="A")["matches"]==only,"MCP exact profile")
    check(tool("get_server",id=card["serverId"])["profiles"]==card["profiles"],"MCP card equals REST")
    check(tool("compare_profiles",profiles="A,B")["additionalPermissions"]==pair["additionalPermissions"],
          "MCP comparison equals REST")
    for name,file,reason in [("vscode",".vscode/mcp.json","VERIFIED_TEMPLATE"),
                             ("claude-code",".mcp.json","FORMAT_ONLY")]:
        expected=json.loads((ROOT/"scripts/fixtures/setup"/(name+".json")).read_text())
        params={"client":name,"updatedAt":revision}
        rest=call("/api/v1/profiles/A/setup?"+parse.urlencode(params))
        check(rest==tool("get_setup",id="A",**params),name+" MCP matches REST")
        check(rest["configuration"]==expected and rest["file"]==file and rest["reason"]==reason
              and rest["transport"]=="HTTP" and rest["testedClient"]=="vscode"
              and rest["manualInputs"]==[] and rest["mode"]=="PREVIEW",name+" fixture")
    codex_params={"client":"codex","updatedAt":revision}
    codex=call("/api/v1/profiles/A/setup?"+parse.urlencode(codex_params))
    check(codex==tool("get_setup",id="A",**codex_params),"Codex MCP matches REST")
    check(codex["file"]==".codex/config.toml" and codex["reason"]=="FORMAT_ONLY"
          and codex["testedClient"]=="vscode" and codex["mode"]=="PREVIEW"
          and codex["toml"]==(ROOT/"scripts/fixtures/setup/codex.toml").read_text()
          and codex["configuration"]=={"mcp_servers":{"mcphere-A":{"url":"https://example.invalid/docs/A/mcp"}}},
          "Codex TOML and structured configuration")
    for profile,name,stamp,reason in [
            ("B","codex",both[1]["updatedAt"],"MANUAL_CONFIGURATION"),
            ("A","codex","stale","REFRESH_REQUIRED"),
            ("B","claude-code",both[1]["updatedAt"],"MANUAL_CONFIGURATION"),
            ("A","desktop",revision,"UNSUPPORTED_CLIENT"),
            ("A","claude-code","stale","REFRESH_REQUIRED")]:
        params={"client":name,"updatedAt":stamp}
        rest=call("/api/v1/profiles/"+profile+"/setup?"+parse.urlencode(params))
        check(rest==tool("get_setup",id=profile,**params),reason+" MCP matches REST")
        check(rest["reason"]==reason and rest["nextStep"] and not rest["configuration"]
              and not rest.get("toml") and rest["mode"]=="INSTRUCTIONS",reason)
        if profile=="B":
            check(rest["manualInputs"]==["OAUTH"],"OAuth guidance")
    for args in [{},{"updatedAt":"2000-01-01T00:00:00Z"}]:
        stale=tool("get_setup",id="A",client="vscode",**args)
        check(stale["reason"]=="REFRESH_REQUIRED" and not stale["configuration"],"MCP requires reviewed revision")
    print(f"{n} checks passed")


if __name__ == "__main__":
    process = None
    try:
        if options.demo:
            process = subprocess.Popen(["java","-jar",str(ROOT / "dist/mcphere-demo.jar"),"0"],
                                       stdout=subprocess.PIPE,text=True)
            for _ in range(10):
                line = process.stdout.readline()
                match = re.search(r"http://127\.0\.0\.1:\d+",line)
                if match:
                    base=match[0]
                    break
            if not base:
                raise RuntimeError("Demo failed to start")
        run()
    finally:
        if process is not None:
            process.terminate()
            process.wait(timeout=10)
