"""Add the owner's complete original packs to the real Themes category UI."""
from pathlib import Path, PurePosixPath
import hashlib
import json
import shutil
import zipfile

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "restored-client/themes/my-themes"


def apply(project: Path) -> dict:
    manifest = json.loads((SOURCE/"themes.json").read_text(encoding="utf8"))
    assert len(manifest["themes"]) >= 2
    assets = project/"assets"
    catalog_file = assets/"themes_static.json"
    categories_file = assets/"themes_color_category_static.json"
    catalog = json.loads(catalog_file.read_text(encoding="utf8"))
    categories = json.loads(categories_file.read_text(encoding="utf8"))
    assert len(catalog["data"]) == 229
    assert not any(x["_id"] == manifest["category_id"] for x in categories["data"]["category"])
    own_category = dict(categories["data"]["category"][0])
    own_category.update(_id=manifest["category_id"], name=manifest["category_name"],
                        priority=2, isShowHomeScreen=False, isActive=True, minV=1, maxV=2147483647,
                        version="luma_owned_v1", maxVersion="luma_owned_v1")
    original = categories["data"]["category"]
    for category in original:
        if category.get("priority", 0) >= 2:
            category["priority"] += 1
    original.insert(1, own_category)
    (assets/"owned_themes").mkdir(exist_ok=True)
    (assets/"offline_previews").mkdir(exist_ok=True)
    for item in manifest["themes"]:
        pack = SOURCE/"packs"/Path(item["asset"]).name
        assert pack.stat().st_size == item["bytes"]
        assert hashlib.sha256(pack.read_bytes()).hexdigest() == item["sha256"]
        with zipfile.ZipFile(pack) as archive:
            names = archive.namelist()
            assert len(names) == item["files"] == 82 and archive.testzip() is None
            for name in names:
                path = PurePosixPath(name)
                assert not path.is_absolute() and ".." not in path.parts
                assert name.startswith(item["folder"]+"/")
            prefix = item["folder"]+"/"
            model = json.loads(archive.read(prefix+"data.json"))
            assert model["theme_type"] == "online_theme" and model["theme_name"] == item["folder"]
            for mode in ["drawable", "drawable-land"]:
                for filename in ["normal_key.png", "hover_key.png", "enter_key_normal.png",
                                 "delete_key_normal.png", "space_key_normal.png", "main_background.jpg"]:
                    assert prefix+"key/"+mode+"/"+filename in names
            for key, value in model["keyboard_key_data"].items():
                if isinstance(value, str) and value.endswith((".png", ".jpg", ".ttf")):
                    assert prefix+(value if value.endswith(".ttf") else "key/drawable/"+value) in names
        preview = SOURCE/"previews"/item["preview"]
        assert hashlib.sha256(preview.read_bytes()).hexdigest() == item["preview_sha256"]
        shutil.copyfile(pack, assets/item["asset"])
        shutil.copyfile(preview, assets/"offline_previews"/item["preview"])
        address = "file:///android_asset/offline_previews/"+item["preview"]
        record = dict(catalog["data"][0])
        record.update(_id=item["id"], name=item["name"], smallImg=address, bigImg=address,
            themeZip="file:///android_asset/"+item["asset"], rating=0, userDownload="0",
            category=[own_category], tag=[dict(_id="luma_original", name="original", isActive=True)],
            hashtag=[], color=[dict(c) for c in categories['data']['color']
                if c['name'].lower() in {
                    'luma_golden_claw_v1': ['yellow','black'],
                    'luma_web_circuit_v1': ['red','blue','black'],
                    'luma_web_noir_v1': ['blue','purple','black'],
                    'luma_web_weaver_v1': ['red','blue','black'],
                    'luma_cyber_matrix_v1': ['sky blue','blue','black'],
                    'luma_cosmic_nebula_v1': ['purple','black'],
                    'luma_emerald_aurora_v1': ['green','black'],
                    'luma_sakura_silk_v1': ['pink','white'],
                    'luma_sunset_glass_v1': ['orange','white'],
                    'luma_kawaii_clouds_v1': ['sky blue','blue'],
                    'luma_moonlit_peaks_v1': ['blue','black'],
                    'luma_ocean_reef_v1': ['sky blue','green'],
                }.get(item['id'],[])], isLatest=False, isPremium=False, isAdminPremium=False,
            isHot=False, isAdminHot=False, isTop=False, isFreeDailyPaid=False,
            isActive=True, minV=1, maxV=2147483647, priority=2,
            version="luma_owned_v1", maxVersion="luma_owned_v1")
        catalog["data"].append(record)
    catalog_file.write_text(json.dumps(catalog, ensure_ascii=False, separators=(",", ":"))+"\n", encoding="utf8")
    categories_file.write_text(json.dumps(categories, ensure_ascii=False, separators=(",", ":"))+"\n", encoding="utf8")
    (assets/"luma_my_themes.json").write_text(json.dumps(manifest, separators=(",", ":")), encoding="utf8")
    num_owned = len(manifest["themes"])
    report = dict(category_id=manifest["category_id"], category_name=manifest["category_name"],
                  original_theme_records=229, owned_theme_records=num_owned, total_theme_records=229 + num_owned,
                  owned_preview_files=num_owned, themes=manifest["themes"], offline_pack_integrity_verified=True,
                  original_artwork_generation="Per-asset provenance in GENERATION.json and GENERATION-2026-11-05.json; original theme styles",
                  runtime_verified=False)
    (project/"OWNED_THEMES.json").write_text(json.dumps(report, indent=2), encoding="utf8")
    return report
