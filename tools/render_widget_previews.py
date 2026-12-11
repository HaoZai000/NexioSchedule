#!/usr/bin/env python3
"""渲染桌面小组件选卡器预览图（drawable / drawable-night 里的 *_preview.png）。

预览图不是设备截图，而是按布局参数重画的：dp 规格直接取自对应的 layout XML
（内边距、卡片圆角、字号、行高），像素密度由画布宽度 / 组件宽度反推，
所以同一张图在选卡器里放大缩小都和真机比例一致。

用法：
    python3 tools/render_widget_previews.py all          # 四张 × 深浅两版
    python3 tools/render_widget_previews.py small        # 只渲染某一张
    python3 tools/render_widget_previews.py small --out /tmp/x.png
"""
import argparse
import math
import os
import re
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

FONT_DIR = os.environ.get("MISANS_DIR", os.path.expanduser("~/Downloads/Mi Sans"))
FONT_FILES = {
    "regular": "MiSans-Regular.ttf",
    "medium": "MiSans-Medium.ttf",
}

# 外圆角：所有预览统一 22dp
OUTER_RADIUS_DP = 22
# 所有预览共用同一像素密度：3px/dp（原来 2×2 是 5.15、4×2 是 3.33，放进选卡器里大小感不一致）
SCALE = 3.0
# 行高：Android 布局是 1.2em，但实机观感更松，统一取 1.33em（已用今日课程预览校准过）
LINE_HEIGHT_EM = 1.2
LINE_EM = 1.33
# 课程卡比整块组件矮（4×2 里一张卡只有 58dp），行距收到 1.28，三行才不贴边
CARD_EM = 1.28
# 图标底色（ic_widget_clock / ic_widget_location 的矢量填充色）
ICON_GRAY = "#999999"

LIGHT = dict(
    surface="#F7F7F7",
    card="#FFFFFF",
    title="#77000000",
    name="#1A1A1A",
    time="#88000000",
    info="#55000000",
    now="#FF2196F3",
    active="#1A2196F3",
    empty="#99000000",
)
DARK = dict(
    surface="#1A1A1A",
    card="#262626",
    title="#77FFFFFF",
    name="#EEEEEE",
    time="#88FFFFFF",
    info="#55FFFFFF",
    now="#FF42A5F5",
    active="#1A2196F3",
    empty="#99FFFFFF",
)


def font(style, px):
    return ImageFont.truetype(os.path.join(FONT_DIR, FONT_FILES[style]), int(round(px)))


def _rgb(color):
    color = color.lstrip("#")
    if len(color) == 8:
        color = color[2:]
    return tuple(int(color[i:i + 2], 16) for i in (0, 2, 4))


def blend(color, background):
    """把带 alpha 的 #AARRGGBB 叠到底色上，得到预览里实际呈现的颜色。"""
    color = color.lstrip("#")
    if len(color) == 6:
        return "#" + color.upper()
    a = int(color[0:2], 16) / 255
    fg = [int(color[2:4], 16), int(color[4:6], 16), int(color[6:8], 16)]
    bg = [int(background.lstrip("#")[i:i + 2], 16) for i in (0, 2, 4)]
    return "#%02X%02X%02X" % tuple(round(f * a + b * (1 - a)) for f, b in zip(fg, bg))


# --------------------------------------------------------------------------
# G2 连续圆角：移植 softglass 的 com.haooz.softglass.shape.G2Profile / G2CornerField
# 轮廓 = 直边 → 三次贝塞尔 → 圆弧 → 三次贝塞尔 → 直边，并与 G2Continuity 的 Path 同源。
# --------------------------------------------------------------------------
G2_EXT = 0.5286651
G2_ARC = 5.0 / 9.0
G2_K = 1.0732051
G2_CAP_EXT = G2_EXT * 0.75
G2_CAP_ARC = 0.0


def _g2_base_bezier(ext, arc_frac, k):
    """G2Profile.baseBezier：直边到圆弧之间那段零起点曲率的三次贝塞尔（局部系，单位为半径）。"""
    arc_rad = math.pi * 0.5 * arc_frac
    bez_rad = (math.pi * 0.5 - arc_rad) * 0.5
    s, c = math.sin(bez_rad), math.cos(bez_rad)
    radius_scale = 1.0 / k
    arc_center = (0.0 + (1.0 / math.sqrt(2.0)) * (1.0 - radius_scale),
                  1.0 + (-1.0 / math.sqrt(2.0)) * (1.0 - radius_scale))
    arc_start = (arc_center[0] + s * radius_scale, arc_center[1] - c * radius_scale)

    start = (-ext, 0.0)
    end = arc_start
    start_tan = (1.0, 0.0)
    end_tan = (c, s)
    end_curv = k

    a2 = 1.5 * end_curv
    b = start_tan[0] * end_tan[1] - start_tan[1] * end_tan[0]
    dx, dy = end[0] - start[0], end[1] - start[1]
    c1 = -dy * start_tan[0] + dx * start_tan[1]
    c2 = dy * end_tan[0] - dx * end_tan[1]
    lambda0 = -c2 / b - a2 * c1 * c1 / (b * b * b)
    lambda3 = -c1 / b
    p1 = (start[0] + max(lambda0 * start_tan[0], 0.0), start[1] + max(lambda0 * start_tan[1], 0.0))
    p2 = (end[0] - max(lambda3 * end_tan[0], 0.0), end[1] - max(lambda3 * end_tan[1], 0.0))
    return start, p1, p2, end


def _cubic(p0, p1, p2, p3, steps):
    out = []
    for i in range(steps + 1):
        t = i / steps
        mt = 1.0 - t
        out.append((
            mt ** 3 * p0[0] + 3 * mt * mt * t * p1[0] + 3 * mt * t * t * p2[0] + t ** 3 * p3[0],
            mt ** 3 * p0[1] + 3 * mt * mt * t * p1[1] + 3 * mt * t * t * p2[1] + t ** 3 * p3[1],
        ))
    return out


def _g2_corner_outline(radius, ratio_h, ratio_v, steps=12):
    """单角轮廓（角部系：a 沿水平边向内、b 沿垂直边向内），从 (ext_h, 0) 走到 (0, ext_v)。"""
    r = radius
    ratio = min(ratio_h, ratio_v)
    ext_frac = G2_CAP_EXT + (G2_EXT - G2_CAP_EXT) * ratio
    ext_h = r * (1.0 + ext_frac * ratio_h)
    ext_v = r * (1.0 + ext_frac * ratio_v)
    arc_frac = G2_CAP_ARC + (G2_ARC - G2_CAP_ARC) * ratio
    k = 1.0 + (G2_K - 1.0) * ratio

    bez_h = _g2_base_bezier(ext_frac * ratio_h, arc_frac, k)
    bez_v = _g2_base_bezier(ext_frac * ratio_v, arc_frac, k)
    h = lambda p: (r - p[0] * r, p[1] * r)
    v = lambda p: (p[1] * r, r - p[0] * r)

    radius_scale = 1.0 / k
    arc_r = r * radius_scale
    arc_c = r - r * (1.0 - radius_scale) / math.sqrt(2.0)
    start_angle = -math.pi * 0.5 + math.pi * 0.25 * (1.0 - arc_frac)
    sweep = math.pi * 0.5 * arc_frac

    def arc_point(angle):
        a = math.pi - angle
        return (arc_c + arc_r * math.cos(a), arc_c + arc_r * math.sin(a))

    a_end = arc_point(start_angle)
    b_start = arc_point(start_angle + sweep)

    pts = _cubic(h(bez_h[0]), h(bez_h[1]), h(bez_h[2]), a_end, steps)
    arc_steps = max(int(steps * sweep / (math.pi * 0.5)), 12)
    for i in range(1, arc_steps + 1):
        pts.append(arc_point(start_angle + sweep * i / arc_steps))
    pts += _cubic(b_start, v(bez_v[2]), v(bez_v[1]), v(bez_v[0]), steps)[1:]
    return ext_h, ext_v, pts


def _g2_shape_points(x, y, w, h, radius, steps=40):
    """整块圆角矩形的顺时针轮廓点（dp）。"""
    r = max(0.0, min(radius, min(w, h) * 0.5))
    if r <= 0.0:
        return [(x, y), (x + w, y), (x + w, y + h), (x, y + h)]
    ratio_h = min(max((w / 2.0 / r - 1.0) / G2_EXT, 0.0), 1.0)
    ratio_v = min(max((h / 2.0 / r - 1.0) / G2_EXT, 0.0), 1.0)
    ext_h, ext_v, corner = _g2_corner_outline(r, ratio_h, ratio_v, steps)

    x0, y0, x1, y1 = x, y, x + w, y + h
    pts = [(x0 + a, y0 + b) for a, b in corner]                        # 左上，从顶边到左边
    pts += [(x0 + a, y1 - b) for a, b in reversed(corner)]             # 左下，从左边到底边
    pts += [(x1 - a, y1 - b) for a, b in corner]                       # 右下，从底边到右边
    pts += [(x1 - a, y0 + b) for a, b in reversed(corner)]             # 右上，从右边到顶边
    return pts


# --------------------------------------------------------------------------
# 图标：直接栅格化 layout 里用到的 vector pathData，避免手绘近似
# （ic_widget_clock / ic_widget_location，viewport 1024）
# --------------------------------------------------------------------------
ICON_PATHS = {
    "clock": "M511.913993,63.989249c-247.012263,0 -447.924744,200.912481 -447.924744,447.924744s200.912481,447.924744 447.924744,447.924744c247.012263,0 447.924744,-200.912481 447.924744,-447.924744S758.926256,63.989249 511.913993,63.989249zM671.199059,575.903242L480.263397,575.903242c-17.717453,0 -32.166639,-14.449185 -32.166639,-32.166639L448.096758,289.15572c0,-17.717453 14.277171,-31.994625 31.994625,-31.994625s31.994625,14.277171 31.994625,31.994625l0,222.930287l159.285066,0c17.717453,0 31.994625,14.277171 31.994625,31.994625S688.916513,575.903242 671.199059,575.903242z",
    "location": "M512,66.048c-246.272,0 -445.952,199.68 -445.952,445.952c0,246.272 199.68,445.952 445.952,445.952c246.272,0 445.952,-199.68 445.952,-445.952c0,-246.272 -199.68,-445.952 -445.952,-445.952z m184.32,303.616l-151.552,341.504c-4.096,9.728 -13.824,15.872 -24.576,15.872c-2.048,0 -2.048,0 -3.584,-0.512c-11.776,-1.536 -21.504,-11.264 -23.04,-23.04l-20.48,-146.432l-146.432,-20.48c-14.848,-2.048 -25.088,-15.36 -23.04,-30.208c1.024,-9.216 7.168,-17.408 15.872,-20.992l341.504,-151.552c10.24,-4.608 22.016,-2.048 29.696,5.632c8.192,8.192 10.24,19.968 5.632,30.208z",
}
_ICON_CACHE = {}


def _parse_path(data):
    """极简 SVG path 解析：只覆盖 M/L/C/Z（含相对命令与隐式重复），足够这两个图标。"""
    token_re = re.compile(r"[MmLlCcZzHhVvSs]|-?\d*\.?\d+(?:[eE][-+]?\d+)?")
    tokens = token_re.findall(data)
    subpaths, cur = [], []
    x = y = 0.0
    prev_c2 = None
    cmd = None
    i = 0

    def nums(n):
        nonlocal i
        out = [float(tokens[i + k]) for k in range(n)]
        i += n
        return out

    while i < len(tokens):
        token = tokens[i]
        if token.isalpha():
            cmd = token
            i += 1
            if cmd in "Zz":
                if cur:
                    subpaths.append(cur)
                    cur = []
                continue
            if cmd in "Mm":
                nx, ny = nums(2)
                if cmd == "m":
                    nx, ny = x + nx, y + ny
                if cur:
                    subpaths.append(cur)
                cur = [(nx, ny)]
                x, y = nx, ny
                cmd = "L" if cmd == "M" else "l"
                continue
        if cmd in ("M", "m", "L", "l"):
            if cmd in "Mm":
                nx, ny = nums(2)
            else:
                nx, ny = nums(2)
            if cmd.islower():
                nx, ny = x + nx, y + ny
            cur.append((nx, ny))
            x, y = nx, ny
        elif cmd in ("C", "c"):
            c1x, c1y, c2x, c2y, nx, ny = nums(6)
            if cmd == "c":
                c1x, c1y, c2x, c2y, nx, ny = x + c1x, y + c1y, x + c2x, y + c2y, x + nx, y + ny
            pts = _cubic((x, y), (c1x, c1y), (c2x, c2y), (nx, ny), 14)
            cur += pts[1:]
            prev_c2 = (c2x, c2y)
            x, y = nx, ny
        elif cmd in ("S", "s"):
            c2x, c2y, nx, ny = nums(4)
            if cmd == "s":
                c2x, c2y, nx, ny = x + c2x, y + c2y, x + nx, y + ny
            # 平滑三次曲线：第一控制点是上一段第二控制点关于当前点的对称点
            if prev_c2 is None:
                c1x, c1y = x, y
            else:
                c1x, c1y = 2 * x - prev_c2[0], 2 * y - prev_c2[1]
            pts = _cubic((x, y), (c1x, c1y), (c2x, c2y), (nx, ny), 14)
            cur += pts[1:]
            prev_c2 = (c2x, c2y)
            x, y = nx, ny
        elif cmd in ("H", "h"):
            (nx,) = nums(1)
            if cmd == "h":
                nx = x + nx
            cur.append((nx, y))
            x = nx
        elif cmd in ("V", "v"):
            (ny,) = nums(1)
            if cmd == "v":
                ny = y + ny
            cur.append((x, ny))
            y = ny
        else:
            i += 1
    if cur:
        subpaths.append(cur)
    return subpaths


def icon_image(kind, px):
    """按目标像素高度栅格化矢量图标（灰底 + 镂空），4 倍超采样后缩小。"""
    key = (kind, int(px))
    if key in _ICON_CACHE:
        return _ICON_CACHE[key]
    ss = 4
    size = max(int(round(px)), 1) * ss
    mask = Image.new("L", (size, size), 0)
    draw = ImageDraw.Draw(mask)
    scale = size / 1024.0
    for index, sub_path in enumerate(_parse_path(ICON_PATHS[kind])):
        draw.polygon([(px_x * scale, px_y * scale) for px_x, px_y in sub_path],
                     fill=255 if index == 0 else 0)
    mask = mask.resize((max(int(round(px)), 1),) * 2, Image.LANCZOS)
    img = Image.new("RGBA", mask.size, ICON_GRAY)
    img.putalpha(mask)
    _ICON_CACHE[key] = img
    return img



class Canvas:
    """dp → px 的薄封装：画布宽度对应组件宽度。"""

    @classmethod
    def of(cls, width_dp, height_dp):
        """按统一像素密度开画布，保证四张图的 dpi 一致。"""
        return cls(int(round(width_dp * SCALE)), int(round(height_dp * SCALE)), width_dp)

    def __init__(self, width_px, height_px, widget_width_dp):
        self.scale = width_px / widget_width_dp
        self.image = Image.new("RGBA", (width_px, height_px), (0, 0, 0, 0))
        self.draw = ImageDraw.Draw(self.image)
        self.width_dp = widget_width_dp
        self.height_dp = height_px / self.scale

    def px(self, dp):
        return dp * self.scale

    def _composite_mask(self, x, y, w, h, mask_fn, fill, ss=5):
        bw = max(int(round(self.px(w))), 1)
        bh = max(int(round(self.px(h))), 1)
        mask = Image.new("L", (bw * ss, bh * ss), 0)
        mask_fn(ImageDraw.Draw(mask), bw * ss, bh * ss)
        mask = mask.resize((bw, bh), Image.LANCZOS)
        layer = Image.new("RGBA", (bw, bh), _rgb(fill) + (255,))
        layer.putalpha(mask)
        self.image.alpha_composite(layer, (int(round(self.px(x))), int(round(self.px(y)))))

    def rect(self, x, y, w, h, radius, fill):
        """圆角矩形；PIL 的 rounded_rectangle 不做抗锯齿，这里超采样后再合成。"""
        def paint(d, W, H):
            if radius > 0:
                d.rounded_rectangle([0, 0, W - 1, H - 1], radius=self.px(radius) * 5, fill=255)
            else:
                d.rectangle([0, 0, W - 1, H - 1], fill=255)
        self._composite_mask(x, y, w, h, paint, fill)

    def bar(self, x, y, w, h, fill):
        """课程色条：真机是 4×28dp 的胶囊位图塞进 fitXY 的 ImageView，
        竖向被拉伸，端部是椭圆弧而不是正半圆，这里照原样还原。"""
        rx = self.px(w) / 2
        ry = min(rx * (h / 28.0), self.px(h) / 2)

        def paint(d, W, H):
            span = min(int(round(ry * 5)), H // 2)
            d.rectangle([0, span, W - 1, H - 1 - span], fill=255)
            d.ellipse([0, 0, W - 1, 2 * span], fill=255)
            d.ellipse([0, H - 1 - 2 * span, W - 1, H - 1], fill=255)
        self._composite_mask(x, y, w, h, paint, fill)

    def g2_rect(self, x, y, w, h, radius, fill, ss=5):
        """G2 连续圆角矩形：轮廓按 softglass 的解析几何采样，3 倍超采样得到干净的边。"""
        width, height = self.image.size
        mask = Image.new("L", (width * ss, height * ss), 0)
        ImageDraw.Draw(mask).polygon(
            [(self.px(px) * ss, self.px(py) * ss) for px, py in _g2_shape_points(x, y, w, h, radius)],
            fill=255,
        )
        mask = mask.resize((width, height), Image.LANCZOS)
        rgb = tuple(int(fill.lstrip("#")[i:i + 2], 16) for i in (0, 2, 4))
        self.image.paste(rgb + (255,), (0, 0, width, height), mask)

    def text(self, x, y, value, style, size_dp, color, max_width_dp=None, line_em=None):
        """y 是行盒顶；按 Android 的 1.2em 行高落位，超宽按 ellipsize=end 截断。"""
        if max_width_dp is not None and self.text_width(value, style, size_dp) > max_width_dp:
            value = self.ellipsize(value, style, size_dp, max_width_dp)
        f = font(style, self.px(size_dp))
        ascent, descent = f.getmetrics()
        slot = self.px(size_dp * (line_em or LINE_EM))
        self.draw.text((self.px(x), self.px(y) + (slot - ascent - descent) / 2),
                       value, font=f, fill=color)

    def text_width(self, value, style, size_dp):
        return font(style, self.px(size_dp)).getbbox(value)[2] / self.scale

    def ellipsize(self, value, style, size_dp, max_width_dp):
        out = value
        while out and self.text_width(out + "…", style, size_dp) > max_width_dp:
            out = out[:-1]
        return out + "…"

    def dot(self, cx, cy, diameter_dp, fill):
        r = self.px(diameter_dp) / 2
        self.draw.ellipse([self.px(cx) - r, self.px(cy) - r,
                           self.px(cx) + r, self.px(cy) + r], fill=fill)


def line_height(size_dp):
    """真机观感校准后的行距（1.33em）；比 Android 的 1.2em 更能还原实机上字与字之间的呼吸感。"""
    return size_dp * LINE_EM


def stack_height(sizes):
    return sum(line_height(size) for size in sizes)


def draw_icon(canvas, x, y, size_dp, kind):
    """贴一张按 layout vector pathData 栅格化出来的图标（灰底 + 镂空）。

    用 alpha_composite 而不是 paste：paste 会把图标边缘的抗锯齿像素变成半透明，
    量化时这些像素只能落到底色条目上，图标边上会出现一圈白边。
    """
    img = icon_image(kind, canvas.px(size_dp))
    left, top = int(round(canvas.px(x))), int(round(canvas.px(y)))
    box = (left, top, left + img.width, top + img.height)
    canvas.image.paste(Image.alpha_composite(canvas.image.crop(box).convert("RGBA"), img), (left, top))


# 预览图量化：调色板 256 色，其中 16 档留给外轮廓的半透明边缘。
# 直接对 RGBA 做八叉树量化会把 alpha 压到 10 档以内，圆角会变台阶；
# 这里把颜色和 alpha 分开处理：不透明像素压成纯色索引，半透明像素共用底色 + 16 档 alpha 条目。
QUANTIZE_COLORS = 256
QUANTIZE_ALPHA_LEVELS = 16


def quantize_png(image):
    arr = np.asarray(image.convert("RGBA"))
    rgb, alpha = arr[..., :3], arr[..., 3]
    solid = alpha == 255
    base = QUANTIZE_COLORS - QUANTIZE_ALPHA_LEVELS

    filled = rgb.copy()
    filled[~solid] = 0
    palette_image = Image.fromarray(filled, "RGB").quantize(
        colors=base, method=Image.MEDIANCUT, dither=Image.Dither.NONE)
    palette = np.array(palette_image.getpalette()).reshape(-1, 3)[:base]
    used = palette.shape[0]

    index = np.asarray(palette_image).copy()
    edge_pixels = rgb[(alpha > 0) & ~solid]
    edge_color = edge_pixels[0] if len(edge_pixels) else palette[0]
    steps = QUANTIZE_ALPHA_LEVELS - 1
    bucket = np.where(alpha == 0, 0,
                      1 + np.minimum(((alpha.astype(int) - 1) * steps) // 255, steps - 1))
    index[~solid] = used + bucket[~solid]

    full_palette = np.zeros((QUANTIZE_COLORS, 3), np.uint8)
    full_palette[:used] = palette
    full_palette[used:used + QUANTIZE_ALPHA_LEVELS] = edge_color
    alphas = [255] * used + [0] + [int(round(i * 255 / steps)) for i in range(1, QUANTIZE_ALPHA_LEVELS)]
    alphas += [0] * (QUANTIZE_COLORS - len(alphas))

    out = Image.fromarray(index.astype(np.uint8), "P")
    out.putpalette(full_palette.flatten().tolist(), rawmode="RGB")
    out.info["transparency"] = bytes(alphas)
    return out


def save_preview(image, path):
    """先存无损，再试 256 色版本，谁小用谁。"""
    image.save(path, optimize=True, compress_level=9)
    quantized = quantize_png(image)
    tmp = path + ".quantized.png"
    quantized.save(tmp, optimize=True, compress_level=9)
    if os.path.getsize(tmp) < os.path.getsize(path):
        os.replace(tmp, path)
    else:
        os.remove(tmp)


def render_small(dark=False):
    """2×2 课程提醒：头行「周五 | 第10周」+ 两张课程卡（今明左列同款）。"""
    s = DARK if dark else LIGHT
    c = Canvas.of(176, 176)
    surface = s["surface"]
    c.g2_rect(0, 0, c.width_dp, c.height_dp, OUTER_RADIUS_DP, surface)

    pad, top, bottom = 9, 9, 2
    title_color = blend(s["title"], surface)
    c.text(pad + 4, top, "周五", "medium", 15, title_color)
    week_w = c.text_width("第10周", "medium", 15)
    c.text(c.width_dp - pad - 4 - week_w, top, "第10周", "medium", 15, title_color)

    body_top = top + line_height(15) + 6
    body_h = c.height_dp - body_top - bottom
    card_h = (body_h - 7 * 2) / 2
    card_w = c.width_dp - pad * 2

    cards = [
        dict(active=True, bar="#4CAF50", name="统计学", time="08:00-09:35", info="博105｜张晓薇"),
        dict(active=False, bar="#FF9800", name="大学物理", time="09:55-11:30", info="博107｜孔维"),
    ]
    for index, card in enumerate(cards):
        y = body_top + index * (card_h + 7)
        fill = blend(s["active"], surface) if card["active"] else s["card"]
        c.rect(pad, y, card_w, card_h, 14, fill)
        c.bar(pad + 8, y + 10, 4, card_h - 20, card["bar"])

        text_x = pad + 20
        text_w = card_w - 20 - 8
        lines = [
            (card["name"], "regular", 15, blend(s["name"], fill)),
            (card["time"], "regular", 13, blend(s["time"], fill)),
            (card["info"], "regular", 13, blend(s["info"], fill)),
        ]
        cursor = y + 4 + (card_h - 8 - sum(l[2] * CARD_EM for l in lines)) / 2
        for value, style, size, color in lines:
            c.text(text_x, cursor, value, style, size, color, max_width_dp=text_w, line_em=CARD_EM)
            cursor += size * CARD_EM
    return c.image


def render_list(dark=False):
    """4×2 课程提醒：头行 + 两行「时间列 | 色条 | 课名/信息 | 倒计时」。"""
    s = DARK if dark else LIGHT
    c = Canvas.of(360, 167.4)
    surface = s["surface"]
    c.g2_rect(0, 0, c.width_dp, c.height_dp, OUTER_RADIUS_DP, surface)

    pad, top, bottom = 11, 9, 3
    title_color = blend(s["title"], surface)
    c.text(pad + 4, top, "今天 / 周五", "medium", 15, title_color)
    week_w = c.text_width("第10周", "medium", 15)
    c.text(c.width_dp - pad - 4 - week_w, top, "第10周", "medium", 15, title_color)

    body_top = top + line_height(15) + 8
    body_h = c.height_dp - body_top - bottom
    row_h = (body_h - 8 * 2) / 2
    row_w = c.width_dp - pad * 2

    rows = [
        dict(active=True, bar="#4CAF50", start="08:00", end="09:35", name="统计学",
             info="第1-2节｜博105｜张晓薇", now="80分钟结束"),
        dict(active=False, bar="#FF9800", start="09:55", end="11:30", name="马克思主义基本原理",
             info="第3-4节｜博107｜孔维", now=""),
    ]
    for index, row in enumerate(rows):
        y = body_top + index * (row_h + 8)
        fill = blend(s["active"], surface) if row["active"] else s["card"]
        c.rect(pad, y, row_w, row_h, 12, fill)

        # 时间列：上下两行，整块垂直居中
        time_w = max(c.text_width(row["start"], "regular", 13), c.text_width(row["end"], "regular", 13))
        cursor = y + 4 + (row_h - 8 - line_height(13) * 2) / 2
        c.text(pad + 12, cursor, row["start"], "regular", 13, blend(s["time"], fill))
        c.text(pad + 12, cursor + line_height(13), row["end"], "regular", 13, blend(s["info"], fill))

        bar_x = pad + 12 + time_w + 10
        c.bar(bar_x, y + 10, 4, row_h - 20, row["bar"])

        text_x = bar_x + 14
        now_w = c.text_width(row["now"], "regular", 15) + 12 if row["now"] else 0
        text_w = row_w - (text_x - pad) - 12 - now_w
        block = line_height(15) + line_height(13) + 2
        cursor = y + 4 + (row_h - 8 - block) / 2
        c.text(text_x, cursor, row["name"], "regular", 15, blend(s["name"], fill), max_width_dp=text_w)
        c.text(text_x, cursor + line_height(15) + 2, row["info"], "regular", 13,
               blend(s["info"], fill), max_width_dp=text_w)

        if row["now"]:
            c.text(pad + row_w - 12 - c.text_width(row["now"], "regular", 15),
                   y + 4 + (row_h - 8 - line_height(15)) / 2,
                   row["now"], "regular", 15, blend(s["now"], fill))
    return c.image


def render_jinming(dark=False):
    """4×2 今明课程：左列今天（已结束过滤）、右列明天（空态）。"""
    s = DARK if dark else LIGHT
    c = Canvas.of(360, 167.4)
    surface = s["surface"]
    c.g2_rect(0, 0, c.width_dp, c.height_dp, OUTER_RADIUS_DP, surface)

    pad, top, bottom = 9, 9, 2
    title_color = blend(s["title"], surface)
    col_w = (c.width_dp - pad * 2 - 8) / 2
    c.text(pad + 4, top, "今天 / 周五", "medium", 15, title_color, max_width_dp=col_w - 4)
    c.text(pad + col_w + 8 + 4, top, "明天 / 周六", "medium", 15, title_color, max_width_dp=col_w - 4)

    body_top = top + line_height(15) + 6
    body_h = c.height_dp - body_top - bottom
    card_h = (body_h - 7 * 2) / 2

    left_cards = [
        dict(active=True, bar="#4CAF50", name="统计学", time="08:00-09:35", info="博105｜张晓薇"),
        dict(active=False, bar="#FF9800", name="马克思主义基本原理", time="09:55-11:30", info="博107｜孔维"),
    ]
    for index, card in enumerate(left_cards):
        y = body_top + index * (card_h + 7)
        fill = blend(s["active"], surface) if card["active"] else s["card"]
        c.rect(pad, y, col_w, card_h, 14, fill)
        c.bar(pad + 8, y + 10, 4, card_h - 20, card["bar"])

        text_x = pad + 20
        text_w = col_w - 20 - 8
        lines = [
            (card["name"], "regular", 15, blend(s["name"], fill)),
            (card["time"], "regular", 13, blend(s["time"], fill)),
            (card["info"], "regular", 13, blend(s["info"], fill)),
        ]
        cursor = y + 4 + (card_h - 8 - sum(l[2] * CARD_EM for l in lines)) / 2
        for value, style, size, color in lines:
            c.text(text_x, cursor, value, style, size, color, max_width_dp=text_w, line_em=CARD_EM)
            cursor += size * CARD_EM

    empty = "明日无课"
    c.text(pad + col_w + 8 + (col_w - c.text_width(empty, "medium", 14)) / 2,
           body_top + (body_h - line_height(14)) / 2 - 3.5,
           empty, "medium", 14, blend(s["empty"], surface))
    return c.image


def render_today(dark=False):
    """2×2 今日课程：头行「周五 | 第10周」+ 贴底的单节课信息。

    真机观感校准：文字比布局 dp 略放大一点点（sp 落在实机像素密度上会更饱满），
    字重再降一档（MiSans Medium 比 sans-serif-medium 显粗），行距按 1.33em 放宽。
    """
    s = DARK if dark else LIGHT
    c = Canvas.of(176, 176)
    surface = "#FFFFFF" if not dark else "#1A1A1A"
    c.g2_rect(0, 0, c.width_dp, c.height_dp, OUTER_RADIUS_DP, surface)

    pad, top, bottom = 10, 12, 12
    title_color = blend(s["title"], surface)
    c.text(pad + 4, top, "周五", "medium", 15, title_color)
    week_w = c.text_width("第10周", "medium", 15)
    c.text(c.width_dp - pad - 4 - week_w, top, "第10周", "medium", 15, title_color)

    name_size, meta_size, remain_size = 18, 15, 13
    icon = 13
    y = c.height_dp - bottom

    # 剩余课 + 色点
    y -= line_height(remain_size)
    remaining = "还有2节课"
    c.text(pad + 4, y, remaining, "regular", remain_size, blend(s["info"], surface))
    dot_x = pad + 4 + c.text_width(remaining, "regular", remain_size) + 5
    for offset, color in ((0, "#FF9800"), (11, "#F44336")):
        c.dot(dot_x + offset + 3.5, y + line_height(remain_size) / 2, 7, color)

    # 地点
    y -= 18 + line_height(meta_size)
    c.text(pad + 4 + icon + 6, y, "博105", "regular", meta_size, blend(s["info"], surface))
    draw_icon(c, pad + 4, y + (line_height(meta_size) - icon) / 2, icon, "location")

    # 时间
    y -= 3 + line_height(meta_size)
    c.text(pad + 4 + icon + 6, y, "08:00-09:35", "regular", meta_size, blend(s["info"], surface))
    draw_icon(c, pad + 4, y + (line_height(meta_size) - icon) / 2, icon, "clock")

    # 课名：贴在时间行上方（自带 paddingBottom 4 + marginBottom 4）
    name_y = y - 10 - line_height(name_size)
    c.text(pad + 4, name_y, "统计学", "regular", name_size, blend(s["name"], surface),
           max_width_dp=c.width_dp - pad * 2 - 8)
    return c.image


# 目标名 → (渲染函数, drawable 文件名)
RENDERERS = {
    "small": (render_small, "widget_course_reminder_small_preview"),
    "list": (render_list, "widget_course_preview"),
    "jinming": (render_jinming, "widget_today_tomorrow_preview"),
    "today": (render_today, "widget_today_preview"),
}


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("target", choices=sorted(RENDERERS) + ["all"])
    parser.add_argument("--out", help="写到指定路径（只渲染浅色那一张）")
    args = parser.parse_args()

    targets = sorted(RENDERERS) if args.target == "all" else [args.target]
    for name in targets:
        render, file_name = RENDERERS[name]
        if args.out:
            save_preview(render(False), args.out)
            print("wrote", args.out)
            continue
        for dark, suffix in ((False, ""), (True, "-night")):
            path = f"androidApp/src/main/res/drawable{suffix}/{file_name}.png"
            save_preview(render(dark), path)
            print("wrote", path)


if __name__ == "__main__":
    sys.exit(main())
