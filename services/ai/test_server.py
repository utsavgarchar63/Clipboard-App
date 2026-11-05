"""Protocol/validation tests use injected transport; they do not certify live AI."""
import io
import json
import os
import threading
import unittest
import urllib.error
import urllib.request
from unittest.mock import patch
from server import Server, RequestError, generate


class ServerTest(unittest.TestCase):
    def setUp(self):
        self.requests = []
        def compose(value):
            self.requests.append(value)
            return 'Transport test result'
        self.server = Server(0, compose=compose)
        self.thread = threading.Thread(target=self.server.serve_forever, daemon=True)
        self.thread.start()
        self.url = f'http://127.0.0.1:{self.server.server_port}/v1/compose'

    def tearDown(self):
        self.server.shutdown()
        self.server.server_close()
        self.thread.join()

    def call(self, value):
        request = urllib.request.Request(self.url, json.dumps(value).encode(), {'Content-Type': 'application/json'})
        try:
            response = urllib.request.urlopen(request, timeout=3)
        except urllib.error.HTTPError as error:
            response = error
        with response:
            return response.status, json.load(response)

    def test_explicit_draft_contract(self):
        self.assertEqual(self.call({'text': ' Draft ', 'format': 'Rewrite', 'tone': 'Polite'}),
                         (200, {'text': 'Transport test result'}))
        self.assertEqual(self.requests[0]['text'], 'Draft')

    def test_invalid_requests_never_reach_provider(self):
        for value in ([], {}, {'text': '', 'format': 'Standard', 'tone': 'Polite'},
                      {'text': 'a' * 4001, 'format': 'Standard', 'tone': 'Polite'},
                      {'text': 'Draft', 'format': [], 'tone': 'Polite'},
                      {'text': 'Draft', 'format': 'Standard', 'tone': 'unknown'},
                      {'text': 'Draft', 'format': 'Standard', 'tone': 'Polite', 'key': 'never-accept'}):
            self.assertEqual(self.call(value)[0], 400)
        self.assertEqual(self.requests, [])

    def test_missing_provider_fails_honestly(self):
        with patch.dict(os.environ, {}, clear=True):
            with self.assertRaises(RequestError) as error:
                generate({'text': 'Draft', 'format': 'Standard', 'tone': 'Polite'})
            self.assertEqual(error.exception.status, 503)

    def test_upstream_contract_and_thought_filter(self):
        response = io.BytesIO(json.dumps({'candidates': [{'content': {'parts': [
            {'text': 'Internal', 'thought': True}, {'text': 'Final writing'}]}}]}).encode())
        with patch.dict(os.environ, {'GEMINI_API_KEY': 'test-only', 'GEMINI_MODEL': 'model-test'}), \
             patch('server.provider_open', return_value=response) as call:
            self.assertEqual(generate({'text': 'Draft', 'format': 'Standard', 'tone': 'Polite'}), 'Final writing')
        request = call.call_args.args[0]
        self.assertNotIn('test-only', request.full_url)
        self.assertFalse(json.loads(request.data)['store'])

    def test_provider_failure_and_empty_response_are_not_success(self):
        with patch.dict(os.environ, {'GEMINI_API_KEY': 'test-only', 'GEMINI_MODEL': 'model-test'}):
            for response in (b'{}', b'not-json', b'x' * 262145):
                with patch('server.provider_open', return_value=io.BytesIO(response)):
                    with self.assertRaises(RequestError) as error:
                        generate({'text': 'Draft', 'format': 'Standard', 'tone': 'Polite'})
                    self.assertEqual(error.exception.status, 502)
            with patch('server.provider_open', side_effect=urllib.error.HTTPError('https://provider', 429, 'limit', {}, None)):
                with self.assertRaises(RequestError) as error:
                    generate({'text': 'Draft', 'format': 'Standard', 'tone': 'Polite'})
                self.assertEqual(error.exception.status, 429)

    def test_provider_statuses_keep_actionable_safe_codes(self):
        with patch.dict(os.environ, {'GEMINI_API_KEY': 'test-only', 'GEMINI_MODEL': 'model-test'}):
            for upstream, status, code in [(401,403,'access_denied'), (403,403,'access_denied'),
                    (400,503,'provider_unconfigured'), (404,503,'provider_unconfigured'),
                    (429,429,'quota_exceeded'), (504,504,'timeout'), (503,502,'service_unavailable')]:
                with self.subTest(upstream=upstream), patch('server.provider_open', side_effect=
                        urllib.error.HTTPError('https://provider', upstream, 'secret-provider-detail', {}, None)):
                    with self.assertRaises(RequestError) as error:
                        generate({'text':'Draft','format':'Standard','tone':'Polite'})
                    self.assertEqual((error.exception.status,error.exception.code),(status,code))
                    self.assertNotIn('secret-provider-detail',error.exception.message)

    def test_blocked_or_truncated_writing_is_not_a_complete_result(self):
        cases = [({'promptFeedback':{'blockReason':'SAFETY'}}, 'response_blocked'),
                 ({'candidates':[{'finishReason':'SAFETY','content':{'parts':[{'text':'partial'}]}}]},'response_blocked'),
                 ({'candidates':[{'finishReason':'MAX_TOKENS','content':{'parts':[{'text':'partial'}]}}]},'response_incomplete')]
        with patch.dict(os.environ, {'GEMINI_API_KEY':'test-only','GEMINI_MODEL':'model-test'}):
            for value, code in cases:
                with self.subTest(code=code), patch('server.provider_open',return_value=io.BytesIO(json.dumps(value).encode())):
                    with self.assertRaises(RequestError) as error:
                        generate({'text':'Draft','format':'Standard','tone':'Polite'})
                    self.assertEqual((error.exception.status,error.exception.code),(422,code))

    def test_http_errors_use_codes_without_leaking_provider_details(self):
        def rejected(value):
            raise RequestError(503,'AI provider is not configured.','provider_unconfigured')
        self.server.compose=rejected
        self.assertEqual(self.call({'text':'Draft','format':'Rewrite','tone':'Polite'}),
                         (503,{'error':'AI provider is not configured.','code':'provider_unconfigured'}))


if __name__ == '__main__':
    unittest.main()
