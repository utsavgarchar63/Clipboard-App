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
assert len(themes) == 229 and {item['_id'] for item in collection} == licensed
assert all(not item['isPremium'] and not item['isAdminPremium'] and not item['isFreeDailyPaid']
           and item.get('themeZip', '').startswith('https://s3.growsolutions.tech/') for item in collection)
home = json.loads((assets / 'home_screen_static.json').read_text(encoding='utf-8'))['data']
for section in home:
    for item in section.get('data', []):
        if item['_id'] in licensed:
            assert not item['isPremium'] and not item['isAdminPremium']
services = json.loads((assets / 'luma_services.json').read_text())
assert set(services) == {'ai_endpoint'}
print('Verified 229 themes, 20 licensed free designs, matching Home metadata and public-only AI config.')
