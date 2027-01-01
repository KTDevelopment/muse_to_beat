import os
import subprocess
import tempfile
import unittest
from pathlib import Path


PROJECT_ROOT = Path(__file__).resolve().parents[1]
RELEASE_SCRIPT = PROJECT_ROOT / "release.sh"


class ReleaseScriptTest(unittest.TestCase):
    def setUp(self):
        self.temporary_directory = tempfile.TemporaryDirectory()
        self.root = Path(self.temporary_directory.name)
        self.remote = self.root / "remote.git"
        self.repository = self.root / "repository"
        self.run_git("init", "--bare", str(self.remote), cwd=self.root)
        self.run_git("clone", str(self.remote), str(self.repository), cwd=self.root)
        self.run_git("config", "user.name", "Release Test", cwd=self.repository)
        self.run_git("config", "user.email", "release-test@example.invalid", cwd=self.repository)
        (self.repository / "tracked.txt").write_text("initial\n", encoding="utf-8")
        self.run_git("add", "tracked.txt", cwd=self.repository)
        self.run_git("commit", "-m", "initial commit", cwd=self.repository)
        self.run_git("push", "-u", "origin", "HEAD", cwd=self.repository)

    def tearDown(self):
        self.temporary_directory.cleanup()

    def run_git(self, *arguments, cwd):
        return subprocess.run(
            ["git", *arguments],
            cwd=cwd,
            check=True,
            capture_output=True,
            text=True,
        )

    def run_release(self, user_input="", *arguments, cwd=None):
        return subprocess.run(
            ["bash", str(RELEASE_SCRIPT), *arguments],
            cwd=cwd or self.repository,
            input=user_input,
            capture_output=True,
            text=True,
            env={**os.environ, "GIT_TERMINAL_PROMPT": "0"},
        )

    def create_remote_tag(self, tag):
        self.run_git("tag", "-a", tag, "-m", f"Release {tag}", cwd=self.repository)
        self.run_git("push", "origin", f"refs/tags/{tag}", cwd=self.repository)

    def remote_tags(self):
        result = self.run_git("ls-remote", "--tags", "--refs", "origin", cwd=self.repository)
        return {line.split("\t", 1)[1].replace("refs/tags/", "", 1) for line in result.stdout.splitlines()}

    def test_first_release_reports_no_previous_version_and_pushes_annotated_tag(self):
        result = self.run_release("ja\n", "1.0.0")

        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("gibt es noch keine gültige Release-Versionsnummer", result.stdout)
        self.assertIn("Release-Tag v1.0.0 wurde", result.stdout)
        self.assertIn("v1.0.0", self.remote_tags())
        self.assertEqual(
            self.run_git("cat-file", "-t", "refs/tags/v1.0.0", cwd=self.repository).stdout.strip(),
            "tag",
        )

    def test_shows_numerically_highest_version_including_annotated_tags(self):
        self.create_remote_tag("v1.9.9")
        self.create_remote_tag("v1.10.0")
        self.create_remote_tag("v2.0.0")

        result = self.run_release("n\n", "2.1.0")

        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("Letzte vorhandene Release-Versionsnummer auf origin: v2.0.0", result.stdout)
        self.assertNotIn("v2.1.0", self.remote_tags())

    def test_ignores_tags_that_do_not_match_pipeline_version_rules(self):
        self.create_remote_tag("v01.2.3")
        self.create_remote_tag("v256.0.0")

        result = self.run_release("n\n", "1.0.0")

        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("gibt es noch keine gültige Release-Versionsnummer", result.stdout)

    def test_rejects_versions_outside_pipeline_format_or_limits(self):
        for version in ("01.2.3", "256.0.0", "1.256.0", "1.2.65536", "1.2"):
            with self.subTest(version=version):
                result = self.run_release("ja\n", version)
                self.assertNotEqual(result.returncode, 0)
                self.assertIn("Ungültige Version", result.stderr)
                self.assertEqual(self.remote_tags(), set())

    def test_refuses_remote_duplicate_tag(self):
        self.create_remote_tag("v1.2.3")

        result = self.run_release("ja\n", "1.2.3")

        self.assertNotEqual(result.returncode, 0)
        self.assertIn("existiert bereits auf dem Push-Ziel", result.stderr)
        self.assertEqual(self.remote_tags(), {"v1.2.3"})

    def test_cancel_does_not_create_or_push_tag(self):
        result = self.run_release("nein\n", "1.2.3")

        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("Abgebrochen", result.stdout)
        self.assertFalse((self.repository / ".git" / "refs" / "tags" / "v1.2.3").exists())
        self.assertEqual(self.remote_tags(), set())

    def test_refuses_dirty_worktree(self):
        (self.repository / "untracked.txt").write_text("not committed\n", encoding="utf-8")

        result = self.run_release("", "1.2.3")

        self.assertNotEqual(result.returncode, 0)
        self.assertIn("nicht committete Änderungen", result.stderr)
        self.assertEqual(self.remote_tags(), set())

    def test_reports_remote_query_failure_instead_of_claiming_no_versions(self):
        missing_remote = self.root / "missing.git"
        self.run_git("remote", "set-url", "origin", str(missing_remote), cwd=self.repository)

        result = self.run_release("", "1.2.3")

        self.assertNotEqual(result.returncode, 0)
        self.assertIn("konnten nicht abgefragt werden", result.stderr)
        self.assertNotIn("gibt es noch keine", result.stdout)

    def test_retry_reuses_existing_annotated_tag_for_current_commit(self):
        self.run_git("tag", "-a", "v1.2.3", "-m", "Release v1.2.3", cwd=self.repository)

        result = self.run_release("ja\n", "1.2.3")

        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("wird für einen erneuten Push verwendet", result.stdout)
        self.assertIn("v1.2.3", self.remote_tags())

    def test_failed_push_keeps_local_tag_for_a_successful_retry(self):
        hook = self.remote / "hooks" / "pre-receive"
        hook.write_text("#!/bin/sh\nexit 1\n", encoding="utf-8")
        hook.chmod(0o755)

        failed_push = self.run_release("ja\n", "1.2.3")

        self.assertNotEqual(failed_push.returncode, 0)
        self.assertIn("Der lokale Tag v1.2.3 bleibt erhalten", failed_push.stderr)
        self.assertEqual(self.remote_tags(), set())
        self.assertEqual(
            self.run_git("cat-file", "-t", "refs/tags/v1.2.3", cwd=self.repository).stdout.strip(),
            "tag",
        )

        hook.unlink()
        retry = self.run_release("ja\n", "1.2.3")

        self.assertEqual(retry.returncode, 0, retry.stderr)
        self.assertIn("wird für einen erneuten Push verwendet", retry.stdout)
        self.assertIn("v1.2.3", self.remote_tags())

    def test_refuses_existing_local_tag_for_another_commit(self):
        self.run_git("tag", "-a", "v1.2.3", "-m", "Release v1.2.3", cwd=self.repository)
        (self.repository / "tracked.txt").write_text("second commit\n", encoding="utf-8")
        self.run_git("commit", "-am", "second commit", cwd=self.repository)

        result = self.run_release("ja\n", "1.2.3")

        self.assertNotEqual(result.returncode, 0)
        self.assertIn("Der lokale Tag 'v1.2.3' existiert bereits", result.stderr)
        self.assertEqual(self.remote_tags(), set())


if __name__ == "__main__":
    unittest.main()