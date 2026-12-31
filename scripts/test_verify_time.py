import datetime as dt
import json
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch

import verify_mcp as check
import verification_cases as cases


class TimeCheck(unittest.TestCase):
    def rpc(self, method, **params):
        if method == "thread/start":
            return {"thread": {"id": "test"}}
        if method == "mcpServerStatus/list":
            return {"data": [{"name": "profilecheck", "tools": self.tools}]}
        if method != "mcpServer/tool/call":
            return None
        name = params["tool"]
        self.calls.append(name)
        if name == "convert_time":
            data = {"source": {"timezone": "UTC", "datetime": "2026-01-01T12:00:00+00:00"},
                    "target": {"timezone": "Asia/Tokyo", "datetime": self.tokyo}}
        else:
            stamp = check.now() - dt.timedelta(hours=params["arguments"].get("hours_ago", 0))
            data = {"timezone": "UTC", "datetime": stamp.isoformat()}
        return {"_meta": {"io.modelcontextprotocol/serverInfo": {
            "name": "mcp-time", "version": self.version}}, "isError": self.error,
            "structuredContent": data, "content": [{"type": "text", "text": json.dumps(data)}]}

    def setUp(self):
        self.tools = dict.fromkeys(cases.CLOCK_TOOLS)
        self.calls = []
        self.version = cases.TIME.identity[1]
        self.tokyo = "2026-01-01T21:00:00+09:00"
        self.error = False

    def test_all_calls(self):
        check.exercise(self.rpc, cases.TIME)
        self.assertCountEqual(self.calls, cases.CLOCK_TOOLS)

    def test_inventory_drift_before_calls(self):
        self.tools["delete"] = {}
        with self.assertRaises(ValueError):
            check.exercise(self.rpc, cases.TIME)
        self.assertEqual(self.calls, [])

    def test_invalid_inventory_shape_before_calls(self):
        self.tools = list(cases.CLOCK_TOOLS)
        with self.assertRaises(ValueError):
            check.exercise(self.rpc, cases.TIME)
        self.assertEqual(self.calls, [])

    def test_wrong_version(self):
        self.version = "other"
        with self.assertRaises(ValueError):
            check.exercise(self.rpc, cases.TIME)

    def test_tool_error(self):
        self.error = True
        with self.assertRaises(ValueError):
            check.exercise(self.rpc, cases.TIME)

    def test_wrong_day(self):
        self.tokyo = "2026-01-02T21:00:00+09:00"
        with self.assertRaises(ValueError):
            check.exercise(self.rpc, cases.TIME)

    def test_unreviewed_target_never_starts(self):
        with patch.object(check, "run_isolated") as run:
            with self.assertRaises(ValueError):
                check.candidate([{"revision": {"profiles": [{"target": "other"}]}}], "time")
            run.assert_not_called()

    def test_ignores_draft_claims(self):
        revision = {"profiles": [{"id": "test"}]}
        with patch.object(check, "reviewed_revision", return_value=revision), \
                patch.object(check, "run_isolated"):
            result, = check.candidate([{"tested": {"client": "forged"}}], "time")
        self.assertEqual(result["tested"]["client"], "codex")
        self.assertEqual(result["tested"]["tools"], dict.fromkeys(cases.CLOCK_TOOLS, "READ"))
        self.assertNotIn("client", revision["profiles"][0])

    def test_timeout_and_existing_output(self):
        with tempfile.TemporaryDirectory() as folder:
            draft, out = Path(folder, "input"), Path(folder, "candidate")
            draft.write_text("[]")
            with patch("sys.argv", ["verify_time", str(draft), str(out)]), \
                    patch.object(check, "reviewed_revision"), \
                    patch.object(check, "run_isolated", side_effect=TimeoutError) as run:
                with self.assertRaises(TimeoutError):
                    check.main("time")
                self.assertFalse(out.exists())
                out.write_text("original")
                with self.assertRaises(ValueError):
                    check.main("time")
                self.assertEqual(out.read_text(), "original")
                run.assert_called_once()

    def test_run_has_no_mounts_or_network(self):
        args = check.docker_args("unix:///tmp/test.sock", "sample", cases.TIME)
        self.assertEqual(args[-1], cases.TIME.image)
        for flag in ("--network=none", "--read-only", "--pull=never", "--cap-drop=ALL"):
            self.assertIn(flag, args)
        self.assertFalse({"--mount", "--volume", "-v", "--privileged"}.intersection(args))


if __name__ == "__main__":
    unittest.main()
