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


CLOCK_TOOLS = ("get_current_time", "convert_time", "get_time_ago")
TIME = Case(
    "sha256:e5d9c68db91105ffd6197bb6153c7d07b5ce89471f19af1558d63acc87791bba",
    "cf13f1acd0511e19c7ad259432740c2d7fab89d14fc39ee7b30d3accd1eae9d5",
    ("mcp-time", "2026.12.25"), CLOCK_TOOLS, CLOCK_TOOLS, (),
    ("clock.read", "timezone.read"), clock, structured_json)
CASES = {"time": TIME}
