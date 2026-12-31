from dataclasses import replace
import unittest
from unittest.mock import patch

import verification_cases as cases
import verify_mcp as check


class WriteCases(unittest.TestCase):
    def test_read_only_probe_cannot_skip_tools(self):
        with self.assertRaises(ValueError):
            replace(cases.TIME, inventory=cases.TIME.inventory + ("unexpected",))

    def test_mutable_image_invalid(self):
        with self.assertRaises(ValueError):
            replace(cases.TIME, image="time:latest")

    def test_contradictory_permissions_invalid(self):
        with self.assertRaises(ValueError):
            replace(cases.CASES["git"], permissions=("repository.read",))

    def test_response_mismatch(self):
        with self.assertRaises(ValueError):
            cases.file_text("read_text_file", "marker", {"content": "other"})

    def test_write_success_without_file_is_not_proof(self):
        def fake(tool, **params):
            return "OK" if tool == "write_file" else ""
        with self.assertRaises(ValueError):
            cases.filesystem(fake)

    def test_dirty_git_index(self):
        with self.assertRaises(ValueError):
            cases.git(lambda tool, **params: "Changes to be committed: sample.txt")

    def test_git_requires_exact_staged_file(self):
        for result in ("new file:   sample.txt.bak", "modified:   sample.txt",
                       "new file:   sample.txt\n\tnew file:   other.txt"):
            replies = iter(["Untracked files:\n\tsample.txt", "OK",
                            "Changes to be committed:\n\t" + result])
            with self.subTest(result=result), self.assertRaisesRegex(ValueError, "not staged"):
                cases.git(lambda tool, **params: next(replies))

    def test_git_stages_only_sample(self):
        replies = iter(["Untracked files:\n\tsample.txt", "OK",
                        "Changes to be committed:\n\tnew file:   sample.txt"])
        cases.git(lambda tool, **params: next(replies))

    def test_wrong_file_listing(self):
        replies = iter(["", "OK", "mcphere-file-v1", "[FILE] check.txt.bak"])
        with self.assertRaisesRegex(ValueError, "not listed"):
            cases.filesystem(lambda tool, **params: next(replies))

    def test_git_add_must_change_status(self):
        with self.assertRaises(ValueError):
            cases.git(lambda tool, **params: "Untracked files:\n\tsample.txt")

    def test_memory_delete_must_be_observable(self):
        entities = []

        def fake(tool, **params):
            if tool == "create_entities":
                entities.extend(params["entities"])
            return {"entities": entities, "relations": []}

        with self.assertRaises(ValueError):
            cases.memory(fake)

    def test_write_recipes_are_isolated_and_never_claim_read_only(self):
        for key in ("filesystem", "git", "memory"):
            case = cases.CASES[key]
            args = check.docker_args("unix:///test.sock", "sample", case)
            self.assertIn("--network=none", args)
            self.assertIn("--read-only", args)
            self.assertIn("--tmpfs", args)
            self.assertIn("noexec", args[args.index("--tmpfs") + 1])
            self.assertFalse({"--mount", "--volume", "-v", "--privileged"}.intersection(args))
            self.assertRegex(args[-1], r"^sha256:[0-9a-f]{64}$")
            self.assertTrue(set(case.writes).isdisjoint(case.reads))
            self.assertTrue(set(case.reads + case.writes) <= set(case.inventory))
            with patch.object(check, "reviewed_revision", return_value={"profiles": [{}]}), \
                    patch.object(check, "run_isolated"):
                record, = check.candidate([], key)
            self.assertIn("WRITE", record["tested"]["tools"].values())
            self.assertTrue(any(x.endswith(".write") for x in record["tested"]["requires"]))

    def test_wrong_recipe_never_runs(self):
        for key in cases.CASES:
            with patch.object(check, "run_isolated") as run:
                with self.assertRaises(ValueError):
                    check.candidate([{"revision": {"name": key}}], key)
                run.assert_not_called()


if __name__ == "__main__":
    unittest.main()
