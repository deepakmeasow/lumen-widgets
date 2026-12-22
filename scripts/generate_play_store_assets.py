#!/usr/bin/env python3
"""Generates all high-resolution Google Play Store publishing graphics for Lumen Widgets."""

import math
import os
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "play-store" / "assets"
PHONE_DIR = ASSETS / "phone_screenshots"
TABLET_DIR = ASSETS / "tablet_screenshots"

for d in (ASSETS, PHONE_DIR, TABLET_DIR):
    d.mkdir(parents=True, exist_ok=True)

FONT_BOLD = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
FONT_REG = "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
FONT_MONO = "/usr/share/fonts/truetype/dejavu/DejaVuSansMono-Bold.ttf"


def font(size: int, bold: bool = False, mono: bool = False) -> ImageFont.FreeTypeFont:
    path = FONT_MONO if mono else (FONT_BOLD if bold else FONT_REG)
    return ImageFont.truetype(path, size)


def linear_gradient(w: int, h: int, c1, c2, c3=None, diag=True) -> Image.Image:
    base = Image.new("RGBA", (w, h))
    px = base.load()
    for y in range(h):
        for x in range(w):
            t = (0.55 * (x / max(1, w - 1)) + 0.45 * (y / max(1, h - 1))) if diag else (y / max(1, h - 1))
            if c3 is None:
                r = int(c1[0] + (c2[0] - c1[0]) * t)
                g = int(c1[1] + (c2[1] - c1[1]) * t)
                b = int(c1[2] + (c2[2] - c1[2]) * t)
            else:
                if t < 0.5:
                    u = t * 2
                    r = int(c1[0] + (c2[0] - c1[0]) * u)
                    g = int(c1[1] + (c2[1] - c1[1]) * u)
                    b = int(c1[2] + (c2[2] - c1[2]) * u)
                else:
                    u = (t - 0.5) * 2
                    r = int(c2[0] + (c3[0] - c2[0]) * u)
                    g = int(c2[1] + (c3[1] - c2[1]) * u)
                    b = int(c2[2] + (c3[2] - c2[2]) * u)
            px[x, y] = (r, g, b, 255)
    return base


def add_glow(img: Image.Image, cx: int, cy: int, radius: int, color: tuple, alpha: int = 120):
    overlay = Image.new("RGBA", img.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(overlay)
    d.ellipse([cx - radius, cy - radius, cx + radius, cy + radius], fill=(*color, alpha))
    overlay = overlay.filter(ImageFilter.GaussianBlur(radius=radius * 0.55))
    img.alpha_composite(overlay)



def draw_translucent_pill(img: Image.Image, box, radius: int, fill_rgba, outline_rgba=None, width=1):
    ov = Image.new("RGBA", img.size, (0, 0, 0, 0))
    ImageDraw.Draw(ov).rounded_rectangle(box, radius=radius, fill=fill_rgba, outline=outline_rgba, width=width)
    img.alpha_composite(ov)


def draw_spark(draw: ImageDraw.ImageDraw, cx: float, cy: float, r: float, fill):
    pts = []
    steps = 64
    for i in range(steps):
        a = (2 * math.pi * i) / steps
        # Astroid-like 4-point Gemini star
        ca, sa = math.cos(a), math.sin(a)
        x = cx + r * (ca ** 3 if abs(ca) > 0 else 0) + r * 0.14 * ca
        y = cy + r * (sa ** 3 if abs(sa) > 0 else 0) + r * 0.14 * sa
        pts.append((x, y))
    draw.polygon(pts, fill=fill)


def rounded_rect_gradient(w, h, radius, c1, c2, border_color=None, border_w=2):
    grad = linear_gradient(w, h, c1, c2)
    mask = Image.new("L", (w, h), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, w - 1, h - 1], radius=radius, fill=255)
    out = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    out.paste(grad, (0, 0), mask)
    if border_color:
        ImageDraw.Draw(out).rounded_rectangle(
            [border_w // 2, border_w // 2, w - 1 - border_w // 2, h - 1 - border_w // 2],
            radius=radius,
            outline=border_color,
            width=border_w,
        )
    return out


def make_app_icon_canvas(size: int, monochrome: bool = False) -> Image.Image:
    s = size * 2  # 2x supersampling
    if monochrome:
        img = Image.new("RGBA", (s, s), (225, 232, 248, 255))
        fg = (24, 28, 44, 255)
        d = ImageDraw.Draw(img)
        pad = int(s * 0.22)
        gap = int(s * 0.045)
        mid_x = int(s * 0.57)
        # Top-left square
        d.rounded_rectangle([pad, pad, mid_x, int(s * 0.56)], radius=int(s * 0.06), fill=fg)
        draw_spark(d, (pad + mid_x) / 2, (pad + s * 0.56) / 2, s * 0.10, (225, 232, 248, 255))
        # Top-right
        d.rounded_rectangle([mid_x + gap, pad, s - pad, int(s * 0.44)], radius=int(s * 0.06), fill=fg)
        # Bottom-left pill
        d.rounded_rectangle([pad, int(s * 0.56) + gap, mid_x, s - pad], radius=int(s * 0.06), fill=fg)
        # Bottom-right tall
        d.rounded_rectangle([mid_x + gap, int(s * 0.44) + gap, s - pad, s - pad], radius=int(s * 0.06), fill=fg)
        return img.resize((size, size), Image.Resampling.LANCZOS)

    img = linear_gradient(s, s, (11, 16, 36), (26, 22, 74), (48, 25, 96))
    add_glow(img, int(s * 0.20), int(s * 0.18), int(s * 0.42), (34, 211, 238), 115)
    add_glow(img, int(s * 0.84), int(s * 0.86), int(s * 0.46), (168, 85, 247), 130)
    add_glow(img, int(s * 0.72), int(s * 0.28), int(s * 0.28), (99, 102, 241), 85)

    pad = int(s * 0.19)
    gap = int(s * 0.045)
    mid_x = int(s * 0.575)
    mid_y_l = int(s * 0.575)
    mid_y_r = int(s * 0.44)
    rad = int(s * 0.062)

    # Shadow layer
    shadow = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    sd = ImageDraw.Draw(shadow)
    sd.rounded_rectangle([pad, pad + 18, mid_x, mid_y_l + 18], radius=rad, fill=(0, 0, 0, 95))
    sd.rounded_rectangle([mid_x + gap, pad + 18, s - pad, mid_y_r + 18], radius=rad, fill=(0, 0, 0, 95))
    sd.rounded_rectangle([pad, mid_y_l + gap + 18, mid_x, s - pad + 18], radius=rad, fill=(0, 0, 0, 95))
    sd.rounded_rectangle([mid_x + gap, mid_y_r + gap + 18, s - pad, s - pad + 18], radius=rad, fill=(0, 0, 0, 95))
    shadow = shadow.filter(ImageFilter.GaussianBlur(24))
    img.alpha_composite(shadow)

    # Top-left frosted glass tile
    tl_w, tl_h = mid_x - pad, mid_y_l - pad
    tl = Image.new("RGBA", (tl_w, tl_h), (0, 0, 0, 0))
    td = ImageDraw.Draw(tl)
    td.rounded_rectangle([0, 0, tl_w - 1, tl_h - 1], radius=rad, fill=(235, 245, 255, 62), outline=(255, 255, 255, 165), width=4)
    draw_spark(td, tl_w / 2, tl_h / 2, tl_w * 0.30, (255, 255, 255, 255))
    img.alpha_composite(tl, (pad, pad))

    # Top-right cyan->indigo tile
    tr_w, tr_h = (s - pad) - (mid_x + gap), mid_y_r - pad
    tr = rounded_rect_gradient(tr_w, tr_h, rad, (34, 211, 238), (129, 140, 248), (255, 255, 255, 120), 3)
    img.alpha_composite(tr, (mid_x + gap, pad))

    # Bottom-left crisp alabaster pill
    d = ImageDraw.Draw(img)
    bl_top = mid_y_l + gap
    d.rounded_rectangle([pad, bl_top, mid_x, s - pad], radius=rad, fill=(248, 250, 255, 242))
    cy_bl = (bl_top + (s - pad)) // 2
    dot_r = int(s * 0.032)
    d.ellipse([pad + int(s * 0.055) - dot_r, cy_bl - dot_r, pad + int(s * 0.055) + dot_r, cy_bl + dot_r], fill=(91, 92, 230, 255))
    d.rounded_rectangle([pad + int(s * 0.115), cy_bl - 10, mid_x - int(s * 0.05), cy_bl + 10], radius=10, fill=(30, 27, 75, 90))

    # Bottom-right violet->rose radiant tile
    br_top = mid_y_r + gap
    br_w, br_h = (s - pad) - (mid_x + gap), (s - pad) - br_top
    br = rounded_rect_gradient(br_w, br_h, rad, (167, 139, 250), (244, 114, 182), (255, 255, 255, 120), 3)
    img.alpha_composite(br, (mid_x + gap, br_top))
    # Subtle micro lines inside tall tile
    bd = ImageDraw.Draw(img)
    bx0 = mid_x + gap + int(br_w * 0.22)
    bx1 = s - pad - int(br_w * 0.22)
    bd.rounded_rectangle([bx0, br_top + int(br_h * 0.30), bx1, br_top + int(br_h * 0.37)], radius=8, fill=(255, 255, 255, 210))
    bd.rounded_rectangle([bx0, br_top + int(br_h * 0.46), bx0 + int((bx1 - bx0) * 0.72), br_top + int(br_h * 0.52)], radius=7, fill=(255, 255, 255, 135))
    bd.rounded_rectangle([bx0, br_top + int(br_h * 0.60), bx1, br_top + int(br_h * 0.66)], radius=7, fill=(255, 255, 255, 135))

    return img.resize((size, size), Image.Resampling.LANCZOS)


def generate_app_icon():
    icon = make_app_icon_canvas(512).convert("RGB")
    icon.save(ASSETS / "app_icon_512.png", "PNG", optimize=True)


def generate_adaptive_preview():
    w, h = 1200, 420
    bg = linear_gradient(w, h, (13, 16, 28), (20, 22, 42))
    d = ImageDraw.Draw(bg)
    d.text((54, 34), "ADAPTIVE ICON VARIANTS  ·  ANDROID 13–16", font=font(20, True), fill=(158, 168, 206))

    base = make_app_icon_canvas(220)
    mono = make_app_icon_canvas(220, monochrome=True)
    specs = [
        ("Circle", base, "circle"),
        ("Squircle", base, "squircle"),
        ("Rounded Square", base, "round"),
        ("Themed Mono", mono, "circle"),
    ]
    xs = [95, 365, 635, 905]
    for (label, src, shape), x in zip(specs, xs):
        mask = Image.new("L", (220, 220), 0)
        md = ImageDraw.Draw(mask)
        if shape == "circle":
            md.ellipse([0, 0, 219, 219], fill=255)
        elif shape == "squircle":
            md.rounded_rectangle([0, 0, 219, 219], radius=68, fill=255)
        else:
            md.rounded_rectangle([0, 0, 219, 219], radius=44, fill=255)
        bg.paste(src, (x, 100), mask)
        tw = d.textlength(label, font=font(20, True))
        d.text((x + (220 - tw) / 2, 344), label, font=font(20, True), fill=(230, 235, 252))
    bg.convert("RGB").save(ASSETS / "adaptive_icon_preview.png", "PNG")


def draw_widget_card(canvas: Image.Image, x: int, y: int, w: int, h: int, theme: str, kind: str, data: dict):
    themes = {
        "glass": ((38, 52, 92, 222), (18, 25, 48, 222), (125, 160, 225, 145), (245, 248, 255), (178, 194, 226), (56, 189, 248), (44, 60, 104, 180)),
        "aurora": ((30, 19, 82, 246), (18, 48, 86, 246), (140, 114, 255, 155), (246, 244, 255), (195, 183, 242), (34, 211, 238), (46, 33, 105, 195)),
        "obsidian": ((20, 20, 24, 252), (16, 16, 20, 252), (62, 62, 74, 210), (247, 247, 250), (152, 152, 168), (255, 77, 79), (32, 32, 38, 245)),
        "paper": ((247, 242, 233, 255), (243, 237, 226, 255), (218, 208, 192, 255), (30, 27, 23), (112, 103, 88), (194, 65, 12), (255, 252, 246, 255)),
        "material": ((236, 240, 252, 250), (226, 232, 249, 250), (206, 214, 240, 255), (20, 24, 43), (84, 94, 126), (79, 82, 214), (255, 255, 255, 245)),
        "amoled": ((0, 0, 0, 255), (4, 6, 8, 255), (46, 50, 60, 255), (255, 255, 255), (142, 148, 162), (16, 185, 129), (16, 18, 22, 255)),
    }
    c1, c2, border, ptxt, stxt, accent, chip_bg = themes[theme]
    rad = 34 if theme == "material" else 30

    # Soft drop shadow
    sh = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    ImageDraw.Draw(sh).rounded_rectangle([x + 6, y + 14, x + w + 6, y + h + 14], radius=rad, fill=(0, 0, 0, 90))
    sh = sh.filter(ImageFilter.GaussianBlur(18))
    canvas.alpha_composite(sh)

    card = rounded_rect_gradient(w, h, rad, c1[:3], c2[:3], border, 2)
    # Apply opacity for glass
    if c1[3] < 255:
        alpha = card.split()[3].point(lambda a: int(a * (c1[3] / 255.0)))
        card.putalpha(alpha)

    d = ImageDraw.Draw(card)
    pad = 28

    if kind == "pill":
        compact = w < 520
        ic_sz = 46 if compact else 56
        h_font = font(19 if compact else 24, True)
        s_font = font(15 if compact else 18, False)
        b_font = font(18 if compact else 22, True)
        d.rounded_rectangle([pad, (h - ic_sz) // 2, pad + ic_sz, (h + ic_sz) // 2], radius=15 if compact else 18, fill=accent)
        draw_spark(d, pad + ic_sz / 2, h / 2, 13 if compact else 16, (255, 255, 255) if theme != "glass" else (8, 28, 44))
        d.text((pad + ic_sz + 16, h // 2 - 22), data["headline"], font=h_font, fill=ptxt)
        d.text((pad + ic_sz + 16, h // 2 + 5), data["summary"], font=s_font, fill=stxt)
        badge_w = 92 if compact else 112
        bx = w - pad - badge_w
        d.rounded_rectangle([bx, (h - 46) // 2, w - pad, (h + 46) // 2], radius=15, fill=chip_bg)
        tw = d.textlength(data["metric"], font=b_font)
        d.text((bx + (badge_w - tw) / 2, h // 2 - 12), data["metric"], font=b_font, fill=accent)

    elif kind == "square":
        draw_spark(d, pad + 11, pad + 12, 11, accent)
        d.text((pad + 30, pad + 2), data["label"], font=font(16, True), fill=stxt)
        d.text((pad, pad + 42), data["metric"], font=font(60, True), fill=ptxt)
        d.text((pad, pad + 122), data["headline"], font=font(22, True), fill=ptxt)
        d.text((pad, pad + 156), data["summary"], font=font(17, False), fill=stxt)
        # Source pill
        d.rounded_rectangle([pad, h - pad - 34, pad + 118, h - pad], radius=12, fill=chip_bg)
        d.text((pad + 16, h - pad - 27), data.get("tag", "System"), font=font(15, True), fill=accent)
        d.text((w - pad - 56, h - pad - 26), data.get("time", "09:41"), font=font(15, False), fill=stxt)

    elif kind == "brief":
        draw_spark(d, pad + 11, pad + 12, 11, accent)
        d.text((pad + 30, pad + 2), data.get("label", "GEMINI BRIEF"), font=font(16, True), fill=accent)
        d.text((w - pad - 60, pad + 2), data.get("time", "09:41"), font=font(16, False), fill=stxt)
        d.text((pad, pad + 40), data["headline"], font=font(30, True), fill=ptxt)
        d.text((pad, pad + 82), data["summary"], font=font(19, False), fill=stxt)
        # Right KPI box
        kw, kh = 148, 92
        kx = w - pad - kw
        d.rounded_rectangle([kx, pad + 38, w - pad, pad + 38 + kh], radius=22, fill=chip_bg)
        tw = d.textlength(data["metric"], font=font(32, True))
        d.text((kx + (kw - tw) / 2, pad + 52), data["metric"], font=font(32, True), fill=ptxt)
        lw = d.textlength(data["metricLabel"], font=font(13, True))
        d.text((kx + (kw - lw) / 2, pad + 96), data["metricLabel"], font=font(13, True), fill=accent)
        # Bottom chips
        chips = data.get("chips", [])
        if chips:
            cw = (w - 2 * pad - 14) // 2
            for i, ch in enumerate(chips[:2]):
                cx0 = pad + i * (cw + 14)
                d.rounded_rectangle([cx0, h - pad - 48, cx0 + cw, h - pad], radius=16, fill=chip_bg)
                d.text((cx0 + 18, h - pad - 35), ch, font=font(17, True), fill=ptxt)

    elif kind == "hub":
        draw_spark(d, pad + 11, pad + 12, 11, accent)
        d.text((pad + 30, pad + 2), data.get("label", "BENTO COMMAND HUB"), font=font(16, True), fill=accent)
        d.text((w - pad - 60, pad + 2), data.get("time", "09:41"), font=font(16, False), fill=stxt)
        d.text((pad, pad + 36), data["headline"], font=font(30, True), fill=ptxt)
        d.text((pad, pad + 78), data["summary"], font=font(18, False), fill=stxt)
        # 2 KPI tiles
        kw = (w - 2 * pad - 16) // 2
        ky = pad + 122
        for i, (ml, mv, col) in enumerate([(data["m1l"], data["m1v"], accent), (data["m2l"], data["m2v"], ptxt)]):
            kx = pad + i * (kw + 16)
            d.rounded_rectangle([kx, ky, kx + kw, ky + 96], radius=22, fill=chip_bg)
            d.text((kx + 20, ky + 16), ml, font=font(14, True), fill=stxt)
            d.text((kx + 20, ky + 42), mv, font=font(34, True), fill=col)
        # Rows
        ry = ky + 116
        for idx, (title, meta, prio) in enumerate(data.get("rows", [])[:3]):
            d.rounded_rectangle([pad, ry, w - pad, ry + 54], radius=16, fill=chip_bg)
            dot = (244, 63, 94) if prio == "H" else (accent if prio == "M" else stxt)
            d.ellipse([pad + 18, ry + 20, pad + 32, ry + 34], fill=dot)
            d.text((pad + 46, ry + 15), title, font=font(19, True), fill=ptxt)
            mw = d.textlength(meta, font=font(16, False))
            d.text((w - pad - 18 - mw, ry + 17), meta, font=font(16, False), fill=stxt)
            ry += 66

    elif kind == "focus":
        d.ellipse([pad, pad + 4, pad + 14, pad + 18], fill=accent)
        d.text((pad + 26, pad), data["headline"], font=font(24, True), fill=ptxt)
        ry = pad + 52
        for idx, (title, tag, prio) in enumerate(data.get("rows", [])[:3]):
            d.rounded_rectangle([pad, ry, w - pad, ry + 62], radius=18, fill=chip_bg)
            col = (244, 63, 94) if prio == "H" else (accent if prio == "M" else stxt)
            d.text((pad + 18, ry + 19), f"0{idx+1}", font=font(19, True), fill=col)
            d.text((pad + 62, ry + 18), title, font=font(20, True), fill=ptxt)
            tw = d.textlength(tag, font=font(16, True))
            d.text((w - pad - 18 - tw, ry + 21), tag, font=font(16, True), fill=stxt)
            ry += 76

    canvas.alpha_composite(card, (x, y))


def generate_feature_graphic():
    w, h = 1024, 500
    bg = linear_gradient(w, h, (10, 14, 30), (24, 20, 62), (14, 38, 66))
    add_glow(bg, 160, 120, 260, (34, 211, 238), 80)
    add_glow(bg, 860, 400, 300, (168, 85, 247), 95)

    # Left typography block
    icon = make_app_icon_canvas(86)
    bg.alpha_composite(icon, (58, 72))

    d = ImageDraw.Draw(bg)
    draw_translucent_pill(bg, [58, 186, 294, 224], 19, (56, 189, 248, 38), (56, 189, 248, 165), 1)
    d = ImageDraw.Draw(bg)
    d.text((76, 196), "POWERED BY GEMINI AI", font=font(15, True), fill=(125, 211, 252))

    d.text((58, 246), "Lumen Widgets", font=font(52, True), fill=(255, 255, 255))
    d.text((58, 316), "Smart Android widgets distilled from", font=font(22, False), fill=(200, 210, 236))
    d.text((58, 348), "notifications, settings & app APIs.", font=font(22, False), fill=(200, 210, 236))

    pills = ["6 Themes", "5 Layouts", "OTP Scrubber"]
    px = 58
    for p in pills:
        pw = int(d.textlength(p, font=font(15, True))) + 28
        draw_translucent_pill(bg, [px, 402, px + pw, 438], 18, (255, 255, 255, 30), (255, 255, 255, 95), 1)
        d = ImageDraw.Draw(bg)
        d.text((px + 14, 411), p, font=font(15, True), fill=(242, 246, 255))
        px += pw + 10

    # Render right showcase widgets at high resolution then scale cleanly with LANCZOS
    panel = Image.new("RGBA", (860, 820), (0, 0, 0, 0))
    draw_widget_card(panel, 20, 20, 820, 260, "aurora", "brief", {
        "label": "GEMINI BRIEF",
        "time": "09:41",
        "headline": "2 Key Meetings Today",
        "summary": "PR #48 approved · 84% Wi-Fi",
        "metric": "25m",
        "metricLabel": "NEXT MTG",
        "chips": ["Design Sync · 10:00", "Home AC · 22°C"],
    })
    draw_widget_card(panel, 60, 316, 780, 150, "glass", "pill", {
        "headline": "Calm Focus Window",
        "summary": "DND Priority · Lo-Fi playing",
        "metric": "84%",
    })
    draw_widget_card(panel, 20, 502, 820, 150, "obsidian", "pill", {
        "headline": "Build #142 Passed",
        "summary": "GitHub API · Staging green",
        "metric": "99.9%",
    })
    draw_widget_card(panel, 100, 686, 740, 118, "material", "pill", {
        "headline": "Morning Alarm Set",
        "summary": "Wed · Gentle Wake",
        "metric": "07:00",
    })
    panel_scaled = panel.resize((448, 427), Image.Resampling.LANCZOS)
    bg.alpha_composite(panel_scaled, (538, 38))

    bg.convert("RGB").save(ASSETS / "feature_graphic_1024x500.png", "PNG", optimize=True)


def make_phone_frame(w: int, h: int, badge: str, title: str, subtitle: str, bg_colors, body_fn):
    img = linear_gradient(w, h, *bg_colors)
    add_glow(img, int(w * 0.2), int(h * 0.14), 340, (56, 189, 248), 65)
    add_glow(img, int(w * 0.85), int(h * 0.78), 420, (168, 85, 247), 78)

    d = ImageDraw.Draw(img)
    # Top marketing header
    bw = int(d.textlength(badge, font=font(20, True))) + 46
    bx = (w - bw) // 2
    draw_translucent_pill(img, [bx, 76, bx + bw, 122], 23, (56, 189, 248, 38), (125, 211, 252, 165), 2)
    d = ImageDraw.Draw(img)
    d.text((bx + 23, 88), badge, font=font(20, True), fill=(186, 230, 253))

    # Centered title
    lines = title.split("\n")
    ty = 152
    for ln in lines:
        tw = d.textlength(ln, font=font(56, True))
        d.text(((w - tw) / 2, ty), ln, font=font(56, True), fill=(255, 255, 255))
        ty += 68

    sw = d.textlength(subtitle, font=font(25, False))
    d.text(((w - sw) / 2, ty + 14), subtitle, font=font(25, False), fill=(203, 213, 240))

    # Phone bezel
    px0, py0, pw, ph = 90, 392, w - 180, h - 432
    sh = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    ImageDraw.Draw(sh).rounded_rectangle([px0, py0 + 24, px0 + pw, py0 + ph + 24], radius=68, fill=(0, 0, 0, 120))
    sh = sh.filter(ImageFilter.GaussianBlur(28))
    img.alpha_composite(sh)

    d.rounded_rectangle([px0, py0, px0 + pw, py0 + ph], radius=64, fill=(14, 16, 26, 255), outline=(92, 102, 138, 175), width=4)

    # Inner screen canvas
    sx, sy, sw_in, sh_in = px0 + 20, py0 + 20, pw - 40, ph - 40
    screen = linear_gradient(sw_in, sh_in, (15, 19, 34), (24, 24, 52), (16, 30, 50))
    sd = ImageDraw.Draw(screen)
    # Status bar
    sd.text((40, 26), "09:41", font=font(21, True), fill=(240, 244, 255))
    sd.ellipse([sw_in // 2 - 14, 24, sw_in // 2 + 14, 52], fill=(0, 0, 0))
    sd.text((sw_in - 135, 26), "5G  84%", font=font(19, True), fill=(240, 244, 255))

    body_fn(screen, sw_in, sh_in)

    mask = Image.new("L", (sw_in, sh_in), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, sw_in - 1, sh_in - 1], radius=48, fill=255)
    img.paste(screen, (sx, sy), mask)
    return img.convert("RGB")


def generate_phone_screenshots():
    # 01 Hero
    def b1(s, w, h):
        add_glow(s, int(w * 0.78), 260, 260, (56, 189, 248), 75)
        add_glow(s, int(w * 0.2), 920, 320, (168, 85, 247), 85)
        sd = ImageDraw.Draw(s)
        sd.text((44, 96), "Tuesday, Dec 22", font=font(24, False), fill=(195, 208, 240))
        sd.text((44, 130), "09:41", font=font(96, True), fill=(255, 255, 255))

        draw_widget_card(s, 36, 270, w - 72, 240, "glass", "brief", {
            "label": "GEMINI BRIEF",
            "time": "09:41",
            "headline": "Calm Morning Ahead",
            "summary": "Design Sync in 25m · 1 urgent PR review",
            "metric": "25m",
            "metricLabel": "NEXT MTG",
            "chips": ["Room B · 10:00 AM", "Home AC 22°C · API"],
        })
        draw_widget_card(s, 36, 540, (w - 92) // 2, 280, "aurora", "square", {
            "label": "BATTERY",
            "metric": "84%",
            "headline": "Healthy · 29°C",
            "summary": "Wi-Fi 6 · DND Off",
            "tag": "System",
            "time": "Live",
        })
        draw_widget_card(s, 36 + (w - 92) // 2 + 20, 540, (w - 92) // 2, 280, "obsidian", "square", {
            "label": "ALARM",
            "metric": "07:00",
            "headline": "Wed Morning",
            "summary": "Silent auto-toggle",
            "tag": "Calendar",
            "time": "Synced",
        })
        draw_widget_card(s, 36, 850, w - 72, 118, "material", "pill", {
            "headline": "Now Playing · Midnight City",
            "summary": "M83 · MediaSession API",
            "metric": "Playing",
        })
        draw_widget_card(s, 36, 996, w - 72, 310, "amoled", "focus", {
            "headline": "PRIORITY RADAR (3)",
            "rows": [
                ("Maya: Launch deck ready", "Notif", "H"),
                ("Staging deploy passed", "API", "M"),
                ("Evening workout reminder", "Calendar", "L"),
            ],
        })

    make_phone_frame(
        1080, 1920, "AI CONTEXT WIDGETS", "Widgets That\nThink For You",
        "Powered by Gemini, notifications, settings & APIs",
        ((10, 14, 30), (26, 21, 68), (14, 38, 66)), b1
    ).save(PHONE_DIR / "01_hero_ai_widgets.png")

    # 02 Style Gallery
    def b2(s, w, h):
        sd = ImageDraw.Draw(s)
        sd.text((40, 88), "6 Curated Design Themes", font=font(34, True), fill=(255, 255, 255))
        themes_data = [
            ("material", "Material You · Dynamic Palette", "Adaptive wallpaper tones", "84%"),
            ("glass", "Frosted Glass · Specular Depth", "Translucent layered sheen", "25m"),
            ("obsidian", "Obsidian Mono · Tactile Dot", "High-contrast Swiss layout", "3 Due"),
            ("paper", "Editorial Paper · Alabaster", "Warm minimalist typography", "24°C"),
            ("aurora", "Aurora Glow · Twilight Indigo", "Vibrant luminous accents", "2h 14m"),
            ("amoled", "AMOLED Stealth · True Black", "Zero-pixel battery saver", "99.9%"),
        ]
        y = 160
        for th, hl, sm, mt in themes_data:
            draw_widget_card(s, 36, y, w - 72, 162, th, "pill", {"headline": hl, "summary": sm, "metric": mt})
            y += 188

    make_phone_frame(
        1080, 1920, "PAID-GRADE AESTHETICS", "Six Iconic\nDesign Styles",
        "Material You, Glass, Obsidian, Paper, Aurora & AMOLED",
        ((12, 16, 36), (36, 18, 68), (18, 30, 56)), b2
    ).save(PHONE_DIR / "02_style_gallery.png")

    # 03 Context Sources
    def b3(s, w, h):
        sd = ImageDraw.Draw(s)
        sd.text((40, 88), "Context Sources", font=font(36, True), fill=(255, 255, 255))
        sd.text((40, 134), "Opt-in, local-first permissions", font=font(20, False), fill=(170, 184, 218))
        cards = [
            ("Notification & Media Listener", "ACTIVE", "Approved apps + Now Playing • OTPs blocked", (16, 185, 129)),
            ("System Settings & Telemetry", "ACTIVE", "Battery, temp, Wi-Fi, DND, alarm, RAM, storage", (56, 189, 248)),
            ("Calendar Content Provider API", "ACTIVE", "Next 24h events & meeting countdowns", (167, 139, 250)),
            ("Usage Stats API (Screen Time)", "OPTIONAL", "Daily screen time & top-app focus balance", (251, 191, 36)),
            ("Custom REST / App JSON APIs", "2 LIVE", "Open-Meteo Weather, Home Assistant, GitHub", (34, 211, 238)),
            ("Tasker / MacroDroid Bridge", "READY", "ACTION_PUSH_CONTEXT public Broadcast API", (244, 114, 182)),
        ]
        y = 195
        for name, pill, desc, col in cards:
            sd.rounded_rectangle([36, y, w - 36, y + 148], radius=28, fill=(28, 35, 58), outline=(72, 86, 132), width=2)
            sd.text((64, y + 28), name, font=font(24, True), fill=(255, 255, 255))
            pw = int(sd.textlength(pill, font=font(15, True))) + 28
            draw_translucent_pill(s, [w - 64 - pw, y + 24, w - 64, y + 58], 14, (*col, 44), (*col, 210), 2)
            sd = ImageDraw.Draw(s)
            sd.text((w - 64 - pw + 14, y + 32), pill, font=font(15, True), fill=col)
            sd.text((64, y + 80), desc, font=font(19, False), fill=(182, 194, 224))
            y += 174

    make_phone_frame(
        1080, 1920, "DEEP ANDROID INTEGRATION", "Unify Every\nLive Signal",
        "Notifications, system settings, calendar & app APIs",
        ((10, 18, 36), (14, 42, 66), (26, 22, 64)), b3
    ).save(PHONE_DIR / "03_context_sources.png")

    # 04 Prompt Studio
    def b4(s, w, h):
        sd = ImageDraw.Draw(s)
        sd.text((40, 88), "Edit Widget", font=font(36, True), fill=(255, 255, 255))
        draw_widget_card(s, 36, 160, w - 72, 240, "aurora", "brief", {
            "label": "GEMINI BRIEF · LIVE",
            "time": "09:41",
            "headline": "Deep Work Until 11:30",
            "summary": "2 Slack mentions grouped. Battery 84% on Wi-Fi.",
            "metric": "1h 49m",
            "metricLabel": "FOCUS",
            "chips": ["Product Sync 11:30", "CI Staging: Green"],
        })
        sd.text((40, 444), "Gemini Instruction", font=font(24, True), fill=(255, 255, 255))
        sd.rounded_rectangle([36, 488, w - 36, 680], radius=24, fill=(24, 30, 50), outline=(129, 140, 248), width=2)
        sd.text((62, 520), "\"Show how much uninterrupted focus", font=font(23, False), fill=(235, 240, 255))
        sd.text((62, 558), "time I have before my next meeting,", font=font(23, False), fill=(235, 240, 255))
        sd.text((62, 596), "urgent Slack pings & CI build health.\"", font=font(23, False), fill=(235, 240, 255))

        sd.text((40, 720), "Enabled Context Sources", font=font(24, True), fill=(255, 255, 255))
        chips = [("Notifications", True), ("System", True), ("Calendar API", True), ("REST APIs", True), ("Media", False), ("Usage", False)]
        cx, cy = 36, 766
        for lbl, on in chips:
            cw = int(sd.textlength(lbl, font=font(20, True))) + 46
            if cx + cw > w - 36:
                cx = 36
                cy += 64
            sd.rounded_rectangle([cx, cy, cx + cw, cy + 48], radius=24, fill=(79, 82, 214) if on else (30, 36, 58), outline=(129, 140, 248) if on else (72, 82, 118), width=2)
            sd.text((cx + 23, cy + 12), lbl, font=font(20, True), fill=(255, 255, 255) if on else (175, 186, 214))
            cx += cw + 14

        # Sliders
        sd.text((40, 930), "Corner Radius  ·  26 dp", font=font(21, True), fill=(215, 224, 246))
        sd.rounded_rectangle([40, 974, w - 40, 988], radius=7, fill=(44, 52, 80))
        sd.rounded_rectangle([40, 974, int(w * 0.72), 988], radius=7, fill=(56, 189, 248))
        sd.ellipse([int(w * 0.72) - 18, 963, int(w * 0.72) + 18, 999], fill=(255, 255, 255))

        sd.text((40, 1030), "Surface Opacity  ·  92%", font=font(21, True), fill=(215, 224, 246))
        sd.rounded_rectangle([40, 1074, w - 40, 1088], radius=7, fill=(44, 52, 80))
        sd.rounded_rectangle([40, 1074, int(w * 0.85), 1088], radius=7, fill=(167, 139, 250))
        sd.ellipse([int(w * 0.85) - 18, 1063, int(w * 0.85) + 18, 1099], fill=(255, 255, 255))

        # Action buttons
        sd.rounded_rectangle([36, 1146, w // 2 - 10, 1228], radius=24, fill=(30, 38, 64), outline=(56, 189, 248), width=2)
        tw1 = sd.textlength("Test Live", font=font(24, True))
        sd.text((36 + ((w // 2 - 10) - 36 - tw1) / 2, 1172), "Test Live", font=font(24, True), fill=(56, 189, 248))
        sd.rounded_rectangle([w // 2 + 10, 1146, w - 36, 1228], radius=24, fill=(91, 92, 230))
        tw2 = sd.textlength("Save & Pin", font=font(24, True))
        sd.text(((w // 2 + 10) + ((w - 36) - (w // 2 + 10) - tw2) / 2, 1172), "Save & Pin", font=font(24, True), fill=(255, 255, 255))

    make_phone_frame(
        1080, 1920, "NO FORMULAS REQUIRED", "Describe Any\nWidget in English",
        "Instant live previews with custom sliders & sources",
        ((16, 12, 42), (38, 20, 78), (16, 36, 62)), b4
    ).save(PHONE_DIR / "04_prompt_studio.png")

    # 05 Bento Hub
    def b5(s, w, h):
        add_glow(s, w // 2, 440, 340, (129, 140, 248), 80)
        draw_widget_card(s, 36, 120, w - 72, 480, "aurora", "hub", {
            "label": "BENTO COMMAND HUB",
            "time": "09:41",
            "headline": "Peak Focus Window",
            "summary": "DND Priority ON · 3 unread grouped · Wi-Fi 6",
            "m1l": "BATTERY",
            "m1v": "84%",
            "m2l": "SCREEN TIME",
            "m2v": "1h 42m",
            "rows": [
                ("Design Review · Room B", "25m", "H"),
                ("GitHub: PR #48 approved", "3m ago", "M"),
                ("Home Assistant: AC 22°C", "Live", "L"),
            ],
        })
        draw_widget_card(s, 36, 646, w - 72, 480, "obsidian", "hub", {
            "label": "TACTILE DIAGNOSTICS",
            "time": "09:41",
            "headline": "All Systems Nominal",
            "summary": "Thermals cool · 3.4 GB RAM free · Next alarm 07:00",
            "m1l": "TEMP",
            "m1v": "29.2°C",
            "m2l": "FREE DISK",
            "m2v": "64 GB",
            "rows": [
                ("Wi-Fi 6 · Unmetered", "Healthy", "L"),
                ("Bluetooth Audio Connected", "80% vol", "M"),
                ("Uptime 18.4 hrs", "Smooth", "L"),
            ],
        })

    make_phone_frame(
        1080, 1920, "COMMAND CENTER BENTO", "KPIs & Actions\nAt a Glance",
        "4×3 Bento Hub widgets inspired by KWGT & X-Panel",
        ((10, 12, 24), (24, 24, 56), (12, 32, 48)), b5
    ).save(PHONE_DIR / "05_bento_command_hub.png")

    # 06 Templates Pack
    def b6(s, w, h):
        sd = ImageDraw.Draw(s)
        sd.text((40, 88), "10 Smart Presets", font=font(36, True), fill=(255, 255, 255))
        draw_widget_card(s, 36, 160, w - 72, 232, "glass", "brief", {
            "label": "MORNING EXECUTIVE BRIEF",
            "time": "08:00",
            "headline": "3 Meetings · Rain at 4 PM",
            "summary": "Start with Standup at 09:30 · Umbrella advised",
            "metric": "24°C",
            "metricLabel": "WEATHER",
            "chips": ["Standup 09:30", "2 Priority Emails"],
        })
        draw_widget_card(s, 36, 424, w - 72, 232, "paper", "brief", {
            "label": "EDITORIAL PAPER DIGEST",
            "time": "12:15",
            "headline": "A Quiet Midday Check-in",
            "summary": "Zero urgent alerts. Afternoon calendar is open.",
            "metric": "Open",
            "metricLabel": "SCHEDULE",
            "chips": ["Reading List (2)", "Battery 72%"],
        })
        draw_widget_card(s, 36, 688, w - 72, 290, "amoled", "focus", {
            "headline": "DEVOPS & BUILD MONITOR",
            "rows": [
                ("android-ci: retry queued", "API", "H"),
                ("PR #128 ready to merge", "Notif", "M"),
                ("prod-eu uptime 99.98%", "Intent", "L"),
            ],
        })
        draw_widget_card(s, 36, 1010, w - 72, 128, "material", "pill", {
            "headline": "At a Glance Pill",
            "summary": "Next alarm 07:00 · Silent ON",
            "metric": "10+",
        })

    make_phone_frame(
        1080, 1920, "READY TO PIN", "10 Curated\nStarter Presets",
        "Work, Focus, DevOps, Smart Home, Media & Nightstand",
        ((14, 16, 30), (32, 28, 62), (16, 40, 56)), b6
    ).save(PHONE_DIR / "06_templates_pack.png")

    # 07 Privacy First
    def b7(s, w, h):
        sd = ImageDraw.Draw(s)
        sd.text((40, 96), "Privacy Guardrails", font=font(36, True), fill=(255, 255, 255))
        features = [
            ("Automatic OTP & 2FA Scrubber", "Login codes, card numbers & tokens are stripped locally BEFORE storage or Gemini synthesis.", (16, 185, 129)),
            ("Android Keystore AES-256-GCM", "Your BYOK Gemini API key is hardware-encrypted and excluded from cloud backups.", (56, 189, 248)),
            ("Zero Server Retention (store: false)", "Requests opt out of server-side interaction history via Gemini Interactions API v1.", (167, 139, 250)),
            ("Full Context JSON Inspector", "Preview the exact scrubbed JSON payload anytime before refreshing a widget.", (34, 211, 238)),
            ("Zero Ads · Zero Trackers", "No analytics SDKs, no developer backend, and instant one-tap local data clearing.", (244, 114, 182)),
        ]
        y = 178
        for title, body, col in features:
            sd.rounded_rectangle([36, y, w - 36, y + 178], radius=28, fill=(22, 28, 46), outline=(*col, 145), width=2)
            sd.ellipse([66, y + 34, 92, y + 60], fill=col)
            sd.text((112, y + 29), title, font=font(24, True), fill=(255, 255, 255))
            # wrap manually
            words = body.split()
            l1 = " ".join(words[:7])
            l2 = " ".join(words[7:])
            sd.text((66, y + 84), l1, font=font(20, False), fill=(192, 204, 230))
            if l2:
                sd.text((66, y + 116), l2, font=font(20, False), fill=(192, 204, 230))
            y += 206

    make_phone_frame(
        1080, 1920, "PRIVATE BY DESIGN", "Your Data Stays\nUnder Your Control",
        "OTP scrubbing, Keystore vault & store: false default",
        ((8, 18, 28), (12, 34, 48), (22, 20, 56)), b7
    ).save(PHONE_DIR / "07_privacy_first.png")

    # 08 Custom APIs
    def b8(s, w, h):
        sd = ImageDraw.Draw(s)
        sd.text((40, 88), "Connect Any App API", font=font(36, True), fill=(255, 255, 255))
        sd.rounded_rectangle([36, 158, w - 36, 410], radius=26, fill=(14, 20, 36), outline=(56, 189, 248), width=2)
        sd.text((62, 186), "PUBLIC INTENT BRIDGE  ·  TASKER / MACRODROID", font=font(16, True), fill=(56, 189, 248))
        code = [
            "adb shell am broadcast \\",
            "  -a app.lumen.widgets.ACTION_PUSH_CONTEXT \\",
            "  --es source \"HomeAssistant\" \\",
            "  --es tag \"office\" \\",
            "  --es payload \"AC 22C, Desk Lamp On\"",
        ]
        cy = 228
        for ln in code:
            sd.text((62, cy), ln, font=font(18, mono=True), fill=(216, 232, 255))
            cy += 31

        sd.text((40, 448), "Live REST JSON Connectors", font=font(26, True), fill=(255, 255, 255))
        apis = [
            ("Open-Meteo Weather", "HTTP 200 OK · 24°C, Clear"),
            ("Home Assistant Local", "HTTP 200 OK · 3 sensors active"),
            ("GitHub Notifications", "HTTP 200 OK · 2 unread PRs"),
        ]
        ay = 500
        for name, st in apis:
            sd.rounded_rectangle([36, ay, w - 36, ay + 114], radius=22, fill=(26, 33, 56), outline=(72, 92, 138), width=2)
            sd.text((64, ay + 24), name, font=font(24, True), fill=(255, 255, 255))
            sd.text((64, ay + 62), st, font=font(19, False), fill=(52, 211, 153))
            ay += 136

        draw_widget_card(s, 36, 932, w - 72, 250, "glass", "brief", {
            "label": "SMART HOME + INTENT",
            "time": "09:41",
            "headline": "Office Ready · 22°C",
            "summary": "Desk Lamp ON via Tasker · 2 GitHub PRs waiting",
            "metric": "22°C",
            "metricLabel": "OFFICE",
            "chips": ["Weather: 24°C Clear", "3 Sensors Live"],
        })

    make_phone_frame(
        1080, 1920, "EXTENSIBLE BY DESIGN", "Plug In Any\nREST or App API",
        "Home Assistant, Tasker, MacroDroid, GitHub & Open-Meteo",
        ((10, 16, 34), (16, 34, 62), (28, 18, 60)), b8
    ).save(PHONE_DIR / "08_custom_apis.png")


def generate_tablet_screenshots():
    # 01 Tablet Studio
    w, h = 1920, 1200
    bg = linear_gradient(w, h, (10, 14, 30), (24, 22, 62), (14, 38, 66))
    add_glow(bg, 320, 260, 420, (56, 189, 248), 75)
    add_glow(bg, 1620, 920, 460, (168, 85, 247), 85)
    d = ImageDraw.Draw(bg)
    d.text((88, 66), "LUMEN STUDIO  ·  TABLET & FOLDABLE COMMAND CENTER", font=font(24, True), fill=(125, 211, 252))
    d.text((88, 108), "Curate multi-style Gemini widgets across your entire canvas", font=font(42, True), fill=(255, 255, 255))

    draw_widget_card(bg, 88, 200, 840, 472, "aurora", "hub", {
        "label": "BENTO COMMAND HUB",
        "time": "09:41",
        "headline": "Peak Focus Window Until 11:30",
        "summary": "DND Priority ON · Home AC 22°C via REST API · 3 alerts grouped",
        "m1l": "BATTERY",
        "m1v": "84%",
        "m2l": "SCREEN TIME",
        "m2v": "1h 42m",
        "rows": [
            ("Design Review · Room B", "25m", "H"),
            ("GitHub: PR #48 approved", "3m ago", "M"),
            ("Home Assistant: Desk Lamp On", "Live", "L"),
        ],
    })
    draw_widget_card(bg, 968, 200, 864, 260, "glass", "brief", {
        "label": "GEMINI MORNING BRIEF",
        "time": "09:41",
        "headline": "Calm Morning, 2 Key Blocks",
        "summary": "Next meeting in 25m · 1 urgent PR review · Wi-Fi 6 unmetered",
        "metric": "25m",
        "metricLabel": "NEXT MTG",
        "chips": ["Standup · 10:00 AM", "Weather 24°C Clear"],
    })
    draw_widget_card(bg, 968, 494, 420, 178, "material", "pill", {
        "headline": "Focus Music",
        "summary": "Lo-Fi Beats · Playing",
        "metric": "ON",
    })
    draw_widget_card(bg, 1412, 494, 420, 178, "paper", "pill", {
        "headline": "Next Alarm",
        "summary": "Wed · Gentle Wake",
        "metric": "07:00",
    })
    draw_widget_card(bg, 88, 696, 840, 472, "obsidian", "hub", {
        "label": "TACTILE DIAGNOSTICS",
        "time": "09:41",
        "headline": "All Device Systems Nominal",
        "summary": "Battery cool at 29.2°C · 64 GB free · 3.4 GB RAM available",
        "m1l": "THERMAL",
        "m1v": "29.2°C",
        "m2l": "FREE DISK",
        "m2v": "64 GB",
        "rows": [
            ("Wi-Fi 6 · Unmetered", "Optimal", "L"),
            ("OTP Scrubber · Zero Retention", "Protected", "M"),
            ("Uptime 18.4 hrs", "Smooth", "L"),
        ],
    })
    draw_widget_card(bg, 968, 696, 864, 472, "amoled", "focus", {
        "headline": "DEVOPS & BUILD MONITOR",
        "rows": [
            ("staging-api deploy retry queued", "API", "H"),
            ("PR #128 Ready for merge", "Notif", "M"),
            ("prod-eu uptime nominal 99.98%", "Intent", "L"),
        ],
    })
    bg.convert("RGB").save(TABLET_DIR / "01_tablet_studio.png", "PNG", optimize=True)

    # 02 Tablet Themes Matrix
    bg2 = linear_gradient(w, h, (12, 16, 34), (30, 18, 66), (14, 40, 62))
    add_glow(bg2, 960, 600, 520, (99, 102, 241), 70)
    d2 = ImageDraw.Draw(bg2)
    d2.text((88, 66), "6 DESIGN THEMES  ·  5 RESPONSIVE GLANCE LAYOUTS", font=font(24, True), fill=(165, 243, 252))
    d2.text((88, 108), "Every theme crafted for light, dark & AMOLED home screens", font=font(42, True), fill=(255, 255, 255))
    grid = [
        ("material", "Material You", "Dynamic wallpaper palette", "84%"),
        ("glass", "Frosted Glass", "Translucent specular sheen", "25m"),
        ("obsidian", "Obsidian Mono", "Matte dot-matrix precision", "3 Due"),
        ("paper", "Editorial Paper", "Warm alabaster minimalism", "24°C"),
        ("aurora", "Aurora Glow", "Luminous twilight indigo", "2h 14m"),
        ("amoled", "AMOLED Stealth", "True black battery saver", "99.9%"),
    ]
    for i, (th, name, sub, mt) in enumerate(grid):
        col = i % 3
        row = i // 3
        x = 88 + col * 594
        y = 228 + row * 428
        draw_widget_card(bg2, x, y, 558, 384, th, "square", {
            "label": name.upper(),
            "metric": mt,
            "headline": name,
            "summary": sub,
            "tag": "Gemini",
            "time": "09:41",
        })
    bg2.convert("RGB").save(TABLET_DIR / "02_tablet_themes.png", "PNG", optimize=True)


if __name__ == "__main__":
    generate_app_icon()
    generate_adaptive_preview()
    generate_feature_graphic()
    generate_phone_screenshots()
    generate_tablet_screenshots()
    print("Generated all Play Store assets successfully in", ASSETS)
