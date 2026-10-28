"""Bundle only a public owned AI endpoint, never a provider credential."""
from pathlib import Path
import json
import re
from urllib.parse import urlsplit


def prepare(project: Path, config: Path) -> str | None:
    value = json.loads(config.read_text(encoding='utf-8')) if config.is_file() else {}
    if set(value) - {'ai_endpoint'}:
        raise ValueError('Services config accepts only ai_endpoint; provider secrets must stay on the server')
    endpoint = value.get('ai_endpoint', '')
    if not isinstance(endpoint, str):
        raise ValueError('ai_endpoint must be a string')
    host = None
    if endpoint:
        parsed = urlsplit(endpoint)
        if (parsed.scheme != 'https' or not parsed.hostname or parsed.username or parsed.password
                or parsed.query or parsed.fragment or parsed.port not in (None, 443)
                or not re.fullmatch(r'[a-z0-9]+(?:[a-z0-9.-]*[a-z0-9])?', parsed.hostname)
                or not parsed.path.endswith('/v1/compose') or len(endpoint) > 2048):
            raise ValueError('Use an owned HTTPS endpoint ending /v1/compose, without credentials or query parameters')
        host = parsed.hostname
    (project / 'assets/luma_services.json').write_text(json.dumps({'ai_endpoint': endpoint}), encoding='utf-8')
    (project / 'SERVICES.json').write_text(json.dumps({'ai_configured': bool(endpoint),
        'ai_host': host, 'provider_secret_bundled': False, 'live_generation_verified': False}, indent=2), encoding='utf-8')
    return host
