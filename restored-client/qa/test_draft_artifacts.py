"""No network access: guard the unpublished QA transfer boundary."""
import io
import json
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch
from draft_artifacts import DraftArtifacts


class DraftTest(unittest.TestCase):
    def test_never_reuses_a_published_release(self):
        client = DraftArtifacts('owner/repo', 'test-only')
        with patch.object(client, 'api', return_value=[{'tag_name': 'luma-qa-123', 'draft': False}]):
            with self.assertRaises(ValueError):
                client.find(123)

    def test_new_candidate_remains_draft(self):
        client = DraftArtifacts('owner/repo', 'test-only')
        calls = []
        def api(path, value=None):
            calls.append((path, value))
            return [] if value is None else {'id': 456, 'assets': []}
        def upload(request, timeout):
            self.assertEqual(request.get_method(), 'POST')
            self.assertTrue(request.full_url.startswith('https://uploads.github.com/repos/owner/repo/releases/456/assets?'))
            return io.BytesIO(json.dumps({'id': 789, 'size': len(request.data)}).encode())
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            (root / 'LumaKeyboard-restored-offline-debug.apk').write_bytes(b'transfer-test')
            (root / 'do-not-upload.secret').write_text('test-only')
            with patch.object(client, 'api', side_effect=api), patch('draft_artifacts.urllib.request.urlopen', side_effect=upload):
                client.save('123', 'a' * 40, 'Luma-restored-build', root)
        create = next(value for path, value in calls if value is not None)
        self.assertIs(create['draft'], True)
        self.assertIs(create['prerelease'], True)
        self.assertEqual(create['target_commitish'], 'a' * 40)


if __name__ == '__main__':
    unittest.main()
