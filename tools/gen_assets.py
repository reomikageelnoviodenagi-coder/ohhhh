"""Generates every placeholder texture, jumpscare image and sound for the mod.
Re-run any time:  python3 tools/gen_assets.py   (needs pillow, numpy, scipy, ffmpeg)
Or just replace the generated files with your own (same file names)."""
import os, subprocess, tempfile
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from scipy.io import wavfile

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
A = os.path.join(ROOT, "src/main/resources/assets/stalkermod")


# ----------------------------------------------------------------- entity skin
def stalker_textures():
    rng = np.random.default_rng(7)
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))

    def fill(box, base):
        x0, y0, x1, y1 = box
        for x in range(x0, x1):
            for y in range(y0, y1):
                n = int(rng.integers(-6, 7))
                img.putpixel((x, y), tuple(max(0, min(255, v + n)) for v in base) + (255,))

    coat, hood, leg, skin = (14, 14, 16), (9, 9, 11), (20, 20, 24), (190, 184, 172)
    fill((0, 0, 32, 16), hood)
    fill((16, 16, 40, 32), coat)
    fill((40, 16, 56, 32), coat)
    fill((0, 16, 16, 32), leg)
    fill((32, 48, 48, 64), coat)
    fill((16, 48, 32, 64), leg)
    fill((40, 29, 56, 32), skin)   # pale hands
    fill((32, 61, 48, 64), skin)
    fill((9, 9, 15, 16), skin)     # mask on the front of the head
    sockets = [(9, 11), (10, 11), (9, 12), (10, 12), (13, 11), (14, 11), (13, 12), (14, 12)]
    for p in sockets:
        img.putpixel(p, (0, 0, 0, 255))
    for x in range(10, 14):
        img.putpixel((x, 14), (0, 0, 0, 255))
    for x in (10, 12):
        img.putpixel((x, 13), (40, 30, 30, 255))
        img.putpixel((x, 15), (40, 30, 30, 255))
    for _ in range(40):            # blood stains on the coat
        x, y = int(rng.integers(16, 40)), int(rng.integers(20, 32))
        img.putpixel((x, y), (90 + int(rng.integers(0, 40)), 0, 0, 255))
    img.save(f"{A}/textures/entity/stalker.png")

    eyes = Image.new("RGBA", (64, 64), (0, 0, 0, 0))   # emissive layer
    for p in sockets:
        eyes.putpixel(p, (255, 35, 25, 255))
    for p in [(10, 12), (13, 12)]:
        eyes.putpixel(p, (255, 230, 200, 255))
    eyes.save(f"{A}/textures/entity/stalker_eyes.png")


def charm_texture():
    P = {".": (0, 0, 0, 0), "o": (60, 40, 10, 255), "g": (230, 180, 40, 255),
         "G": (255, 225, 110, 255), "r": (200, 20, 20, 255), "k": (15, 10, 10, 255)}
    rows = ["................", ".......oo.......", "......oGGo......", ".....oGggGo.....",
            "....oGggggGo....", "...oGggkkggGo...", "..oGgkkrrkkgGo..", "..oGgkrrrrkgGo..",
            "..oGgkkrrkkgGo..", "...oGggkkggGo...", "....oGggggGo....", ".....oGggGo.....",
            "......oGGo......", ".......oo.......", "................", "................"]
    img = Image.new("RGBA", (16, 16))
    for y, r in enumerate(rows):
        for x, c in enumerate(r):
            img.putpixel((x, y), P[c])
    img.save(f"{A}/textures/item/banishing_charm.png")


# -------------------------------------------------------------- jumpscare art
def scare(seed, variant):
    W, H = 1024, 576
    rng = np.random.default_rng(seed)
    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
    base = np.zeros((H, W, 3), np.float32)
    base[..., 0] = 14 + 45 * np.exp(-(((xx - W / 2) / 330) ** 2 + ((yy - H / 2) / 260) ** 2))
    base[..., 1] = 3
    base[..., 2] = 5
    img = Image.fromarray(base.clip(0, 255).astype(np.uint8)).convert("RGBA")
    cx, cy = W // 2, int(H * 0.55)
    fw, fh = [(235, 330), (270, 360), (330, 430)][variant]

    r = np.sqrt(((xx - cx) / fw) ** 2 + ((yy - cy) / fh) ** 2)
    shade = np.clip(1.0 - 0.75 * r ** 2.2, 0, 1)
    skin = np.array([212, 205, 190], np.float32)
    face = np.zeros((H, W, 4), np.float32)
    for c in range(3):
        face[..., c] = skin[c] * shade
    face[..., 3] = np.clip((1.0 - r) * 30, 0, 1) * 255
    img.alpha_composite(Image.fromarray(face.astype(np.uint8), "RGBA"))
    d = ImageDraw.Draw(img, "RGBA")

    ey = cy - int(fh * 0.22)
    ex = int(fw * 0.52)
    erx, ery = [(62, 88), (78, 110), (72, 96)][variant]
    for sx in (-1, 1):
        x = cx + sx * ex
        for k in range(3, 0, -1):
            d.ellipse([x - erx - k * 6, ey - ery - k * 6, x + erx + k * 6, ey + ery + k * 6],
                      fill=(0, 0, 0, 30 * (4 - k)))
        d.ellipse([x - erx, ey - ery, x + erx, ey + ery], fill=(0, 0, 0, 255))
        px = x + sx * (-12 if variant == 1 else 6)
        d.ellipse([px - 7, ey - 7, px + 7, ey + 7], fill=(255, 235, 225, 255))
        d.ellipse([px - 3, ey - 3, px + 3, ey + 3], fill=(200, 0, 0, 255))
        for _ in range(5):
            bx = x + int(rng.integers(-erx // 2, erx // 2))
            ln = int(rng.integers(60, 200))
            d.line([bx, ey + ery - 10, bx + int(rng.integers(-6, 6)), ey + ery + ln],
                   fill=(130, 0, 0, 190), width=int(rng.integers(3, 8)))

    my = cy + int(fh * 0.38)
    if variant == 0:   # gaping scream
        mrx, mry = int(fw * 0.42), int(fh * 0.34)
        d.ellipse([cx - mrx, my - mry, cx + mrx, my + mry], fill=(8, 0, 0, 255))
        d.ellipse([cx - mrx + 25, my - mry + 60, cx + mrx - 25, my + mry - 20], fill=(70, 0, 0, 255))
        for i in range(11):
            x0 = cx - mrx + 18 + i * (2 * mrx - 36) / 11
            ty = my - mry * np.sqrt(max(0, 1 - ((x0 - cx) / mrx) ** 2)) + 6
            d.polygon([(x0, ty), (x0 + 22, ty), (x0 + 11, ty + 45 + int(rng.integers(0, 20)))],
                      fill=(225, 215, 180, 255))
    elif variant == 1:  # wide grin
        pts = [(cx + t, my + int(60 * np.cos(t / (fw * 0.9) * np.pi)) + 20) for t in range(-fw, fw, 6)]
        d.line(pts, fill=(10, 0, 0, 255), width=36)
        for (x, y) in pts[::2]:
            d.polygon([(x - 7, y - 14), (x + 7, y - 14), (x, y + 24 + int(rng.integers(0, 12)))],
                      fill=(230, 222, 190, 255))
    else:               # hooded close-up with stitched mouth
        d.polygon([(0, 0), (W, 0), (W, ey - 20), (cx + 120, ey - 70), (cx, ey - 140),
                   (cx - 120, ey - 70), (0, ey - 20)], fill=(4, 4, 5, 255))
        d.polygon([(0, H), (0, ey + 60), (cx - fw, ey + 20), (cx - fw // 2, H)], fill=(4, 4, 5, 255))
        d.polygon([(W, H), (W, ey + 60), (cx + fw, ey + 20), (cx + fw // 2, H)], fill=(4, 4, 5, 255))
        d.rectangle([cx - 90, my - 5, cx + 90, my + 8], fill=(10, 0, 0, 255))
        for i in range(-4, 5):
            d.line([cx + i * 20, my - 22, cx + i * 20, my + 28], fill=(30, 20, 20, 255), width=4)

    for _ in range(18):  # cracks
        x, y = cx + int(rng.integers(-fw, fw)), cy + int(rng.integers(-fh, fh))
        pts = [(x, y)]
        for _ in range(6):
            x += int(rng.integers(-30, 30))
            y += int(rng.integers(5, 40))
            pts.append((x, y))
        d.line(pts, fill=(25, 15, 15, 150), width=2)

    out = img.convert("RGB").filter(ImageFilter.GaussianBlur(0.9))
    arr = np.asarray(out).astype(np.float32)
    arr[..., 0] = np.roll(arr[..., 0], 7, axis=1)    # chromatic aberration
    arr[..., 2] = np.roll(arr[..., 2], -7, axis=1)
    arr += rng.normal(0, 14, arr.shape[:2])[..., None]
    arr *= np.array([1.12, 0.92, 0.92], np.float32)
    vig = np.clip(1.15 - 0.9 * (((xx - W / 2) / (W * 0.6)) ** 2 + ((yy - H / 2) / (H * 0.7)) ** 2), 0.15, 1)
    arr *= vig[..., None]
    Image.fromarray(arr.clip(0, 255).astype(np.uint8)).save(f"{A}/textures/gui/jumpscare_{variant}.png")


# ------------------------------------------------------------------ audio
SR = 44100
rng = np.random.default_rng(3)


def T(d):
    return np.linspace(0, d, int(SR * d), endpoint=False)


def norm(x, p=0.92):
    return x / (np.max(np.abs(x)) + 1e-9) * p


def band(x, lo, hi):
    X = np.fft.rfft(x)
    f = np.fft.rfftfreq(len(x), 1 / SR)
    X[(f < lo) | (f > hi)] = 0
    return np.fft.irfft(X, len(x))


def saw(freq):
    return 2 * ((np.cumsum(freq) / SR) % 1) - 1


def fade(x, a=0.005, b=0.05):
    x = x.copy()
    na, nb = int(SR * a), int(SR * b)
    x[:na] *= np.linspace(0, 1, na)
    x[-nb:] *= np.linspace(1, 0, nb)
    return x


def save(name, x):
    x = fade(norm(x))
    with tempfile.TemporaryDirectory() as td:
        w = os.path.join(td, "a.wav")
        wavfile.write(w, SR, (x * 32767).astype(np.int16))
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", w, "-ac", "1", "-c:a", "libvorbis",
                        "-q:a", "4", f"{A}/sounds/{name}.ogg"], check=True)


def audio():
    t = T(1.8)                                         # full jumpscare scream
    f1 = 700 + 900 * np.minimum(t / 0.6, 1) + 45 * np.sin(2 * np.pi * 13 * t)
    scr = np.tanh(3 * (0.5 * saw(f1) + 0.5 * saw(f1 * 1.4142))) * np.exp(-t * 1.3) * (1 - np.exp(-t * 300))
    boom = np.sin(2 * np.pi * np.cumsum(30 + 70 * np.exp(-t * 5)) / SR) * np.exp(-t * 3.5) * 1.4
    save("jumpscare", 0.7 * scr + 0.35 * rng.normal(0, 1, len(t)) * np.exp(-t * 4) + boom)

    t = T(1.1)                                         # short sting
    f = 1100 + 40 * np.sin(2 * np.pi * 9 * t)
    st = np.tanh(2 * (saw(f) + saw(f * 1.06) * 0.8)) * np.exp(-t * 3) * (1 - np.exp(-t * 400))
    save("sting", st * 0.8 + np.sin(2 * np.pi * np.cumsum(45 + 60 * np.exp(-t * 8)) / SR) * np.exp(-t * 5))

    t = T(0.7)                                         # static burst
    gate = (rng.random(len(t) // 400 + 1) > 0.35).repeat(400)[:len(t)]
    save("static_burst", band(rng.normal(0, 1, len(t)), 300, 9000) * gate * np.exp(-t * 2.2))

    t = T(1.1)                                         # heartbeat (lub-dub)
    def thump(t0):
        tt = np.maximum(t - t0, 0)
        return np.sin(2 * np.pi * np.cumsum(55 + 40 * np.exp(-tt * 30)) / SR) * np.exp(-tt * 14) * (t >= t0)
    save("heartbeat", thump(0.0) + 0.8 * thump(0.3))

    t = T(3.2)                                         # whisper
    mod = np.abs(band(rng.normal(0, 1, len(t)), 0, 7))
    mod = mod / mod.max()
    w = band(rng.normal(0, 1, len(t)), 1800, 6500) * mod ** 1.5
    w = w + 0.5 * np.roll(w, int(SR * 0.09))
    save("whisper", w * np.sin(np.pi * t / 3.2))

    t = T(0.4)                                         # footstep thud
    save("step", band(rng.normal(0, 1, len(t)), 40, 400) * np.exp(-t * 22)
         + np.sin(2 * np.pi * 62 * t) * np.exp(-t * 16))

    t = T(1.8)                                         # growl
    env = np.sin(np.pi * t / 1.8)
    save("growl", np.tanh(2 * saw(48 + 10 * np.sin(2 * np.pi * 3 * t))) * (0.6 + 0.4 * np.sin(2 * np.pi * 28 * t)) * env
         + band(rng.normal(0, 1, len(t)), 80, 700) * 0.4 * env)

    t = T(6.0)                                         # chase bed
    pulse = (np.sin(2 * np.pi * 2 * t) > 0.6) * np.exp(-((t * 2) % 1) * 6)
    pad = np.sin(2 * np.pi * 233 * t) + np.sin(2 * np.pi * 247 * t) + 0.6 * np.sin(2 * np.pi * 349 * t)
    drone = np.tanh(1.5 * saw(55 + 0 * t)) * (0.6 + 0.4 * np.sin(2 * np.pi * 5 * t))
    save("chase", drone * 0.7 + pad * 0.12 * (0.3 + t / 6) + pulse * np.sin(2 * np.pi * 70 * t) * 0.9)

    t = T(1.6)                                         # charm banish chime
    s = 0 * t
    for i, fr in enumerate([523, 659, 784, 1047, 1319]):
        s = s + np.sin(2 * np.pi * fr * t) * np.exp(-np.maximum(t - 0.12 * i, 0) * 3) * (t >= 0.12 * i)
    save("banish", s)


if __name__ == "__main__":
    stalker_textures()
    charm_texture()
    for v in range(3):
        scare(100 + v, v)
    audio()
    print("assets generated")
