"""Loopback-only AI backend starter. Provider credentials never enter the APK.

Before public deployment add owned authentication, per-user quotas and an HTTPS
gateway. This development server deliberately cannot bind to a public interface.
"""
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import json
import os
import re
import socket
import urllib.error
import urllib.request

FORMATS = {'Standard', 'Rewrite', 'Shorten', 'Expand', 'Fix grammar'}
TONES = {'Polite', 'Friendly', 'Professional', 'Casual'}


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None


def provider_open(request):
    # Do not forward the provider credential through an unexpected redirect.
    return urllib.request.build_opener(NoRedirect).open(request, timeout=25)


class RequestError(Exception):
    def __init__(self, status: int, message: str, code: str = 'request_rejected'):
        self.status, self.message, self.code = status, message, code


def validate(value: object) -> dict:
    if not isinstance(value, dict) or set(value) != {'text', 'format', 'tone'}:
        raise RequestError(400, 'Expected text, format and tone.')
    text = value['text']
    if not isinstance(text, str) or not 1 <= len(text.strip()) <= 4000:
        raise RequestError(400, 'Enter 1–4000 characters.')
    if not isinstance(value['format'], str) or value['format'] not in FORMATS:
        raise RequestError(400, 'Unknown format.')
    if not isinstance(value['tone'], str) or value['tone'] not in TONES:
        raise RequestError(400, 'Unknown tone.')
    return dict(value, text=text.strip())


def generate(value: dict) -> str:
    key = os.environ.get('GEMINI_API_KEY', '')
    model = os.environ.get('GEMINI_MODEL', '')
    if not key or not re.fullmatch(r'[a-zA-Z0-9][a-zA-Z0-9._-]{1,99}', model):
        raise RequestError(503, 'AI provider is not configured.', 'provider_unconfigured')
    instructions = ("You are a keyboard writing assistant. Return only the requested writing, "
                    "without a preamble. Use the input language unless asked otherwise. "
                    f"Task: {value['format']}. Tone: {value['tone']}. "
                    "Standard answers the user's writing request; Rewrite preserves meaning; "
                    "Shorten condenses; Expand adds detail; Fix grammar corrects spelling and grammar.")
    body = {'systemInstruction': {'parts': [{'text': instructions}]},
            'contents': [{'role': 'user', 'parts': [{'text': value['text']}]}],
            'generationConfig': {'maxOutputTokens': 2048, 'responseMimeType': 'text/plain'},
            'store': False}
    request = urllib.request.Request(
        f'https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent',
        data=json.dumps(body).encode(), headers={'Content-Type': 'application/json', 'x-goog-api-key': key},
        method='POST')
    try:
        with provider_open(request) as response:
            data = response.read(262145)
        if len(data) > 262144:
            raise RequestError(502, 'AI response exceeds the expected limit.')
        result = json.loads(data)
        feedback = result.get('promptFeedback', {})
        if feedback.get('blockReason') not in (None, '', 'BLOCK_REASON_UNSPECIFIED'):
            raise RequestError(422, 'AI could not return this writing.', 'response_blocked')
        candidates = result.get('candidates', [])
        candidate = candidates[0] if candidates else {}
        finish = candidate.get('finishReason')
        if finish == 'MAX_TOKENS':
            raise RequestError(422, 'AI did not finish the response. Try a shorter request.', 'response_incomplete')
        if finish not in (None, '', 'STOP'):
            raise RequestError(422, 'AI could not return this writing.', 'response_blocked')
        parts = candidate.get('content', {}).get('parts', [])
        text = ''.join(part['text'] for part in parts if not part.get('thought') and isinstance(part.get('text'), str)).strip()
        if not text or len(text) > 8000:
            raise RequestError(502, 'AI returned no usable writing. Try a different request.', 'invalid_response')
        return text
    except urllib.error.HTTPError as error:
        status, message, code = {
            429: (429, 'AI request limit reached.', 'quota_exceeded'),
            401: (403, 'AI provider access is not configured correctly.', 'access_denied'),
            403: (403, 'AI provider access is not configured correctly.', 'access_denied'),
            400: (503, 'AI provider configuration needs attention.', 'provider_unconfigured'),
            404: (503, 'AI provider model is not available.', 'provider_unconfigured'),
            408: (504, 'AI provider timed out.', 'timeout'),
            504: (504, 'AI provider timed out.', 'timeout'),
        }.get(error.code, (502, 'AI provider is temporarily unavailable.', 'service_unavailable'))
        error.close()
        raise RequestError(status, message, code) from None
    except (TimeoutError, socket.timeout):
        raise RequestError(504, 'AI provider timed out.', 'timeout') from None
    except (urllib.error.URLError, ValueError, KeyError, TypeError, AttributeError, IndexError):
        raise RequestError(502, 'AI provider is temporarily unavailable.', 'service_unavailable') from None


class Handler(BaseHTTPRequestHandler):
    # Suppress URL, header, prompt and provider-response logs.
    def log_message(self, format, *args):
        pass

    def setup(self):
        super().setup()
        self.connection.settimeout(10)

    def reply(self, status, value):
        data = json.dumps(value, ensure_ascii=False).encode('utf-8')
        self.send_response(status)
        self.send_header('Content-Type', 'application/json; charset=utf-8')
        self.send_header('Content-Length', str(len(data)))
        self.send_header('Cache-Control', 'no-store')
        self.send_header('Connection', 'close')
        self.end_headers()
        try:
            self.wfile.write(data)
        except (BrokenPipeError, ConnectionResetError):
            pass

    def do_POST(self):
        try:
            if self.path != '/v1/compose':
                raise RequestError(404, 'Not found.')
            if self.headers.get('Transfer-Encoding'):
                raise RequestError(400, 'Use a bounded Content-Length request.')
            try:
                length = int(self.headers.get('Content-Length', '0'))
            except ValueError:
                raise RequestError(400, 'Invalid Content-Length.') from None
            if not 0 < length <= 24000:
                raise RequestError(413, 'Request must contain at most 24000 bytes.')
            if self.headers.get_content_type() != 'application/json':
                raise RequestError(415, 'Use application/json.')
            data = self.rfile.read(length)
            if len(data) != length:
                raise RequestError(400, 'Incomplete request.')
            try:
                value = validate(json.loads(data))
            except (ValueError, UnicodeDecodeError):
                raise RequestError(400, 'Invalid JSON.') from None
            self.reply(200, {'text': self.server.compose(value)})
        except RequestError as error:
            self.reply(error.status, {'error': error.message, 'code': error.code})
        except (TimeoutError, socket.timeout):
            self.reply(408, {'error': 'Request timed out.'})
        except Exception:
            self.reply(500, {'error': 'AI service could not complete the request.'})


class Server(ThreadingHTTPServer):
    daemon_threads = True

    def __init__(self, port=8080, compose=generate):
        super().__init__(('127.0.0.1', port), Handler)
        self.compose = compose


if __name__ == '__main__':
    if not os.environ.get('GEMINI_API_KEY') or not os.environ.get('GEMINI_MODEL'):
        raise SystemExit('Set GEMINI_API_KEY and GEMINI_MODEL in the server environment. Do not put them in the app.')
    with Server(int(os.environ.get('LUMA_AI_PORT', '8080'))) as server:
        print('Development AI backend listening on loopback. Public deployment is not configured.', flush=True)
        server.serve_forever()
