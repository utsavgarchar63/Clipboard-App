"""Connect original search/category operations to the real bundled theme catalog."""
from pathlib import Path
import hashlib
import json
import re


def apply(project: Path) -> dict:
    changes = []

    def edit(descriptor, name, transform):
        files = [path for path in project.glob('smali*/com/grow/fotoaikeyboard/**/' + name + '.smali')
                 if path.read_text(encoding='utf-8').splitlines()[0].endswith(' ' + descriptor)]
        if len(files) != 1:
            raise ValueError('Expected one recovered class: ' + descriptor)
        path = files[0]
        original = path.read_text(encoding='utf-8')
        updated = transform(original)
        if updated == original:
            raise ValueError('Search patch did not change ' + descriptor)
        path.write_text(updated, encoding='utf-8')
        changes.append({'path': path.relative_to(project).as_posix(),
                        'before': hashlib.sha256(original.encode()).hexdigest(),
                        'after': hashlib.sha256(updated.encode()).hexdigest()})

    def replace_once(text, old, new):
        if text.count(old) != 1:
            raise ValueError('Expected one source search call: ' + old)
        return text.replace(old, new)

    api = ('Lcom/grow/fotoaikeyboard/o00ooO0o/o00O0OO0;->{}(Ljava/util/Map;'
           'Lcom/grow/fotoaikeyboard/oO0O0O0o/DxDJysLV5r;)Ljava/lang/Object;')
    hook = 'Lcom/lumakeys/bootstrap/CatalogSearch;->search(Landroid/content/Context;Ljava/util/Map;)Ljava/lang/Object;'
    edit('Lcom/grow/fotoaikeyboard/o/R7N8DF4OVS;', 'R7N8DF4OVS', lambda text: replace_once(
        text, '    invoke-interface {p1, v5, p0}, ' + api.format('OooOOo0'),
        '    invoke-static {v4, v5}, ' + hook))
    edit('Lcom/grow/fotoaikeyboard/o0ooo00o/o00O0;', 'o00O0', lambda text: replace_once(
        text, '    invoke-interface {v1, p1, p0}, ' + api.format('OooOOOO'),
        '    invoke-static {v4, p1}, ' + hook))

    def filtered(text):
        for method in ['OooO0Oo', 'OooOO0o']:
            text = replace_once(text, '    invoke-interface {p1, v1, p0}, ' + api.format(method),
                '    invoke-static {p0, v1}, Lcom/lumakeys/bootstrap/CatalogSearch;'
                '->themes(Ljava/lang/Object;Ljava/util/Map;)Ljava/lang/Object;')
        return text
    edit('Lcom/grow/fotoaikeyboard/o/Wja3o2vx62;', 'Wja3o2vx62', filtered)

    def search_activity(text):
        gate = ('    invoke-static {p0}, Lcom/grow/fotoaikeyboard/o00oooo0/o00O0O0;'
                '->OooOO0O(Landroid/content/Context;)Z')
        text, count = re.subn(re.escape(gate) + r'\n(?:\s*\.line \d+\n|\s*\n)*    move-result v0',
                             '    const/4 v0, 0x1', text)
        if count != 1:
            raise ValueError('Expected one Search cached-result connectivity gate')
        return text
    edit('Lcom/grow/fotoaikeyboard/presentation/search/SearchActivity;', 'SearchActivity', search_activity)

    def observer(text):
        # All variants share the same invoke implementation. Only source response
        # variants 0/4 finish rendering; click/analytics callbacks remain unchanged.
        pattern = r'(^\.method public final invoke\(Ljava/lang/Object;\)Ljava/lang/Object;\n.*?)(^\.end method)'
        def update(match):
            body = match[1]
            # /range preserves the source's 16 locals and all return registers.
            entry = '    .locals 16\n'
            body = replace_once(body, entry, entry + '\n    invoke-static/range {p0 .. p1}, '
                'Lcom/lumakeys/bootstrap/CatalogSearch;->observeResponse(Ljava/lang/Object;Ljava/lang/Object;)V\n')
            body, returns = re.subn(r'(?m)^(    return-object v9)$',
                '    invoke-static/range {p0 .. p0}, Lcom/lumakeys/bootstrap/CatalogSearch;'
                '->finishObserver(Ljava/lang/Object;)V\n\\1', body)
            if returns != 9:
                raise ValueError('Expected nine source Search observer returns')
            # Tag-click tracking is a private analytics request; it must not
            # overwrite local search with an authentication/network failure.
            body, tracking = re.subn(r'^    invoke-virtual \{[^}]+\}, '
                r'Lcom/grow/fotoaikeyboard/o00ooO00/oo000o;->HISPj7KHQ7\(Landroid/content/Context;'
                r'Lcom/grow/fotoaikeyboard/oO0O0oO0/BsUTWEAMAI;\)V$', '    nop', body, flags=re.M)
            if tracking != 1:
                raise ValueError('Expected one private search-tag tracking request')
            return body + match[2]
        updated, count = re.subn(pattern, update, text, flags=re.M | re.S)
        if count != 1:
            raise ValueError('Expected one source Search observer')
        return updated
    edit('Lcom/grow/fotoaikeyboard/o0ooo00o/o00O00O;', 'o00O00O', observer)
    def category_filter(text):
        pattern = (r'^\.method public static final eyd3OXAZgV\('
                   r'Lcom/grow/fotoaikeyboard/o/OooO00o;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;\)Ljava/util/List;\n'
                   r'.*?^\.end method')
        body = '''.method public static final eyd3OXAZgV(Lcom/grow/fotoaikeyboard/o/OooO00o;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Ljava/util/List;
    .locals 0
    invoke-static/range {p0 .. p3}, Lcom/lumakeys/bootstrap/CatalogSearch;->filterSource(Ljava/lang/Object;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Ljava/util/List;
    move-result-object p0
    return-object p0
.end method'''
        updated, count = re.subn(pattern, lambda _: body, text, flags=re.M | re.S)
        if count != 1:
            raise ValueError('Expected one original category/color/premium filter')
        return updated
    edit('Lcom/grow/fotoaikeyboard/o/OooO00o;', 'OooO00o', category_filter)
    receipt = {'scope': 'Original search, tag/category result adapters with actual bundled metadata',
               'changes': changes, 'runtime_verified': False,
               'unchanged': ['Theme premium flags', 'Download and Apply', 'Global connectivity and authentication']}
    (project / 'OFFLINE_SEARCH.json').write_text(json.dumps(receipt, indent=2), encoding='utf-8')
    return receipt
