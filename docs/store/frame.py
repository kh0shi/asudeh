"""قاب‌بندی تصاویر فروشگاه آسوده برای کافه‌بازار و مایکت (۱۰۸۰×۱۹۲۰).

الگوبرداری‌شده از ساختار قاب گوشی در پروژهٔ کاغذ، با رنگ‌مایهٔ شن و سبز آرام
آسوده (`AsudehColors.Sand` و `AsudehColors.Calm`) و قلم وزیرمتن.
"""
import os
from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont

SP = os.environ.get("SHOTS_DIR", "/tmp/asudeh_raw")
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "screenshots")
FONT = os.path.join(
    os.path.dirname(os.path.abspath(__file__)),
    "../../core/ui/src/main/res/font/vazirmatn.ttf",
)

W, H = 1080, 1920
TOP = (247, 244, 238)       # هم‌خانواده با شن آسوده، کمی روشن‌تر تا گوشی برجسته شود
BOTTOM = (228, 236, 232)    # سایهٔ ملایم سبز-خاکستری آرام
INK = (30, 82, 71)          # هم‌خانواده با سبز آرام برند (`AsudehColors.Calm`)
BEZEL = (18, 18, 20)

CAP_Y = 122
STATUS_BAR_INK_TOP = 8
PHONE_TOP = 296

SHOTS = [
    ("inbox",        "صندوق پیامک تمیز، بدون تبلیغات مزاحم"),
    ("promo",        "تبلیغات به‌صورت خودکار جدا می‌شوند"),
    ("why",          "توضیح ساده برای هر پیامک پنهان‌شده"),
    ("scam",         "هشدار کلاهبرداری و قفل کردن لینک جعلی"),
    ("conversation", "کپی خودکار رمز و کارت با تقویم شمسی"),
    ("dark",         "پوستهٔ روشن، تیره و سیاه کامل"),
    ("rules",        "قواعد شما همیشه بر تشخیص خودکار مقدم است"),
    ("settings",     "کاملاً آفلاین، بدون دسترسی به اینترنت"),
]


def scrub_status_icon(im):
    """پاک کردن نشان سپر شبیه‌ساز کنار ساعت در نوار وضعیت."""
    px = im.load()
    bg = px[420, 40]
    band = range(8, 74)
    runs, cur = [], None
    for x in range(30, 360):
        ink = any(sum(abs(a - b) for a, b in zip(px[x, y], bg)) > 40 for y in band)
        if ink and cur is None:
            cur = x
        elif not ink and cur is not None:
            runs.append((cur, x - 1))
            cur = None
    if len(runs) < 2:
        return im
    x0, x1 = runs[-1]
    if not (18 <= x1 - x0 <= 52 and x0 - runs[-2][1] >= 12):
        return im
    x0, x1, src = x0 - 6, x1 + 6, x1 + 22
    for y in range(4, 78):
        c = px[src, y]
        for x in range(x0, x1 + 1):
            px[x, y] = c
    return im


def inset_for_corners(shot, p):
    """افزودن حاشیهٔ هم‌رنگ لبه تا گرد کردن گوشهٔ نمایشگر ساعت را نبرد."""
    w, h = shot.size
    out = Image.new("RGB", (w + 2 * p, h + 2 * p))
    out.paste(shot, (p, p))
    out.paste(shot.crop((0, 0, w, 1)).resize((w, p)), (p, 0))
    out.paste(shot.crop((0, h - 1, w, h)).resize((w, p)), (p, h + p))
    out.paste(shot.crop((0, 0, 1, h)).resize((p, h)), (0, p))
    out.paste(shot.crop((w - 1, 0, w, h)).resize((p, h)), (w + p, p))
    for (sx, sy), (dx, dy) in (
        ((0, 0), (0, 0)),
        ((w - 1, 0), (w + p, 0)),
        ((0, h - 1), (0, h + p)),
        ((w - 1, h - 1), (w + p, h + p)),
    ):
        out.paste(shot.crop((sx, sy, sx + 1, sy + 1)).resize((p, p)), (dx, dy))
    return out


def ground():
    g = Image.new("RGB", (1, H))
    d = ImageDraw.Draw(g)
    for y in range(H):
        t = y / (H - 1)
        d.point((0, y), tuple(round(a + (b - a) * t) for a, b in zip(TOP, BOTTOM)))
    return g.resize((W, H))


SS = 4


def rounded(size, radius, inset=0):
    w, h = size
    m = Image.new("L", (w * SS, h * SS), 0)
    ImageDraw.Draw(m).rounded_rectangle(
        [inset * SS, inset * SS, (w - inset) * SS - 1, (h - inset) * SS - 1],
        max(radius - inset, 0) * SS,
        fill=255,
    )
    return m.resize((w, h), Image.LANCZOS)


def phone(shot, screen_h):
    pad = 13
    sw = round(screen_h * shot.width / shot.height)
    r_screen = round((sw + 2 * pad) * 0.115) - pad

    y = STATUS_BAR_INK_TOP * sw / shot.width
    bite = r_screen - (max(r_screen ** 2 - (r_screen - min(y, r_screen)) ** 2, 0)) ** 0.5
    shot = inset_for_corners(shot, max(1, round(bite * 1.25 * shot.width / sw)))

    sw = round(screen_h * shot.width / shot.height)
    bw, bh = sw + 2 * pad, screen_h + 2 * pad
    r_body = round(bw * 0.115)
    r_screen = r_body - pad

    body = Image.new("RGBA", (bw, bh), (0, 0, 0, 0))
    outer = rounded((bw, bh), r_body)
    body.paste(Image.new("RGB", (bw, bh), BEZEL), (0, 0), outer)

    screen = shot.resize((sw, screen_h), Image.LANCZOS)
    body.paste(screen, (pad, pad), rounded((sw, screen_h), r_screen))

    ring = ImageChops.subtract(outer, rounded((bw, bh), r_body, inset=3))
    body.paste(Image.new("RGB", (bw, bh), (96, 100, 108)), (0, 0), ring)

    d = ImageDraw.Draw(body)
    cr = round(sw * 0.019)
    cx, cy = pad + sw // 2, pad + round(screen_h * 0.032)
    hole = Image.new("RGBA", (cr * 4, cr * 4), (0, 0, 0, 0))
    ImageDraw.Draw(hole).ellipse([0, 0, cr * 4 - 1, cr * 4 - 1], fill=(8, 8, 10, 255))
    hole = hole.resize((cr * 2, cr * 2), Image.LANCZOS)
    body.alpha_composite(hole, (cx - cr, cy - cr))

    body.putalpha(outer)
    return body


def load_font(size):
    f = ImageFont.truetype(FONT, size)
    try:
        f.set_variation_by_axes([600])  # SemiBold روی وزیرمتن متغیر
    except Exception:
        pass
    return f


def caption(d, text):
    size = 50
    while size > 28:
        f = load_font(size)
        if d.textlength(text, font=f, direction="rtl", language="fa") <= W - 140:
            break
        size -= 2
    f = load_font(size)
    w = d.textlength(text, font=f, direction="rtl", language="fa")
    d.text(((W - w) / 2, CAP_Y), text, font=f, fill=INK, direction="rtl", language="fa", anchor="la")


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    GROUND = ground()
    for i, (name, text) in enumerate(SHOTS, start=1):
        shot = scrub_status_icon(Image.open(f"{SP}/{name}.png").convert("RGB"))
        canvas = GROUND.copy()
        caption(ImageDraw.Draw(canvas), text)

        body = phone(shot, H - PHONE_TOP - 60 - 24)
        bx = (W - body.width) // 2

        shadow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        shadow.paste(
            Image.new("RGB", body.size, (20, 32, 28)),
            (bx, PHONE_TOP + 18),
            rounded(body.size, round(body.width * 0.125)).point(lambda v: v * 68 // 255),
        )
        canvas = Image.alpha_composite(canvas.convert("RGBA"), shadow.filter(ImageFilter.GaussianBlur(22)))
        canvas.paste(body, (bx, PHONE_TOP), body)

        path = f"{OUT}/{i:02d}-{name}.png"
        canvas.convert("RGB").save(path, "PNG", optimize=True)
        print(path)
