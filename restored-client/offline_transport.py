"""Restrict client HTTP transport to the public asset host.

Removing INTERNET permission alone can raise an uncaught SecurityException in
OkHttp's dispatcher. UnknownHostException is the IOException contract already
handled by the recovered client. Other hosts fail before DNS/network IO. The
allowed host uses normal DNS and system HTTPS trust; no simulated success occurs.
"""
from pathlib import Path
import hashlib
import json
import re


def apply(project: Path) -> dict:
    files = list(project.glob('smali*/okhttp3/Dns$Companion$DnsSystem.smali'))
    if len(files) != 1:
        raise ValueError('Expected the supplied OkHttp system DNS implementation')
    file = files[0]
    original = file.read_text(encoding='utf-8')
    body = '''.method public lookup(Ljava/lang/String;)Ljava/util/List;
    .locals 0

    invoke-static {p1}, Lcom/lumakeys/bootstrap/BootstrapProvider;->resolveAllowedHost(Ljava/lang/String;)Ljava/util/List;
    move-result-object p1
    return-object p1
.end method'''
    updated, count = re.subn(r'^\.method public lookup\(Ljava/lang/String;\)Ljava/util/List;\n.*?^\.end method',
                             lambda _: body, original, flags=re.M | re.S)
    if count != 1:
        raise ValueError('Expected one original DNS lookup method')
    file.write_text(updated, encoding='utf-8')
    receipt = {'path': file.relative_to(project).as_posix(),
               'before': hashlib.sha256(original.encode()).hexdigest(),
               'after': hashlib.sha256(updated.encode()).hexdigest(),
               'behavior': 'Only the authorized public S3 asset host resolves; other OkHttp hosts fail with UnknownHostException',
               'network_permission': True, 'simulated_successful_responses': False,
               'scope': 'Public image/theme/DIY downloads only; owned APIs/providers remain unconfigured'}
    (project / 'OFFLINE_TRANSPORT.json').write_text(json.dumps(receipt, indent=2), encoding='utf-8')
    return receipt
