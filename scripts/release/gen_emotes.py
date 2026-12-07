"""Erzeugt emotes.json (Mod-Resources und Launcher): Emotes als Keyframes je Koerperteil.
Winkel in Grad wie bei ModelPart (x: negativ = Arm nach vorn/oben, Kopf positiv = nach unten; z am rechten Arm positiv = nach aussen,
am linken Arm negativ = nach aussen; y am rechten Arm negativ = zur Koerpermitte). Teile: head, body, rightArm, leftArm, rightLeg, leftLeg.
Keyframe = [Zeit in s, x, y, z]; zwischen den Keys wird weich uebergeblendet. loop = laeuft, bis man sich bewegt.
Aufruf: python scripts/release/gen_emotes.py"""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
E = {}


def emote(name, length, loop=False, **parts):
    E[name] = {'len': length, 'loop': loop, 'parts': {k: [[round(a, 3) for a in key] for key in v] for k, v in parts.items()}}


def osc(t0, t1, step, a, b):
    """Wechsel zwischen den Posen a und b (je (x, y, z)) von t0 bis t1."""
    out, t, k = [], t0, 0
    while t <= t1 + 1e-6:
        out.append([t, *(a if k % 2 == 0 else b)])
        t += step
        k += 1
    return out


Z = (0, 0, 0)
emote('wave', 2.6, rightArm=[[0, *Z]] + osc(0.3, 2.1, 0.3, (-10, 0, 150), (-10, 0, 115)) + [[2.6, *Z]], head=[[0, *Z], [0.3, 0, 0, -8], [2.2, 0, 0, -8], [2.6, *Z]])
emote('clap', 2.4, rightArm=[[0, *Z]] + osc(0.25, 2.05, 0.15, (-70, -32, 0), (-70, -10, 0)) + [[2.4, *Z]],
      leftArm=[[0, *Z]] + osc(0.25, 2.05, 0.15, (-70, 32, 0), (-70, 10, 0)) + [[2.4, *Z]], head=[[0, *Z], [0.3, 8, 0, 0], [2.1, 8, 0, 0], [2.4, *Z]])
emote('bow', 2.2, head=[[0, *Z], [0.4, 50, 0, 0], [1.5, 50, 0, 0], [2.2, *Z]], body=[[0, *Z], [0.4, 18, 0, 0], [1.5, 18, 0, 0], [2.2, *Z]],
      rightArm=[[0, *Z], [0.4, -55, -45, 0], [1.5, -55, -45, 0], [2.2, *Z]], leftArm=[[0, *Z], [0.4, 25, 0, -8], [1.5, 25, 0, -8], [2.2, *Z]])
emote('point', 2.0, rightArm=[[0, *Z], [0.25, -90, -8, 0], [1.6, -90, -8, 0], [2.0, *Z]], head=[[0, *Z], [0.25, 0, -8, 0], [1.6, 0, -8, 0], [2.0, *Z]])
emote('shrug', 1.8, rightArm=[[0, *Z], [0.3, -25, 0, 35], [1.3, -25, 0, 35], [1.8, *Z]], leftArm=[[0, *Z], [0.3, -25, 0, -35], [1.3, -25, 0, -35], [1.8, *Z]],
      head=[[0, *Z], [0.3, 0, 0, 12], [1.3, 0, 0, 12], [1.8, *Z]])
emote('salute', 2.2, rightArm=[[0, *Z], [0.3, -140, -48, 0], [1.8, -140, -48, 0], [2.2, *Z]], head=[[0, *Z], [0.3, -5, 0, 0], [1.8, -5, 0, 0], [2.2, *Z]])
emote('cheer', 2.6, rightArm=[[0, *Z]] + osc(0.3, 2.1, 0.25, (0, 0, 165), (-20, 0, 140)) + [[2.6, *Z]],
      leftArm=[[0, *Z]] + osc(0.3, 2.1, 0.25, (0, 0, -165), (-20, 0, -140)) + [[2.6, *Z]], head=[[0, *Z], [0.3, -18, 0, 0], [2.1, -18, 0, 0], [2.6, *Z]])
emote('facepalm', 2.6, rightArm=[[0, *Z], [0.35, -128, -42, 0], [2.1, -128, -42, 0], [2.6, *Z]], head=[[0, *Z], [0.35, 28, 0, 0]] + osc(0.6, 1.8, 0.4, (28, -10, 0), (28, 10, 0)) + [[2.1, 28, 0, 0], [2.6, *Z]])
emote('thinking', 3.0, rightArm=[[0, *Z], [0.4, -118, -38, 0], [2.6, -118, -38, 0], [3.0, *Z]], leftArm=[[0, *Z], [0.4, -38, 32, 0], [2.6, -38, 32, 0], [3.0, *Z]],
      head=[[0, *Z], [0.4, 8, 0, 10], [1.5, 8, 0, 4], [2.6, 8, 0, 10], [3.0, *Z]])
emote('heart', 2.6, rightArm=[[0, *Z], [0.35, -125, -24, 0], [2.2, -125, -24, 0], [2.6, *Z]], leftArm=[[0, *Z], [0.35, -125, 24, 0], [2.2, -125, 24, 0], [2.6, *Z]],
      head=[[0, *Z], [0.35, -6, 0, 0]] + osc(0.6, 2.0, 0.35, (-6, 0, 8), (-6, 0, -8)) + [[2.6, *Z]])
emote('dab', 2.0, rightArm=[[0, *Z], [0.15, -10, 0, 128], [1.6, -10, 0, 128], [2.0, *Z]], leftArm=[[0, *Z], [0.15, -112, 62, 0], [1.6, -112, 62, 0], [2.0, *Z]],
      head=[[0, *Z], [0.15, 38, 18, 12], [1.6, 38, 18, 12], [2.0, *Z]], body=[[0, *Z], [0.15, 6, 8, 0], [1.6, 6, 8, 0], [2.0, *Z]])
emote('zombie', 3.2, loop=True, rightArm=osc(0, 3.2, 0.4, (-90, -4, 0), (-84, 4, 0)), leftArm=osc(0, 3.2, 0.4, (-84, 4, 0), (-90, -4, 0)),
      rightLeg=osc(0, 3.2, 0.4, (25, 0, 0), (-25, 0, 0)), leftLeg=osc(0, 3.2, 0.4, (-25, 0, 0), (25, 0, 0)), head=osc(0, 3.2, 0.8, (10, 0, 6), (10, 0, -6)))
ROBOT = [(-90, 0, 0), (0, 0, 90), (-90, 0, 90), (-180, 0, 0)]
emote('robot', 4.0, loop=True,
      rightArm=[k for i in range(8) for k in ([i * 0.5, *ROBOT[i % 4]], [i * 0.5 + 0.42, *ROBOT[i % 4]])] + [[4.0, *ROBOT[0]]],
      leftArm=[k for i in range(8) for k in ([i * 0.5, ROBOT[(i + 2) % 4][0], 0, -ROBOT[(i + 2) % 4][2]], [i * 0.5 + 0.42, ROBOT[(i + 2) % 4][0], 0, -ROBOT[(i + 2) % 4][2]])] + [[4.0, ROBOT[2][0], 0, -ROBOT[2][2]]],
      head=[k for i in range(8) for k in ([i * 0.5, 0, (-30, 0, 30, 0)[i % 4], 0], [i * 0.5 + 0.42, 0, (-30, 0, 30, 0)[i % 4], 0])] + [[4.0, 0, -30, 0]])
emote('floss', 3.2, loop=True,
      rightArm=[[i * 0.2, *((18, 0, 30) if i % 2 == 0 else (-18, 0, -30))] for i in range(17)],
      leftArm=[[i * 0.2, *((-18, 0, 30) if i % 2 == 0 else (18, 0, -30))] for i in range(17)],
      body=[[i * 0.2, 0, 0, (6 if i % 2 == 0 else -6)] for i in range(17)],
      rightLeg=[[i * 0.2, 0, 0, (-6 if i % 2 == 0 else 6)] for i in range(17)], leftLeg=[[i * 0.2, 0, 0, (-6 if i % 2 == 0 else 6)] for i in range(17)])

emote('victory', 2.4, rightArm=[[0, *Z]] + osc(0.25, 1.9, 0.28, (-10, 0, 172), (-30, 0, 140)) + [[2.4, *Z]], leftArm=[[0, *Z], [0.25, -20, 0, -18], [1.9, -20, 0, -18], [2.4, *Z]],
        head=[[0, *Z], [0.25, -20, 0, 0], [1.9, -20, 0, 0], [2.4, *Z]])
emote('kneel', 2.8, rightLeg=[[0, *Z], [0.35, -90, 0, 0], [2.3, -90, 0, 0], [2.8, *Z]], leftLeg=[[0, *Z], [0.35, 70, 0, 0], [2.3, 70, 0, 0], [2.8, *Z]],
      body=[[0, *Z], [0.35, 12, 0, 0], [2.3, 12, 0, 0], [2.8, *Z]], head=[[0, *Z], [0.35, 30, 0, 0], [2.3, 30, 0, 0], [2.8, *Z]],
      rightArm=[[0, *Z], [0.35, -70, -20, 0], [2.3, -70, -20, 0], [2.8, *Z]])
emote('airguitar', 3.2, loop=True, leftArm=[[0, -70, 40, 0], [3.2, -70, 40, 0]], rightArm=osc(0, 3.2, 0.2, (-40, -30, 0), (-20, -30, 0)),
      head=osc(0, 3.2, 0.4, (25, 0, 0), (-10, 0, 0)), body=osc(0, 3.2, 0.8, (0, 0, 4), (0, 0, -4)))
emote('dance', 3.2, loop=True,
      rightArm=[[i * 0.2, *((-160, 0, 20) if i % 4 == 0 else (-120, 0, 60) if i % 4 == 1 else (-160, 0, 20) if i % 4 == 2 else (-60, 0, 10))] for i in range(17)],
      leftArm=[[i * 0.2, *((-60, 0, -10) if i % 4 == 0 else (-160, 0, -20) if i % 4 == 1 else (-120, 0, -60) if i % 4 == 2 else (-160, 0, -20))] for i in range(17)],
      rightLeg=[[i * 0.2, *((-20, 0, 6) if i % 2 == 0 else (10, 0, 0))] for i in range(17)], leftLeg=[[i * 0.2, *((10, 0, 0) if i % 2 == 0 else (-20, 0, -6))] for i in range(17)],
      body=[[i * 0.2, 0, (12 if i % 2 == 0 else -12), 0] for i in range(17)], head=[[i * 0.2, (-8 if i % 2 == 0 else 6), 0, 0] for i in range(17)])

ORDER = ['wave', 'clap', 'bow', 'point', 'shrug', 'salute', 'cheer', 'facepalm', 'thinking', 'heart', 'dab', 'zombie', 'robot', 'floss', 'victory', 'kneel', 'airguitar', 'dance']
out = json.dumps({k: E[k] for k in ORDER}, separators=(',', ':'))
for p in ('mod/src/main/resources/assets/aurora_boost/emotes.json', 'renderer/assets/cosmetics/emotes.json'):
    (ROOT / p).write_text(out, encoding='utf-8')
print(len(E), 'Emotes,', len(out) // 1024, 'KB')
