"""Verify the packaged free collection and public-only service configuration."""
from pathlib import Path
import argparse
import json

parser = argparse.ArgumentParser()
parser.add_argument('--project', type=Path, required=True)
args = parser.parse_args()
project = args.project
receipt = json.loads((project / 'LICENSED_FREE_THEMES.json').read_text())
licensed = set(receipt['theme_ids'])
assert len(licensed) == 20 and not receipt['subscription_or_purchase_state_modified']
assets = project / 'assets'
themes = json.loads((assets / 'themes_static.json').read_text(encoding='utf-8'))['data']
collection = [item for item in themes if any(
    category['_id'] == '65d48ce3a7a2e90d9190ccdf' for category in item['category'])]
owned = json.loads((project / 'OWNED_THEMES.json').read_text())
owned_count = owned['owned_theme_records']
assert owned_count >= 2 and owned_count == len(owned.get('themes', [])) and len(themes) == 229 + owned_count and len(collection) == 24 and licensed <= {item['_id'] for item in collection}
assert all(x.get('color') for x in themes if x['_id'] in {t['id'] for t in owned['themes']})
assert all(not item.get('isPremium') and not item.get('isAdminPremium') and not item.get('isFreeDailyPaid')
           and item.get('themeZip', '').startswith('https://s3.growsolutions.tech/') for item in collection)
home = json.loads((assets / 'home_screen_static.json').read_text(encoding='utf-8'))['data']
for section in home:
    for item in section.get('data', []):
        if item['_id'] in licensed:
            assert not item['isPremium'] and not item['isAdminPremium']
services = json.loads((assets / 'luma_services.json').read_text())
assert set(services) == {'ai_endpoint'}
print(f'Verified 229 recovered + {owned_count} owned themes, 24 collection entries including 20 newly free licensed designs, matching Home metadata and public-only AI config.')

branding = json.loads((project / 'BRANDING.json').read_text())
replacements = [item for item in branding['changes'] if item.get('scope', '').startswith('Neutral owned vector loading artwork')]
assert len(replacements) == 10
for item in replacements:
    path = project / item['path']
    assert path.suffix == '.xml' and '<vector ' in path.read_text(encoding='utf8')
print('Verified ten neutral loading/default vector replacements with original drawable names.')
