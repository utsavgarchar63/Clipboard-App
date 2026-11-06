"""Render native key assets and package the original offline theme collection.

The generated artwork is preserved. Pillow only exports its Android JPEG format
and renders the keyboard UI previews/key shapes from the theme configuration.
CI consumes the checked-in packs after validating their hashes.
"""
from pathlib import Path
import argparse
import hashlib
import io
import json
import zipfile
from PIL import Image, ImageDraw, ImageFont
import math

HERE = Path(__file__).resolve().parent
SPECS = [
    dict(id="luma_web_circuit_v1",folder="web_circuit_v1",name="Web Circuit",art="web-circuit.png",
         normal="#0B1831",hover="#49182E",accent="#F35262",enter="#7D1832",background="#080F20",
         roundness=.17,opacity=235,skin="web_circuit"),
    dict(id="luma_web_noir_v1",folder="web_noir_v1",name="Web Noir",art="web-noir.png",
         normal="#111724",hover="#273659",accent="#81D4E3",enter="#294A72",background="#080D17",
         roundness=.08,opacity=240,skin="web_noir"),
    dict(id="luma_golden_claw_v1", folder="golden_claw_v1", name="Golden Claw",
         art="golden-claw.png", normal="#101D31", hover="#543D1D",
         accent="#E8B74F", enter="#795018", background="#0B1425"),
    dict(id="luma_web_weaver_v1", folder="web_weaver_v1", name="Web Weaver",
         art="web-weaver.png", normal="#101B30", hover="#57283C",
         accent="#E85D75", enter="#194C87", background="#0B1425"),
    dict(id="luma_cyber_matrix_v1", folder="cyber_matrix_v1", name="Cyber Matrix",
         art="cyber-matrix.png", normal="#0D192B", hover="#173559",
         accent="#00F0FF", enter="#005A8C", background="#070B14", roundness=.05),
    dict(id="luma_cosmic_nebula_v1", folder="cosmic_nebula_v1", name="Cosmic Nebula",
         art="cosmic-nebula.png", normal="#231733", hover="#53345D",
         accent="#D5A8EC", enter="#613DA6", background="#180E27", roundness=.24),
    dict(id="luma_emerald_aurora_v1", folder="emerald_aurora_v1", name="Emerald Aurora",
         art="emerald-aurora.png", normal="#102C32", hover="#234D48",
         accent="#7CE4C0", enter="#145C50", background="#0B1E28", roundness=.36),
    dict(id="luma_sakura_silk_v1", folder="sakura_silk_v1", name="Sakura Silk",
         art="sakura-silk.png", normal="#FFF7F2", hover="#EDD0DC",
         accent="#BA6A8E", enter="#F4CEDA", background="#493744", text="#4C2E43",
         opacity=244, roundness=.23),
    dict(id="luma_sunset_glass_v1", folder="sunset_glass_v1", name="Sunset Glass",
         art="sunset-glass.png", normal="#FFF2DF", hover="#F4CBAB",
         accent="#A45E48", enter="#FFCDAA", background="#343243", text="#402C38",
         opacity=244, roundness=.12),
    dict(id="luma_kawaii_clouds_v1", folder="kawaii_clouds_v1", name="Kawaii Clouds",
         art="kawaii-clouds.png", normal="#F5F8FF", hover="#CFD9F7",
         accent="#6479B5", enter="#CFD9F7", background="#303B60", text="#26345B",
         opacity=244, roundness=.35),
    dict(id="luma_moonlit_peaks_v1", folder="moonlit_peaks_v1", name="Moonlit Peaks",
         art="moonlit-peaks.png", normal="#142338", hover="#344A65",
         accent="#A9C6E5", enter="#2B4D72", background="#0C172C", roundness=.09),
    dict(id="luma_ocean_reef_v1", folder="ocean_reef_v1", name="Ocean Reef",
         art="ocean-reef.png", normal="#0C303F", hover="#25545E",
         accent="#79D7DF", enter="#175463", background="#08232E", roundness=.28),
]


def rgb(value):
    return tuple(bytes.fromhex(value.removeprefix("#")))

def luminance(value):
    channels=[x/255 for x in rgb(value)]
    channels=[x/12.92 if x<=.04045 else ((x+.055)/1.055)**2.4 for x in channels]
    return sum(x*y for x,y in zip(channels,[.2126,.7152,.0722]))

def style_audit(records):
    items=[]
    for item in records:
        colors=item['colors'];alpha=item['key_opacity']/255
        backing=255 if luminance(colors['text'])>.5 else 0
        ratios=[]
        for state in ['normal','hover','enter']:
            composed='#'+''.join(f'{round(x*alpha+backing*(1-alpha)):02X}' for x in rgb(colors[state]))
            low,high=sorted([luminance(colors['text']),luminance(composed)])
            ratio=(high+.05)/(low+.05)
            assert ratio>=4.5,(item['name'],state,ratio)
            ratios.append(round(ratio,2))
        items.append(dict(name=item['name'],worst_case_key_text_contrast=ratios,
                          files=item['files'],key_roundness=item['key_roundness']))
        toolbar_fill=colors['background'] if luminance(colors['text'])<.5 else colors['normal']
        low,high=sorted([luminance('#FAFCFF'),luminance(toolbar_fill)])
        toolbar_ratio=(high+.05)/(low+.05)
        assert toolbar_ratio>=4.5,(item['name'],'toolbar',toolbar_ratio)
        items[-1]['toolbar_icon_contrast']=round(toolbar_ratio,2)
    (HERE/'STYLE_AUDIT.json').write_text(json.dumps(dict(themes=items,
        minimum_text_contrast=4.5,scope='Conservative key text contrast after alpha over worst backing; runtime review is separate'),indent=2),encoding='utf8')


def encoded(image, kind="PNG"):
    out = io.BytesIO()
    image.save(out, kind, **({"quality": 94, "subsampling": 0} if kind == "JPEG" else {}))
    return out.getvalue()


def key_image(size, fill, accent, roundness=.14, opacity=218, skin=None):
    image = Image.new("RGBA", size)
    draw = ImageDraw.Draw(image)
    inset = max(2, round(min(size) * .035))
    draw.rounded_rectangle((inset, inset, size[0]-inset-1, size[1]-inset-1),
                           radius=max(2, round(min(size)*roundness)),
                           fill=rgb(fill)+(opacity,), outline=rgb(accent)+(145,),
                           width=max(1, round(min(size)*.015)))
    if skin:
        # Native UI geometry: a glossy lower glow, double bevel and corner web.
        # Artwork remains untouched, and the middle of each key stays quiet.
        mask=image.getchannel('A');surface=Image.new('RGBA',size);paint=ImageDraw.Draw(surface)
        base=rgb(fill);glow=(11,76,145) if skin=='web_circuit' else (42,54,88)
        for y in range(size[1]):
            mix=.52*(y/max(1,size[1]-1))**2
            color=tuple(round(a*(1-mix)+b*mix) for a,b in zip(base,glow))
            paint.line((0,y,size[0],y),fill=color+(opacity,))
        surface.putalpha(mask);image=surface;draw=ImageDraw.Draw(image)
        width=max(1,round(min(size)*.015));box=(inset,inset,size[0]-inset-1,size[1]-inset-1)
        radius=max(2,round(min(size)*roundness))
        draw.rounded_rectangle(box,radius=radius,outline=rgb(accent)+(205,),width=width)
        bevel=inset+width+1
        draw.rounded_rectangle((bevel,bevel,size[0]-bevel-1,size[1]-bevel-1),radius=max(2,radius-width),outline=(157,193,243,62),width=1)
        reach=min(size)*.38;cx=inset+2;cy=inset+2
        ink=rgb(accent)+(65,)
        for angle in [0,25,50,75,90]:
            a=math.radians(angle);draw.line((cx,cy,cx+math.cos(a)*reach,cy+math.sin(a)*reach),fill=ink,width=1)
        for scale in [.4,.7,1]:
            r=reach*scale;draw.arc((cx-r,cy-r,cx+r,cy+r),0,90,fill=ink,width=1)
        # Highlights are outside the central label/glyph area.
        draw.line((size[0]*.24,inset+2,size[0]*.76,inset+2),fill=(212,227,255,72),width=1)
    return image


def preview(artwork, spec, font_bytes, icons):
    # Declarative English key layout for the catalog preview. Runtime captures
    # are separate evidence; these are not presented as Android screenshots.
    image = artwork.resize((720, 500), Image.Resampling.LANCZOS).convert("RGBA")
    overlay = Image.new("RGBA", image.size)
    draw = ImageDraw.Draw(overlay)
    font = ImageFont.truetype(io.BytesIO(font_bytes), 29)
    small = ImageFont.truetype(io.BytesIO(font_bytes), 21)
    draw.rectangle((0, 0, 720, 58), fill=rgb(spec["background"])+(232,))
    def icon(filename, x, y, size=30):
        with Image.open(io.BytesIO(icons[filename])) as original:
            image_icon = original.convert("RGBA")
            image_icon.thumbnail((size, size), Image.Resampling.LANCZOS)
        overlay.alpha_composite(image_icon, (round(x-image_icon.width/2), round(y-image_icon.height/2)))
    for index, filename in enumerate(["ic_ai_normal.png", "ic_sticker_normal.png", "ic_insta_font_normal.png",
                                      "ic_theme_normal.png", "ic_menu_normal.png", "ic_voice_normal.png"]):
        x = 60 + index*120
        draw.ellipse((x-19, 8, x+19, 46), fill=rgb(spec["background"] if "text" in spec else spec["normal"])+(245,),
                     outline=rgb(spec["accent"])+(180,), width=1)
        icon(filename, x, 27, 28)

    def key(x, y, width, label, special=False):
        fill = spec["enter"] if special else spec["normal"]
        if spec.get('skin'):
            overlay.alpha_composite(key_image((int(width)+1,87),fill,spec['accent'],spec.get('roundness',.14),spec.get('opacity',218),spec['skin']),(int(x),int(y)))
        else:draw.rounded_rectangle((x, y, x+width, y+86), radius=max(2,round(min(width,86)*spec.get("roundness",.14))),
                               fill=rgb(fill)+(spec.get("opacity",220),), outline=rgb(spec["accent"])+(155,), width=1)
        symbols = {"↑":"key_icon_shift.png", "⌫":"key_icon_backspace.png",
                   "☺":"key_icon_emoji.png", "↵":"key_icon_enter.png"}
        if label in symbols:
            icon(symbols[label], x+width/2, y+43, 32)
        else:
            draw.text((x+width/2, y+43), label, font=font if len(label)<3 else small,
                      fill=spec.get("text","#FAFCFF"), anchor="mm")

    for row, (letters, left) in enumerate([("qwertyuiop", 8), ("asdfghjkl", 44)]):
        for index, char in enumerate(letters):
            key(left+index*71, 70+row*101, 63, char)
    key(8, 272, 80, "↑")
    for index, char in enumerate("zxcvbnm"):
        key(96+index*75, 272, 67, char)
    key(629, 272, 83, "⌫")
    x = 8
    for width, label, special in [(92, "?123", False), (42, ",", False),
                                   (59, "☺", False), (350, "English", False),
                                   (42, ".", False), (79, "↵", True)]:
        key(x, 373, width, label, special)
        x += width+8
    return Image.alpha_composite(image, overlay).convert("RGB")


def build(source):
    with zipfile.ZipFile(source) as archive:
        baseline = {n: archive.read(n) for n in archive.namelist() if not n.endswith("/")}
    assert len(baseline) == 82 and "Default/data.json" in baseline
    packs = HERE/"packs"; packs.mkdir(exist_ok=True)
    previews = HERE/"previews"; previews.mkdir(exist_ok=True)
    records = []
    for spec in SPECS:
        files = {n.replace("Default/", spec["folder"]+"/", 1): data for n, data in baseline.items()}
        prefix = spec["folder"]+"/"
        model = json.loads(files[prefix+"data.json"])
        model["theme_name"] = spec["folder"]
        model["theme_type"] = "online_theme"
        text=spec.get("text","#FAFCFF")
        model["keyboard_key_data"].update(key_font_color=text, num_pad_key_bg_color=spec["normal"],
            num_pad_function_key_bg_color=spec["enter"], key_popup_text_color=text,
            symbol_popup_bg_color=spec["normal"], symbol_popup_text_color=text,
            symbol_popup_hover_bg=spec["hover"])
        model["keyboard_color_data"].update(background_color=spec["background"],
            selected_item_tint=spec["accent"], unselected_item_tint="#FAFCFF",
            primary_color=spec["enter"],
            # MainKeyboardView uses secondary_color for toolbar button fills;
            # its white icons are independent of the ordinary key glyphs.
            secondary_color=spec["background"] if "text" in spec else spec["normal"],
            secondary_varient=spec["background"], stroke_color=spec["accent"])
        model["keyboard_suggestion_data"].update(suggestion_text_color="#FAFCFF",
            suggestion_hover_bg_color=spec["hover"], suggestion_divider_color=spec["accent"])
        model["keyboard_topbar_data"].update(main_topbar_bg_type="color",
            main_topbar_bg=spec["background"], convienent_topbar_bg_type="color",
            convienent_topbar_bg=spec["background"])
        model["keyboard_swipe_data"]["keyboard_swipe_path_color"] = spec["accent"]
        files[prefix+"data.json"] = (json.dumps(model, indent=2)+"\n").encode()
        # Preserve native glyph shapes/alpha; light key caps need dark glyphs.
        # This is deterministic UI asset rendering, never a wallpaper edit.
        if "text" in spec:
            for name,data in list(files.items()):
                if Path(name).name.startswith("key_icon_") and name.endswith(".png"):
                    with Image.open(io.BytesIO(data)) as original:
                        icon=Image.new("RGBA",original.size,rgb(text)+(255,))
                        icon.putalpha(original.convert("RGBA").getchannel("A"))
                        files[name]=encoded(icon)
        art_file = HERE/"artwork"/spec["art"]
        with Image.open(art_file) as original:
            artwork = original.convert("RGB")
            background = encoded(artwork, "JPEG")
            thumb = encoded(preview(artwork, spec, files[prefix+"Roboto-Regular.ttf"],
                {Path(n).name:data for n,data in files.items() if "/key/drawable/" in n}), "JPEG")
        for name, data in list(files.items()):
            leaf = Path(name).name
            if leaf == "main_background.jpg":
                files[name] = background
            elif "/key/" in name and (leaf.endswith("_normal.png") or leaf.endswith("_hover.png")
                                      or leaf in ["normal_key.png", "hover_key.png", "key_popup.png", "symbol_popup_hover_bg.png"]):
                if leaf.startswith("ic_"): continue
                with Image.open(io.BytesIO(data)) as old:
                    fill = spec["hover"] if "hover" in leaf else spec["enter"] if leaf.startswith("enter_") else spec["normal"]
                    files[name] = encoded(key_image(old.size, fill, spec["accent"],
                        spec.get("roundness",.14),spec.get("opacity",218),spec.get('skin')))
        files[prefix+"bigPreview.jpg"] = thumb
        files[prefix+"smallPreview.jpg"] = thumb
        preview_name = hashlib.sha256(thumb).hexdigest()+".jpg"
        (previews/preview_name).write_bytes(thumb)
        buffer = io.BytesIO()
        with zipfile.ZipFile(buffer, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as archive:
            for name, data in sorted(files.items()):
                info = zipfile.ZipInfo(name, (2026, 10, 29, 0, 0, 0))
                info.compress_type = zipfile.ZIP_DEFLATED
                info.external_attr = 0o100644 << 16
                archive.writestr(info, data)
        filename = spec["folder"]+".zip"
        payload = buffer.getvalue(); (packs/filename).write_bytes(payload)
        records.append(dict(id=spec["id"], name=spec["name"], folder=spec["folder"],
            asset="owned_themes/"+filename, sha256=hashlib.sha256(payload).hexdigest(),
            bytes=len(payload), files=len(files), preview=preview_name,
            preview_sha256=hashlib.sha256(thumb).hexdigest(),
            artwork="artwork/"+spec["art"], artwork_sha256=hashlib.sha256(art_file.read_bytes()).hexdigest(),
            colors={**{key:spec[key] for key in ["normal", "hover", "accent", "enter", "background"]},
                    "text":text}, key_roundness=spec.get("roundness",.14), key_opacity=spec.get("opacity",218)))
        if spec.get('skin'):records[-1]['key_skin']=spec['skin']
    result = dict(category_id="luma_my_themes", category_name="My Themes", themes=records,
                  template_sha256=hashlib.sha256(source.read_bytes()).hexdigest(),
                  preview_scope="Native keyboard UI rendered from theme colors; runtime captures are separate",
                  runtime_verified=False)
    (HERE/"themes.json").write_text(json.dumps(result, indent=2), encoding="utf8")
    style_audit(records)
    print(json.dumps(result, indent=2))


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--source", type=Path, required=True)
    build(parser.parse_args().source)
