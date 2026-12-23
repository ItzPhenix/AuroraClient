import os
import sys
import numpy as np
from PIL import Image
from scipy import ndimage as nd

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
SIZE = (2048, 1152)
PHASES = ['night', 'dusk', 'gold', 'day']


def load(p):
    return np.asarray(Image.open(p).convert('RGB')).astype(np.float32) / 255


def sky_mask(plain, kind):
    sky = (plain[..., 2] > 0.965) & (plain[..., 2] - plain[..., 0] > 0.17)
    return nd.binary_closing(sky, iterations=1) & (kind != 200)


def clean(img, alpha):
    solid = alpha > 0.995
    idx = nd.distance_transform_edt(~solid, return_distances=False, return_indices=True)
    return np.where(solid[..., None], img, img[idx[0], idx[1]])


def save(a, path, q=84):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    mode = 'RGBA' if a.shape[2] == 4 else 'RGB'
    Image.fromarray((np.clip(a, 0, 1) * 255 + 0.5).astype(np.uint8), mode).resize(SIZE, Image.LANCZOS).save(path, quality=q, method=6)
    print(os.path.relpath(path, ROOT), os.path.getsize(path) // 1024, 'KB')


def outdoor(scene, src, name, times):
    out = os.path.join(ROOT, 'renderer', 'assets', 'bg', scene)
    kind = np.asarray(Image.open(os.path.join(src, f'mask_{name}.png')).convert('RGB'))
    kind = kind[..., 0] if scene == 'ocean' else np.zeros(kind.shape[:2], np.uint8)
    plain = load(os.path.join(src, f'style_fix_{name}_plain.png'))
    hole = sky_mask(plain, kind) | (kind == 200)
    alpha = 1 - hole.astype(np.float32)
    alpha = nd.gaussian_filter(alpha, 0.7)
    alpha = np.clip((alpha - 0.25) / 0.7, 0, 1)
    for p, t in zip(PHASES, times):
        img = load(os.path.join(src, f'style_fix_{name}_{t}.png'))
        if p == 'dusk':
            gold = load(os.path.join(src, f'style_fix_{name}_{times[2]}.png'))
            night = load(os.path.join(src, f'style_fix_{name}_{times[0]}.png'))
            img = np.clip(night * 0.8 + gold * np.array([0.3, 0.2, 0.3], np.float32), 0, 1)
        save(np.concatenate([clean(img, alpha), alpha[..., None]], 2), os.path.join(out, f'ground-{p}.webp'))


def indoor(scene, src, name, time):
    out = os.path.join(ROOT, 'renderer', 'assets', 'bg', scene)
    raw = np.asarray(Image.open(os.path.join(src, f'mask_{name}.png')).convert('RGB'))
    img = load(os.path.join(src, f'style_fix_{name}_{time}.png'))
    kind = raw[..., 0]
    if scene == 'nether':
        hot = (img[..., 0] > 0.8) & (img[..., 1] > 0.3) & (img[..., 2] < 0.45)
        hot = nd.binary_closing(hot | (kind == 255), iterations=2)
        lava = nd.gaussian_filter(hot.astype(np.float32), 1.0)
        img = img * (1 - lava[..., None]) + img * np.array([0.8, 0.5, 0.3], np.float32) * lava[..., None]
        glow = np.clip(nd.gaussian_filter(lava, 60) * 1.4, 0, 1)
        mask = np.stack([lava, glow, np.zeros_like(lava)], 2)
    else:
        plain = load(os.path.join(src, f'style_fix_{name}_plain.png'))
        sky = nd.gaussian_filter((kind == 0).astype(np.float32), 0.8)
        lit = (raw[..., 2] > 60) & (plain.max(2) > 0.4)
        glow = np.clip(nd.gaussian_filter(lit.astype(np.float32), 22) * 3, 0, 1)
        img = clean(img, 1 - sky)
        mask = np.stack([sky, glow, np.zeros_like(sky)], 2)
    save(img, os.path.join(out, 'ground.webp'), 88)
    save(mask, os.path.join(out, 'mask.webp'), 92)


scene, src, name = sys.argv[1:4]
times = sys.argv[4].split(',')
if scene in ('cherry', 'ocean'):
    outdoor(scene, src, name, times)
else:
    indoor(scene, src, name, times[0])
