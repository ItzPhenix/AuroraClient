import json, os, subprocess
from PIL import Image
R = os.path.dirname(os.path.abspath(__file__)); ROOT = os.path.dirname(R)
L = ROOT + '/mod/src/main/resources/assets/aurora_boost/lang/'
lang = {l: json.load(open(L + f, encoding='utf8')) for l, f in (('de', 'de_de.json'), ('en', 'en_us.json'))}
cat = json.loads(subprocess.check_output(['node', '-e', "process.env.ALLOW_OFFLINE='true';process.env.DATA_DIR=require('os').tmpdir()+'/gs'+Date.now();require('fs').mkdirSync(process.env.DATA_DIR,{recursive:true});const s=require('./hub/server');console.log(JSON.stringify(Object.keys(s.catalog())));process.exit(0)"], cwd=ROOT))
def name(l, k):
    c, i = k.split(':', 1)
    for key in (f'aurora_boost.cos.{c}.{i}', f'aurora_boost.emote.{i}'):
        if c == 'emote' and key.startswith('aurora_boost.cos'): continue
        if key in lang[l]: return lang[l][key]
    return i.capitalize()
items = {k: {'de': name('de', k), 'en': name('en', k)} for k in cat}
json.dump(items, open(R + '/assets/store-items.json', 'w', encoding='utf8'), ensure_ascii=False, separators=(',', ':'))
out = R + '/assets/img/store'; os.makedirs(out, exist_ok=True)
n = 0
for k in cat:
    c, i = k.split(':', 1)
    src = f'{ROOT}/renderer/assets/cosmetics/cape/{i}.png'
    if c != 'cape' or not os.path.exists(src): continue
    im = Image.open(src).convert('RGBA'); w, h = im.size; sx, sy = w / 64, h / 32
    im.crop((round(sx), round(sy), round(11 * sx), round(17 * sy))).resize((60, 96), Image.LANCZOS).save(f'{out}/cape-{i}.webp', quality=82)
    n += 1
print(len(items), 'Items,', n, 'Cape-Bilder')
