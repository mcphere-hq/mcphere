#!/usr/bin/env python3
"""Operator-only MCP verification. The application never invokes this script."""
import argparse
import datetime as dt
import hashlib
import json
import os
from pathlib import Path
import signal
import subprocess
import sys
import tempfile
import uuid

from verification_cases import CASES, TIME, now, require

CLIENT = "0.180.0"


def reviewed_revision(data, case):
    record, = data
    revision = record["revision"]
    encoded = json.dumps(revision, sort_keys=True, separators=(",", ":")).encode()
    require(hashlib.sha256(encoded).hexdigest() == case.revision, "Unreviewed Registry revision")
    return revision


def docker_args(host, name, case):
    args = ["--host", host, "run", "--pull=never", "--rm", "-i", "--name", name,
            "--network=none", "--read-only", "--cap-drop=ALL",
            "--security-opt=no-new-privileges", "--pids-limit=64",
            "--memory=256m", "--cpus=1", "--user=65534:65534"]
    if case.writes:
        args += ["--tmpfs", "/fixture:rw,noexec,nosuid,nodev,size=8m,uid=65534,gid=65534,mode=0700"]
    return args + [case.image]


def request_client(process):
    sequence = 0

    def send(method, **params):
        nonlocal sequence
        sequence += 1
        message = dict(method=method, params=params)
        if method != "initialized":
            message["id"] = sequence
        process.stdin.write(json.dumps(message) + "\n")
        process.stdin.flush()
        if "id" not in message:
            return
        while True:
            line = process.stdout.readline(2**20)
            require(line.endswith("\n"), "Codex disconnected or response too large")
            event = json.loads(line)
            if "method" in event:
                require("id" not in event, "Unexpected client request")
                continue
            require(event.get("id") == sequence and "error" not in event, "Codex request failed")
            return event["result"]
    return send


def exercise(rpc, case):
    rpc("initialize", clientInfo=dict(name="mcphere_check", version="1.0"),
        capabilities=dict(experimentalApi=True))
    rpc("initialized")
    thread = rpc("thread/start", ephemeral=True, approvalPolicy="never", sandbox="read-only")
    scope = dict(threadId=thread["thread"]["id"])
    listing = rpc("mcpServerStatus/list", serverName="profilecheck", **scope)
    server, = listing["data"]
    require(server["name"] == "profilecheck" and not listing.get("nextCursor")
            and isinstance(server["tools"], dict) and set(server["tools"]) == set(case.inventory), "Unexpected tool inventory")

    observed = set()

    def call(tool, **arguments):
        require(tool in case.reads + case.writes, "Undeclared operation")
        observed.add(tool)
        reply = rpc("mcpServer/tool/call", server="profilecheck", tool=tool,
                    arguments=arguments, **scope)
        info = reply["_meta"]["io.modelcontextprotocol/serverInfo"]
        require((info["name"], info["version"]) == case.identity
                and reply.get("isError", False) is False, "Server identity or tool call failed")
        part, = reply["content"]
        require(part["type"] == "text", "Expected text response")
        return case.decode(tool, part["text"], reply.get("structuredContent"))

    case.probe(call)
    require(observed == set(case.reads + case.writes), "Incomplete probe")


def timeout(*_):
    raise TimeoutError("Verification timed out")


def run_isolated(case):
    name = "mcphere-probe-" + uuid.uuid4().hex
    with tempfile.TemporaryDirectory() as home:
        env = {"HOME": home, "CODEX_HOME": home, "PATH": os.environ["PATH"]}
        host = subprocess.check_output(
            ["docker", "context", "inspect", "--format", "{{.Endpoints.docker.Host}}"],
            text=True, timeout=10).strip()
        require(host.startswith("unix:///") and Path(host[7:]).is_socket(),
                "A local Docker socket is required")
        version = subprocess.check_output(["codex", "--version"], env=env, cwd=home,
                                          text=True, timeout=10).strip()
        require(version == "codex-cli " + CLIENT, "Unreviewed Codex version")
        config = '[mcp_servers.profilecheck]\ncommand = "docker"\nargs = ' + json.dumps(docker_args(host, name, case))
        Path(home, "config.toml").write_text(config + "\n")
        process = subprocess.Popen(["codex", "app-server"], cwd=home, env=env, text=True,
                                   stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                                   stderr=subprocess.DEVNULL, start_new_session=True)
        previous = signal.signal(signal.SIGALRM, timeout)
        try:
            signal.alarm(60)
            exercise(request_client(process), case)
        finally:
            signal.alarm(0)
            signal.signal(signal.SIGALRM, previous)
            if process.poll() is None:
                process.terminate()
                try:
                    process.wait(timeout=4)
                except subprocess.TimeoutExpired:
                    process.kill()
                    process.wait()
            process.stdin.close()
            process.stdout.close()
            subprocess.run(["docker", "--host", host, "rm", "-f", name], env=env, cwd=home,
                           stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=10)


def candidate(data, key):
    case = CASES[key]
    revision = reviewed_revision(data, case)
    run_isolated(case)
    day = now().date()
    tested = dict(revision["profiles"][0], client="codex", clientVersion=CLIENT, auth="NONE",
                  tools={**dict.fromkeys(case.reads, "READ"), **dict.fromkeys(case.writes, "WRITE")},
                  requires=list(case.permissions),
                  evidence="TESTED", checkedAt=day.isoformat(),
                  validUntil=(day + dt.timedelta(days=30)).isoformat(),
                  reference="https://github.com/mcphere-hq/mcphere/issues/" + ("20" if case is TIME else "21"))
    environment = "linux-docker-isolated-time" if case is TIME else "linux-docker-isolated-fixtures"
    return [dict(environment=environment, revision=revision, tested=tested)]


def main(default=None):
    parser = argparse.ArgumentParser(description=__doc__)
    if default is None:
        parser.add_argument("server", choices=sorted(CASES))
    else:
        parser.set_defaults(server=default)
    parser.add_argument("draft", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    require(not args.output.exists(), "Output already exists")
    with args.draft.open("rb") as source:
        raw = source.read(65537)
    require(len(raw) <= 65536, "Draft too large")
    result = candidate(json.loads(raw), args.server)
    with args.output.open("x", encoding="utf-8") as output:
        json.dump(result, output, indent=2)
        output.write("\n")
    print(args.server, "passed. Review the candidate before activation.")


def cli(default=None):
    try:
        main(default)
    except (ValueError, KeyError, TypeError, OSError, subprocess.SubprocessError) as error:
        sys.exit("Verification failed: " + type(error).__name__ +
                 (": " + str(error) if type(error) in (ValueError, TimeoutError) else ""))


if __name__ == "__main__":
    cli()
