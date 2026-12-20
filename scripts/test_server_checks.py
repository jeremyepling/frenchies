"""Negative controls for the packaged-server verification protocol."""
import asyncio
import io
from pathlib import Path
import unittest
from unittest.mock import AsyncMock, Mock, patch

import test_packaged_server as runner


class ServerChecks(unittest.IsolatedAsyncioTestCase):
    def test_windows_redirected_log(self):
        buffer = io.BytesIO()
        with io.TextIOWrapper(buffer, encoding="cp1252") as output, patch("sys.stdout", output):
            runner.configure_output()
            print("Time in \u03bcs", flush=True)
            self.assertIn(br"\u03bcs", buffer.getvalue())

    def test_matrix(self):
        targets = runner.targets()
        self.assertEqual(set(targets), {p.parent.name for p in runner.ROOT.glob("versions/*-*/gradle.properties")})
        for key, spec in targets.items():
            self.assertEqual(spec["target"], key)
            self.assertIn(spec["java"], ("21", "25"))
            self.assertEqual(bool(spec["api"]), spec["loader"] == "fabric")

    async def replay(self, identities, *, api="2", exit_code=0):
        lines = [
            "Loading Minecraft 26.3 with Fabric Loader 1", "- fabric-api " + api,
            "Starting minecraft server version 26.3", 'Done (2s)! For help, type "help"',
            "[Server] chunk_ready", "[Server] checked_chunk",
            *["Frenchie has the following entity data: [I; " + ids + "]" for ids in identities],
            "[Server] checked_identity", "Saved the game", "Stopping server",
        ]
        server = Mock(returncode=exit_code)
        server.stdout = asyncio.StreamReader()
        server.stdout.feed_data(("\n".join(lines) + "\n").encode())
        server.stdout.feed_eof()
        server.stdin.drain = AsyncMock()
        server.wait = AsyncMock(return_value=exit_code)
        spec = dict(minecraft="26.3", version="1", api="2", loader="fabric")
        with patch("asyncio.create_subprocess_exec", return_value=server), patch("builtins.print"):
            result = await runner.boot(Path.cwd(), [], spec, [1, -2, 3, 4])
        self.assertNotIn("summon ", str(server.stdin.write.call_args_list))
        return result

    async def test_reopen(self):
        ids = "1, -2, 3, 4"
        self.assertEqual(await self.replay([ids]), [1, -2, 3, 4])
        for options, pattern in [
            (dict(identities=[ids], api="20"), "Missing server startup"),
            (dict(identities=[ids, ids]), "Duplicate"),
            (dict(identities=["1, -2, 3, 5"]), "changed across restart"),
            (dict(identities=[ids], exit_code=1), "Unclean"),
        ]:
            with self.subTest(pattern=pattern), self.assertRaisesRegex(RuntimeError, pattern):
                await self.replay(**options)
