"""Price the owner's licensed collection as free in this new app's catalogs."""
from pathlib import Path
import copy
import hashlib
import json

PREMIUM_CATEGORY = '65d48ce3a7a2e90d9190ccdf'


def apply(project: Path) -> dict:
    assets = project / 'assets'
    themes = json.loads((assets / 'themes_static.json').read_text(encoding='utf-8'))
    licensed = {item['_id'] for item in themes['data'] if item.get('isPremium')}
    if len(licensed) != 20:
        raise ValueError('Expected the 20 licensed source Premium themes')
    categories = json.loads((assets / 'themes_color_category_static.json').read_text(encoding='utf-8'))
    category = next(item for item in categories['data']['category'] if item['_id'] == PREMIUM_CATEGORY)
    changed = []
    occurrences = 0

    def rewrite(value):
        nonlocal occurrences
        if isinstance(value, list):
            for item in value:
                rewrite(item)
        elif isinstance(value, dict):
            if value.get('_id') in licensed and ('themeZip' in value or 'smallImg' in value):
                occurrences += 1
                for flag in ('isPremium', 'isAdminPremium', 'isFreeDailyPaid'):
                    value[flag] = False
                values = value.get('category', [])
                if not any(item.get('_id') == PREMIUM_CATEGORY for item in values):
                    values.append(copy.deepcopy(category))
                value['category'] = values
            for item in list(value.values()):
                rewrite(item)

    for path in sorted(assets.glob('*_static.json')):
        before = path.read_bytes()
        value = json.loads(before)
        original = copy.deepcopy(value)
        rewrite(value)
        if value == original:
            continue
        after = (json.dumps(value, ensure_ascii=False, separators=(',', ':')) + '\n').encode('utf-8')
        path.write_bytes(after)
        changed.append({'path': path.relative_to(project).as_posix(),
                        'before_sha256': hashlib.sha256(before).hexdigest(),
                        'after_sha256': hashlib.sha256(after).hexdigest()})
    receipt = {'authorization': 'Owner requested licensed Premium themes free in their new app, 2026-10-28',
               'theme_ids': sorted(licensed), 'themes': len(licensed), 'catalog_occurrences': occurrences,
               'changes': changed, 'subscription_or_purchase_state_modified': False,
               'scope': 'Pricing metadata of this app catalog only; original source files are untouched'}
    (assets / 'luma_free_themes.json').write_text(json.dumps({'theme_ids': sorted(licensed)}), encoding='utf-8')
    (project / 'LICENSED_FREE_THEMES.json').write_text(json.dumps(receipt, indent=2), encoding='utf-8')
    return receipt
