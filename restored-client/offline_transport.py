"""Reject research-build HTTP requests through OkHttp's normal offline error path.

Removing INTERNET permission alone can raise an uncaught SecurityException in
OkHttp's dispatcher. UnknownHostException is the IOException contract already
handled by the recovered client. No DNS lookup, connection or fake success occurs.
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
    .locals 2

    new-instance v0, Ljava/net/UnknownHostException;
    const-string v1, "Offline preview: owned services are not configured"
    invoke-direct {v0, v1}, Ljava/net/UnknownHostException;-><init>(Ljava/lang/String;)V
    throw v0
.end method'''
    updated, count = re.subn(r'^\.method public lookup\(Ljava/lang/String;\)Ljava/util/List;\n.*?^\.end method',
                             lambda _: body, original, flags=re.M | re.S)
    if count != 1:
        raise ValueError('Expected one original DNS lookup method')
    file.write_text(updated, encoding='utf-8')
    receipt = {'path': file.relative_to(project).as_posix(),
               'before': hashlib.sha256(original.encode()).hexdigest(),
               'after': hashlib.sha256(updated.encode()).hexdigest(),
               'behavior': 'OkHttp requests fail as UnknownHostException before DNS/network IO',
               'network_permission': False, 'simulated_successful_responses': False,
               'scope': 'Offline development preview only; remove when owned services are configured'}
    (project / 'OFFLINE_TRANSPORT.json').write_text(json.dumps(receipt, indent=2), encoding='utf-8')
    return receipt
