"""Reviewed probe definitions. No paths or commands come from server listings."""
from dataclasses import dataclass
import datetime as dt
import json
import re
from typing import Callable


def require(condition, message):
    if not condition:
        raise ValueError(message)


def plain(tool, text, structured):
    return text


def structured_json(tool, text, structured):
    value = json.loads(text)
    require(value == structured, "Inconsistent response")
    return value


def file_text(tool, text, structured):
    require(structured["content"] == text, "Inconsistent file result")
    return text


def graph_result(tool, text, structured):
    if tool == "create_entities":
        require(structured["entities"] == json.loads(text), "Inconsistent entity result")
    elif tool == "delete_entities":
        require(structured["success"] is True and structured["message"] == text, "Delete failed")
    else:
        return structured_json(tool, text, structured)
    return structured


@dataclass(frozen=True)
class Case:
    image: str
    revision: str
    identity: tuple
    inventory: tuple
    reads: tuple
    writes: tuple
    permissions: tuple
    probe: Callable
    decode: Callable = plain

    def __post_init__(self):
        require(re.fullmatch(r"sha256:[0-9a-f]{64}", self.image), "Immutable image ID required")
        require(re.fullmatch(r"[0-9a-f]{64}", self.revision), "Revision digest required")
        declared = set(self.reads + self.writes)
        require(not set(self.reads).intersection(self.writes), "Ambiguous tool")
        require(declared and declared <= set(self.inventory), "Undeclared tool")
        require(self.writes or declared == set(self.inventory), "Incomplete read-only coverage")
        require(bool(self.writes) == any(p.endswith(".write") for p in self.permissions),
                "Inconsistent permissions")


def now():
    return dt.datetime.now(dt.timezone.utc)


def clock(call):
    for tool, hours in (("get_current_time", 0), ("get_time_ago", 1)):
        start = now()
        result = call(tool, timezone="UTC", **({"hours_ago": hours} if hours else {}))
        stamp = dt.datetime.fromisoformat(result["datetime"])
        actual = stamp + dt.timedelta(hours=hours)
        require(result["timezone"] == "UTC" and stamp.utcoffset() == dt.timedelta(0)
                and start - dt.timedelta(seconds=5) <= actual <= now() + dt.timedelta(seconds=5),
                "Incorrect clock result")
    result = call("convert_time", source_timezone="UTC", time="12:00", target_timezone="Asia/Tokyo")
    source, target = result["source"], result["target"]
    a, b = (dt.datetime.fromisoformat(item["datetime"]) for item in (source, target))
    require(source["timezone"] == "UTC" and target["timezone"] == "Asia/Tokyo"
            and a.time() == dt.time(12) and b.time() == dt.time(21)
            and a.utcoffset() == dt.timedelta(0) and b.utcoffset() == dt.timedelta(hours=9)
            and a == b, "Incorrect conversion")


def filesystem(call):
    path = "/fixture/check.txt"
    require(not call("list_directory", path="/fixture").strip(), "Dirty directory")
    call("write_file", path=path, content="mcphere-file-v1")
    require("mcphere-file-v1" == call("read_text_file", path=path), "Write not observed")
    require(call("list_directory", path="/fixture").strip() == "[FILE] check.txt", "File not listed")


def git(call):
    path = "/fixture/repo"
    # Match the entire fixture status, ignoring only the branch and Git hints.
    def status():
        lines = call("git_status", repo_path=path).splitlines()
        return [line.strip() for line in lines if line.strip() and
                not line.startswith(("Repository status:", "On branch ", "No commits yet",
                                     "  (use ", "nothing added to commit"))]

    require(status() == ["Untracked files:", "sample.txt"], "Unexpected initial index")
    call("git_add", repo_path=path, files=["sample.txt"])
    require(status() == ["Changes to be committed:", "new file:   sample.txt"],
            "File was not staged")


def memory(call):
    entity = {"name": "fixture-item", "entityType": "sample", "observations": ["marker"]}
    require(call("read_graph") == {"entities": [], "relations": []}, "Dirty graph")
    call("create_entities", entities=[entity])
    require(call("read_graph") == {"entities": [entity], "relations": []}, "Entity not persisted")
    call("delete_entities", entityNames=[entity["name"]])
    require(call("read_graph") == {"entities": [], "relations": []}, "Entity not removed")


CLOCK_TOOLS = ("get_current_time", "convert_time", "get_time_ago")
TIME = Case(
    "sha256:e5d9c68db91105ffd6197bb6153c7d07b5ce89471f19af1558d63acc87791bba",
    "cf13f1acd0511e19c7ad259432740c2d7fab89d14fc39ee7b30d3accd1eae9d5",
    ("mcp-time", "2026.12.25"), CLOCK_TOOLS, CLOCK_TOOLS, (),
    ("clock.read", "timezone.read"), clock, structured_json)
CASES = {"time": TIME}

CASES["git"] = Case(
    "sha256:2081978a0701510fde9e8bd85415f1bd7f495a7763c42bca79ba6218afeb8430",
    "57cdf9e18e1aae4e02d8c86ec74132a56045a40bcd9d3a1676857e94ddf2ea77",
    ("mcp-git", "2026.12.25"),
    ("git_add", "git_merge", "git_reset", "git_checkout", "git_diff_unstaged",
     "git_diff", "git_create_branch", "git_diff_staged", "git_show", "git_status",
     "git_commit", "git_branch", "git_remote", "git_log", "git_diff_summary"),
    ("git_status",), ("git_add",), ("repository.read", "index.write"), git)

CASES["filesystem"] = Case(
    "sha256:41f34c82533ab482221418d2f59d4614893b42c9316c81581dc7bdd6686e2ee6",
    "85851d5d98a029d80c2f7bfe8e753831eae0cc325f74322e7f90d8e189ddf641",
    ("secure-filesystem-server", "2.6.0"),
    ("list_directory_with_sizes", "directory_tree", "read_file", "read_multiple_files",
     "delete_directory", "edit_file", "create_directory", "get_file_info", "read_text_file",
     "search_files", "write_file", "delete_file", "list_directory", "append_file",
     "move_file", "copy_file", "read_media_file", "list_allowed_directories"),
    ("list_directory", "read_text_file"), ("write_file",),
    ("files.read", "files.write"), filesystem, file_text)

CASES["memory"] = Case(
    "sha256:920db652d20e91f86a7243365b9363aa9d8fb5a451aab63b837aece5cce62a73",
    "35d4b09c9136b1f1de89c5ec1382511a832faff13e37bccc657e6758d62569f2",
    ("memory-server", "2.2.4"),
    ("create_relations", "delete_relations", "open_nodes", "delete_observations",
     "search_nodes", "delete_entities", "create_entities", "add_observations", "read_graph"),
    ("read_graph",), ("create_entities", "delete_entities"),
    ("graph.read", "graph.write"), memory, graph_result)
