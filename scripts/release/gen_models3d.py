"""Erzeugt die 3D-Cosmetics: cosmetics3d.json (Mod und Launcher) und cosmetics3d.js (Launcher).

Einheit 1/16 Block, Modellraum wie Vanilla (y nach unten). Fluegel haengen am Koerper (0,0,0 = Schultermitte, Ruecken bei z=+2),
Huete am Kopf (0,0,0 = Kopfmitte unten). Formen und Format: mesh3d.py, Modelle: models3d_wings.py und models3d_hats.py.
"""
import json
from pathlib import Path
import models3d_elytra
import models3d_hats
import models3d_more
import models3d_wings
import models3d_pets
import models3d_auras
import models3d_backs
import models3d_faces
import models3d_drop2 as D2
import importlib
DROPS = []
for _n in range(3, 100):
    if not (Path(__file__).parent / f'models3d_drop{_n}.py').exists(): break
    DROPS.append(importlib.import_module(f'models3d_drop{_n}'))

ROOT = Path(__file__).resolve().parents[2]
M = {**models3d_wings.M, **models3d_hats.M}
X = models3d_more.M
ORDER_W = ['angel', 'demon', 'dragon', 'fairy', 'phoenix', 'crystal', 'aurora', 'raven', 'monarch', 'frost', 'mecha']
ORDER_H = ['tophat', 'crown', 'wizard', 'cap', 'cowboy', 'pirate', 'santa', 'party', 'viking', 'bunny', 'cat', 'propeller', 'headphones', 'halo3d', 'devil', 'shades', 'auroracrown', 'beanie', 'chef', 'graduate', 'flowers', 'antlers', 'unicorn']
M.update(X)
M.update(D2.WINGS); M.update(D2.HATS)
ORDER_W += D2.ORDER_W
ORDER_H += D2.ORDER_H
for D in DROPS:
    M.update(D.WINGS); M.update(D.HATS)
    ORDER_W += D.ORDER_W
    ORDER_H += D.ORDER_H
out = {'wings': {k: M[k].export() for k in ORDER_W}, 'hats': {k: M[k].export() for k in ORDER_H},
       'elytra': {k: m.export() for k, m in models3d_elytra.M.items()}, 'capes': {k: list(v) for k, v in models3d_elytra.CAPES.items()},
       'pets': {k: models3d_pets.M[k].export() for k in models3d_pets.ORDER}, 'auras': {k: models3d_auras.M[k].export() for k in models3d_auras.ORDER},
       'backs': {k: models3d_backs.M[k].export() for k in models3d_backs.ORDER}, 'faces': {k: models3d_faces.M[k].export() for k in models3d_faces.ORDER}}
for sl, src, order in (('pets', D2.PETS, D2.ORDER_PET), ('auras', D2.AURAS, D2.ORDER_AURA), ('backs', D2.BACKS, D2.ORDER_BACK), ('faces', D2.FACES, D2.ORDER_FACE)):
    for k in order: out[sl][k] = src[k].export()
for D in DROPS:
    for sl, src, order in (('pets', D.PETS, D.ORDER_PET), ('auras', D.AURAS, D.ORDER_AURA), ('backs', D.BACKS, D.ORDER_BACK), ('faces', D.FACES, D.ORDER_FACE)):
        for k in order: out[sl][k] = src[k].export()
for k, v in out['wings'].items(): v['glide'] = {**models3d_more.GLIDE, **D2.GLIDE, **{g: v for D in DROPS for g, v in D.GLIDE.items()}}[k]
for k, v in out['elytra'].items(): v['glide'] = models3d_more.ELYTRA_GLIDE[k]
txt = json.dumps(out, separators=(',', ':'))
for p in ('mod/src/main/resources/assets/aurora_boost/cosmetics3d.json', 'renderer/assets/cosmetics/cosmetics3d.json'):
    (ROOT / p).write_text(txt, encoding='utf-8')
names = json.loads((ROOT / 'renderer/assets/cosmetics/names3d.json').read_text(encoding='utf-8'))
names = names.get('de', names)
(ROOT / 'renderer/assets/cosmetics/cosmetics3d.js').write_text('window.COS3D=' + json.dumps({'models': out, 'names': names}, separators=(',', ':'), ensure_ascii=False) + ';', encoding='utf-8')
print({k: sum(len(g['f']) for g in v['groups']) // 4 for k, v in {**out['wings'], **out['hats'], **out['elytra']}.items()}, len(txt) // 1024, 'KB')
for sl in ('pets', 'auras', 'backs', 'faces'): print(sl, {k: sum(len(g['f']) for g in v['groups']) // 4 for k, v in out[sl].items()})
