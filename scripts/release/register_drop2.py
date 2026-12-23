"""Traegt die Cosmetics aus Drop 2 (0.6.50) ueberall ein: Hub-Katalog (TIERS), Namen (names3d.json, Mod-Sprachdateien, lang-en.js),
Listen in Mod (Cosmetics.java) und Launcher (main.js COS, app.js COSM.capes/EMOTES). Mehrfach ausfuehrbar (traegt nichts doppelt ein).
Danach gen_models3d.py laufen lassen (names3d.json landet in cosmetics3d.js).
Aufruf: python scripts/release/register_drop2.py"""
import json
import re
from collections import OrderedDict
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]

ITEMS = [
    ('cape', 'tempest', 'divine', 'Sturmgott', 'Storm god'),
    ('wing3', 'storm', 'divine', 'Sturmschwingen', 'Storm wings'),
    ('pet', 'thunderbird', 'divine', 'Donnervogel', 'Thunderbird'),
    ('aura', 'tempest', 'divine', 'Sturmgott', 'Storm god'),
    ('back', 'stormhammer', 'divine', 'Sturmhammer', 'Storm hammer'),
    ('face', 'tempest', 'divine', 'Sturmmaske', 'Storm mask'),
    ('cape', 'shogun', 'divine', 'Shogun', 'Shogun'),
    ('wing3', 'sakura', 'divine', 'Kirschblütenschwingen', 'Cherry blossom wings'),
    ('hat', 'kabuto', 'divine', 'Kabuto', 'Kabuto'),
    ('pet', 'kitsune', 'divine', 'Kitsune', 'Kitsune'),
    ('aura', 'sakura', 'divine', 'Kirschblütensturm', 'Cherry blossom storm'),
    ('back', 'shogun', 'divine', 'Banner des Shoguns', 'Shogun banner'),
    ('face', 'kitsune', 'divine', 'Kitsune-Maske', 'Kitsune mask'),
    ('wing3', 'void', 'mythic', 'Leerenschwingen', 'Void wings'),
    ('pet', 'blackhole', 'mythic', 'Schwarzes Loch', 'Black hole'),
    ('cape', 'hyperspace', 'mythic', 'Hyperraum', 'Hyperspace'),
    ('wing3', 'cyber', 'legendary', 'Neon-Cyber', 'Neon cyber'),
    ('back', 'cybercore', 'legendary', 'Cyberkern', 'Cyber core'),
    ('aura', 'shadow', 'legendary', 'Schattenflammen', 'Shadow flames'),
    ('cape', 'inferno', 'legendary', 'Inferno', 'Inferno'),
    ('hat', 'neonhorns', 'legendary', 'Neonhörner', 'Neon horns'),
    ('emote', 'dance', 'legendary', 'Tanzen', 'Dance', '💃'),
    ('wing3', 'bone', 'epic', 'Knochenschwingen', 'Bone wings'),
    ('hat', 'witch', 'epic', 'Hexenhut', 'Witch hat'),
    ('pet', 'koi', 'epic', 'Koi', 'Koi'),
    ('aura', 'matrix', 'epic', 'Matrix', 'Matrix'),
    ('back', 'rocket', 'epic', 'Rakete', 'Rocket'),
    ('face', 'skull', 'epic', 'Totenkopf', 'Skull'),
    ('cape', 'koipond', 'epic', 'Koiteich', 'Koi pond'),
    ('cape', 'prism', 'epic', 'Prisma', 'Prism'),
    ('emote', 'airguitar', 'epic', 'Luftgitarre', 'Air guitar', '🎸'),
    ('hat', 'jester', 'rare', 'Narrenkappe', 'Jester hat'),
    ('hat', 'mushroom', 'rare', 'Fliegenpilz', 'Toadstool'),
    ('pet', 'owl', 'rare', 'Eule', 'Owl'),
    ('pet', 'axolotl', 'rare', 'Axolotl', 'Axolotl'),
    ('face', 'bandana', 'rare', 'Bandana', 'Bandana'),
    ('emote', 'victory', 'rare', 'Siegerfaust', 'Fist pump', '✊'),
    ('emote', 'kneel', 'rare', 'Knien', 'Kneel', '🧎'),
    ('aura', 'bubbles', 'common', 'Seifenblasen', 'Soap bubbles'),
    ('back', 'teddy', 'common', 'Teddy-Rucksack', 'Teddy backpack'),
    ('face', 'hearts', 'common', 'Herzbrille', 'Heart glasses'),
    ('cape', 'frostking', 'divine', 'Frostkönig', 'Frost king'),
    ('wing3', 'icewing', 'divine', 'Eisschwingen', 'Ice wings'),
    ('hat', 'icecrown', 'divine', 'Eiskrone', 'Ice crown'),
    ('pet', 'penguin', 'divine', 'Pinguin', 'Penguin'),
    ('aura', 'blizzard', 'divine', 'Blizzard', 'Blizzard'),
    ('back', 'icestaff', 'divine', 'Frostzepter', 'Frost scepter'),
    ('face', 'frostmask', 'divine', 'Frostmaske', 'Frost mask'),
    ('pet', 'snowman', 'rare', 'Schneemann', 'Snowman'),
    ('back', 'presents', 'common', 'Geschenkestapel', 'Gift stack'),
    ('face', 'scarf', 'rare', 'Winterschal', 'Winter scarf'),
    ('cape', 'cosmos', 'divine', 'Kosmos', 'Cosmos'),
    ('wing3', 'starwing', 'divine', 'Sternenschwingen', 'Star wings'),
    ('hat', 'saturn', 'divine', 'Saturn', 'Saturn'),
    ('pet', 'planet', 'divine', 'Mini-Planet', 'Mini planet'),
    ('aura', 'nebula', 'divine', 'Sternennebel', 'Star nebula'),
    ('back', 'comet', 'divine', 'Komet', 'Comet'),
    ('face', 'starvisor', 'divine', 'Sternenvisier', 'Star visor'),
    ('hat', 'froghat', 'rare', 'Froschhut', 'Frog hat'),
    ('pet', 'duck', 'common', 'Quietscheente', 'Rubber duck'),
    ('back', 'balloons', 'rare', 'Luftballons', 'Balloons'),
    ('cape', 'dragonfire', 'divine', 'Drachenfeuer', 'Dragonfire'),
    ('wing3', 'dragonlord', 'divine', 'Drachenfürst', 'Dragon lord'),
    ('hat', 'dragonhorns', 'divine', 'Drachenhörner', 'Dragon horns'),
    ('pet', 'wyvern', 'divine', 'Wyvern', 'Wyvern'),
    ('aura', 'hellfire', 'divine', 'Höllenfeuer', 'Hellfire'),
    ('back', 'dragonblade', 'divine', 'Drachenklinge', 'Dragon blade'),
    ('face', 'dragonmask', 'divine', 'Drachenmaske', 'Dragon mask'),
    ('hat', 'pumpkin', 'rare', 'Kürbiskopf', 'Pumpkin head'),
    ('pet', 'cat', 'rare', 'Schwarze Katze', 'Black cat'),
    ('back', 'umbrella', 'common', 'Regenschirm', 'Umbrella'),
    ('cape', 'deepsea', 'divine', 'Tiefsee', 'Deep sea'),
    ('wing3', 'manta', 'divine', 'Mantaschwingen', 'Manta wings'),
    ('hat', 'coralcrown', 'divine', 'Korallenkrone', 'Coral crown'),
    ('pet', 'octopus', 'divine', 'Oktopus', 'Octopus'),
    ('aura', 'tide', 'divine', 'Gezeiten', 'Tides'),
    ('back', 'trident', 'divine', 'Dreizack', 'Trident'),
    ('face', 'pearlmask', 'divine', 'Perlenmaske', 'Pearl mask'),
    ('hat', 'chickhat', 'rare', 'Küken', 'Chick'),
    ('pet', 'crab', 'common', 'Krabbe', 'Crab'),
    ('back', 'surfboard', 'rare', 'Surfbrett', 'Surfboard'),
    ('cape', 'chrono', 'divine', 'Chronos', 'Chronos'),
    ('wing3', 'gearwing', 'divine', 'Zahnradschwingen', 'Gear wings'),
    ('hat', 'steamhat', 'divine', 'Zeitmagier-Zylinder', 'Time mage top hat'),
    ('pet', 'clockbot', 'divine', 'Uhrwerk-Bot', 'Clockwork bot'),
    ('aura', 'chrono', 'divine', 'Chrono-Aura', 'Chrono aura'),
    ('back', 'hourglass', 'divine', 'Sanduhr', 'Hourglass'),
    ('face', 'steamgoggles', 'divine', 'Steampunk-Brille', 'Steampunk goggles'),
    ('pet', 'bunny', 'rare', 'Häschen', 'Bunny'),
    ('hat', 'sombrero', 'common', 'Sombrero', 'Sombrero'),
    ('face', 'clownnose', 'common', 'Clownsnase', 'Clown nose'),
    ('cape', 'grove', 'divine', 'Hain', 'Grove'),
    ('wing3', 'leafwing', 'divine', 'Blattschwingen', 'Leaf wings'),
    ('hat', 'leafcrown', 'divine', 'Blätterkrone', 'Leaf crown'),
    ('pet', 'firefly', 'divine', 'Glühwürmchen', 'Fireflies'),
    ('aura', 'grove', 'divine', 'Waldhain', 'Forest grove'),
    ('back', 'vinebow', 'divine', 'Rankenbogen', 'Vine bow'),
    ('face', 'leafmask', 'divine', 'Blattmaske', 'Leaf mask'),
    ('pet', 'frog', 'common', 'Frosch', 'Frog'),
    ('hat', 'flowerpot', 'rare', 'Blumentopf', 'Flower pot'),
    ('back', 'lantern', 'rare', 'Laterne', 'Lantern'),
    ('cape', 'sugarland', 'divine', 'Zuckerreich', 'Sugarland'),
    ('wing3', 'candywing', 'divine', 'Zuckerschwingen', 'Candy wings'),
    ('hat', 'cupcake', 'divine', 'Cupcake', 'Cupcake'),
    ('pet', 'gummybear', 'divine', 'Gummibärchen', 'Gummy bear'),
    ('aura', 'sweets', 'divine', 'Zuckerwirbel', 'Candy swirl'),
    ('back', 'lollipop', 'divine', 'Riesenlutscher', 'Giant lollipop'),
    ('face', 'candyglasses', 'divine', 'Zuckerbrille', 'Candy glasses'),
    ('pet', 'bat', 'rare', 'Fledermaus', 'Bat'),
    ('hat', 'bow', 'common', 'Haarschleife', 'Hair bow'),
    ('face', 'blush', 'common', 'Rosige Wangen', 'Rosy cheeks'),
    ('cape', 'pharaoh', 'divine', 'Pharao', 'Pharaoh'),
    ('wing3', 'scarab', 'divine', 'Skarabäusschwingen', 'Scarab wings'),
    ('hat', 'pharaoh', 'divine', 'Pharao-Kopftuch', 'Pharaoh headdress'),
    ('pet', 'scarab', 'divine', 'Skarabäus', 'Scarab'),
    ('aura', 'sandstorm', 'divine', 'Sandsturm', 'Sandstorm'),
    ('back', 'ankh', 'divine', 'Ankh', 'Ankh'),
    ('face', 'goldmask', 'divine', 'Goldmaske', 'Gold mask'),
    ('pet', 'cactus', 'common', 'Kaktus', 'Cactus'),
    ('hat', 'pizza', 'rare', 'Pizzastück', 'Pizza slice'),
    ('back', 'skateboard', 'rare', 'Skateboard', 'Skateboard'),
    ('cape', 'shadowclan', 'divine', 'Schattenklan', 'Shadow clan'),
    ('wing3', 'shadowwing', 'divine', 'Schattenschwingen', 'Shadow wings'),
    ('hat', 'ninjaband', 'divine', 'Ninja-Stirnband', 'Ninja headband'),
    ('pet', 'crow', 'divine', 'Schattenkrähe', 'Shadow crow'),
    ('aura', 'inkstorm', 'divine', 'Tintensturm', 'Ink storm'),
    ('back', 'kunai', 'divine', 'Kunai & Schriftrolle', 'Kunai & scroll'),
    ('face', 'shadowmask', 'divine', 'Schattenmaske', 'Shadow mask'),
    ('pet', 'panda', 'rare', 'Panda', 'Panda'),
    ('hat', 'buckethat', 'common', 'Fischerhut', 'Bucket hat'),
    ('back', 'kite', 'rare', 'Flugdrache', 'Kite'),
    ('cape', 'rainbowsky', 'divine', 'Regenbogenhimmel', 'Rainbow sky'),
    ('wing3', 'rainbowwing', 'divine', 'Regenbogenschwingen', 'Rainbow wings'),
    ('hat', 'cloudcrown', 'divine', 'Wolkenkrone', 'Cloud crown'),
    ('pet', 'pony', 'divine', 'Einhorn-Pony', 'Unicorn pony'),
    ('aura', 'rainbow', 'divine', 'Regenbogen-Aura', 'Rainbow aura'),
    ('back', 'starwand', 'divine', 'Sternenstab', 'Star wand'),
    ('face', 'starglasses', 'divine', 'Sternenbrille', 'Star glasses'),
    ('pet', 'hamster', 'common', 'Hamster', 'Hamster'),
    ('hat', 'tiara', 'rare', 'Tiara', 'Tiara'),
    ('back', 'jollyroger', 'rare', 'Piratenflagge', 'Pirate flag'),
    ('cape', 'bloodmoon', 'divine', 'Blutmond', 'Blood moon'),
    ('wing3', 'vampwing', 'divine', 'Vampirschwingen', 'Vampire wings'),
    ('hat', 'vampcrown', 'divine', 'Vampirkrone', 'Vampire crown'),
    ('pet', 'skull', 'divine', 'Schwebender Schädel', 'Floating skull'),
    ('aura', 'bloodmoon', 'divine', 'Blutmond-Aura', 'Blood moon aura'),
    ('back', 'coffin', 'divine', 'Sarg', 'Coffin'),
    ('face', 'vampfangs', 'divine', 'Vampirzähne', 'Vampire fangs'),
    ('pet', 'spider', 'rare', 'Spinne', 'Spider'),
    ('hat', 'mohawk', 'rare', 'Irokesenschnitt', 'Mohawk'),
    ('back', 'rose', 'common', 'Riesenrose', 'Giant rose'),
    ('cape', 'reactor', 'divine', 'Reaktor', 'Reactor'),
    ('wing3', 'jetwing', 'divine', 'Düsenschwingen', 'Jet wings'),
    ('hat', 'antenna', 'divine', 'Antennen-Headset', 'Antenna headset'),
    ('pet', 'robodog', 'divine', 'Robo-Hund', 'Robo dog'),
    ('aura', 'hologrid', 'divine', 'Hologitter', 'Holo grid'),
    ('back', 'railgun', 'divine', 'Railgun', 'Railgun'),
    ('face', 'robovisor', 'divine', 'Robo-Visier', 'Robo visor'),
    ('pet', 'toaster', 'common', 'Toaster', 'Toaster'),
    ('hat', 'cone', 'common', 'Verkehrshütchen', 'Traffic cone'),
    ('back', 'boombox', 'rare', 'Boombox', 'Boombox'),
    ('cape', 'soulking', 'divine', 'Seelenkönig', 'Soul king'),
    ('wing3', 'soulwing', 'divine', 'Seelenschwingen', 'Soul wings'),
    ('hat', 'lichcrown', 'divine', 'Krone des Lichs', 'Lich crown'),
    ('pet', 'reaper', 'divine', 'Kleiner Sensenmann', 'Little reaper'),
    ('aura', 'souls', 'divine', 'Seelenreigen', 'Soul procession'),
    ('back', 'scythe', 'divine', 'Seelensense', 'Soul scythe'),
    ('face', 'lichmask', 'divine', 'Lichmaske', 'Lich mask'),
    ('cape', 'moonlight', 'divine', 'Mondlicht', 'Moonlight'),
    ('wing3', 'moonwing', 'divine', 'Mondschwingen', 'Moon wings'),
    ('hat', 'mooncrown', 'divine', 'Mondkrone', 'Moon crown'),
    ('pet', 'moonrabbit', 'divine', 'Mondhase', 'Moon rabbit'),
    ('aura', 'moonphase', 'divine', 'Mondphasen', 'Moon phases'),
    ('back', 'moonblade', 'divine', 'Mondsichel', 'Crescent blade'),
    ('face', 'moonveil', 'divine', 'Mondschleier', 'Moon veil'),
    ('cape', 'bladestorm', 'divine', 'Klingensturm', 'Blade storm'),
    ('wing3', 'swordwing', 'divine', 'Klingenschwingen', 'Sword wings'),
    ('hat', 'bladecrown', 'divine', 'Klingenkrone', 'Crown of blades'),
    ('pet', 'livingsword', 'divine', 'Lebendes Schwert', 'Living sword'),
    ('aura', 'swordring', 'divine', 'Schwertkreis', 'Sword circle'),
    ('back', 'runeblade', 'divine', 'Runenklinge', 'Rune blade'),
    ('face', 'knighthelm', 'divine', 'Kaiserhelm', 'Imperial helm'),
    ('cape', 'eventhorizon', 'mythic', 'Ereignishorizont', 'Event horizon'),
    ('wing3', 'stainedglass', 'legendary', 'Buntglasflügel', 'Stained glass wings'),
    ('aura', 'butterflies', 'legendary', 'Schmetterlinge', 'Butterflies'),
    ('cape', 'greatwave', 'legendary', 'Große Welle', 'Great wave'),
    ('emote', 'backflip', 'legendary', 'Rückwärtssalto', 'Backflip', '🤸'),
    ('emote', 'levitate', 'legendary', 'Schweben', 'Levitate', '🧘'),
    ('emote', 'headspin', 'legendary', 'Headspin', 'Headspin', '🌀'),
    ('cape', 'arcade', 'epic', 'Spielhalle', 'Arcade'),
    ('hat', 'shark', 'epic', 'Haiangriff', 'Shark attack'),
    ('pet', 'shiba', 'epic', 'Shiba', 'Shiba'),
    ('face', 'cyclops', 'epic', 'Laservisier', 'Laser visor'),
    ('emote', 'griddy', 'epic', 'Griddy', 'Griddy', '🏈'),
    ('emote', 'pushups', 'epic', 'Liegestütze', 'Push-ups', '💪'),
    ('pet', 'capybara', 'rare', 'Capybara', 'Capybara'),
    ('back', 'turtleshell', 'rare', 'Schildkrötenpanzer', 'Turtle shell'),
    ('emote', 'sit', 'rare', 'Hinsetzen', 'Sit down', '🪑'),
    ('emote', 'laugh', 'rare', 'Auslachen', 'Laugh', '😂'),
    ('emote', 'sixseven', 'common', 'Six Seven', 'Six Seven', '🤷'),
    ('emote', 'sleep', 'common', 'Schlafen', 'Sleep', '😴'),
]
RANK = ['common', 'rare', 'epic', 'legendary', 'mythic', 'divine']


def rd(p):
    return (ROOT / p).read_text(encoding='utf-8')


def wr(p, s):
    (ROOT / p).write_text(s, encoding='utf-8')


s = rd('hub/server.js')
a, b = s.index('const TIERS = {'), s.index('\n};', s.index('const TIERS = {'))
block = s[a:b]
for cat, iid, r, *_ in ITEMS:
    m = re.search(r'\n  ' + cat + r': \{', block)
    if not m:
        raise SystemExit('Kategorie fehlt im Hub: ' + cat)
    start = m.end()
    nxt = re.search(r'\n  [a-z0-9]+: \{', block[start:])
    end = start + nxt.start() if nxt else len(block)
    seg = block[start:end]
    if re.search(r"'" + iid + r"'", seg):
        continue
    rm = re.search(r'\b' + r + r": \[([^\]]*)\]", seg)
    if rm:
        seg = seg[:rm.end(1)] + (", '" + iid + "'" if rm.group(1).strip() else "'" + iid + "'") + seg[rm.end(1):]
    else:
        close = seg.rindex('}')
        sep = '' if seg[:close].rstrip().endswith((',', '{')) else ','
        if '\n' in seg[:close]:
            seg = seg[:close].rstrip() + sep + "\n    " + r + ": ['" + iid + "'],\n  " + seg[close:]
        else:
            seg = seg[:close].rstrip() + sep + ' ' + r + ": ['" + iid + "'] " + seg[close:]
    block = block[:start] + seg + block[end:]
s = s[:a] + block + s[b:]
wr('hub/server.js', s)

SLOT3D = {'wing3': '', 'hat': '', 'pet': 'pet:', 'aura': 'aura:', 'back': 'back:', 'face': 'face:'}
n3 = json.loads(rd('renderer/assets/cosmetics/names3d.json'), object_pairs_hook=OrderedDict)
for cat, iid, r, de, en, *_ in ITEMS:
    if cat in SLOT3D:
        n3['de'][SLOT3D[cat] + iid] = de
        n3['en'][SLOT3D[cat] + iid] = en
wr('renderer/assets/cosmetics/names3d.json', json.dumps(n3, ensure_ascii=False, indent=2) + '\n')

for lang, idx in (('de_de', 3), ('en_us', 4)):
    p = f'mod/src/main/resources/assets/aurora_boost/lang/{lang}.json'
    d = json.loads(rd(p), object_pairs_hook=OrderedDict)
    for it in ITEMS:
        key = f'aurora_boost.emote.{it[1]}' if it[0] == 'emote' else f'aurora_boost.cos.{it[0]}.{it[1]}'
        d[key] = it[idx]
    wr(p, json.dumps(d, ensure_ascii=False, indent=2) + '\n')

s = rd('renderer/lang-en.js')
end = re.search(r'\n *};\n *if \(typeof module', s).start()
body = s[:end]
for cat, iid, r, de, en, *_ in ITEMS:
    k = json.dumps(de, ensure_ascii=False)
    if '\n    ' + k + ':' in body:
        continue
    body = body.rstrip() + ',\n    ' + k + ': ' + json.dumps(en, ensure_ascii=False)
s = body + s[end:]
wr('renderer/lang-en.js', s)


def add_list(src, pattern, ids, quote="'", sep=', '):
    """Haengt Ids an eine Liste an, die pattern (Regex mit Gruppe 1 = Inhalt) findet."""
    m = re.search(pattern, src, re.S)
    if not m:
        raise SystemExit('Liste nicht gefunden: ' + pattern)
    body = m.group(1)
    add = [i for i in ids if (quote + i + quote) not in body]
    if not add:
        return src
    tail = sep.join(quote + i + quote for i in add)
    return src[:m.end(1)] + sep + tail + src[m.end(1):]


ids = lambda c: [it[1] for it in ITEMS if it[0] == c]

p = 'mod/src/main/java/net/aurora/boost/feature/Cosmetics.java'
s = rd(p)
s = add_list(s, r'List<String> CAPES = List\.of\((.*?)\);', ids('cape'), '"')
s = add_list(s, r'List<String> WING3 = List\.of\((.*?)\);', ids('wing3'), '"', ',')
s = add_list(s, r'List<String> HATS = List\.of\((.*?)\);', ids('hat'), '"', ',')
wr(p, s)

s = rd('main.js')
s = add_list(s, r"\n  cape: \[(.*?)\],\n", ids('cape'))
s = add_list(s, r"\n  wing3: \[(.*?)\],\n", ids('wing3'), "'", ',')
s = add_list(s, r"\n  hat: \[(.*?)\],\n", ids('hat'), "'", ',')
wr('main.js', s)

s = rd('renderer/app.js')
m = re.search(r"\n  capes: \[(.*?)\]\],\n", s, re.S)
body = m.group(1)
add = [it for it in ITEMS if it[0] == 'cape' and f"['{it[1]}'," not in body]
if add:
    s = s[:m.end(1)] + ']' + ''.join(f", ['{it[1]}', Tx('{it[3]}')]" for it in add) + s[m.end(1) + 1:]
m = re.search(r"const EMOTES = \{(.*?)\};", s)
body = m.group(1)
add = [it for it in ITEMS if it[0] == 'emote' and f" {it[1]}:" not in body]
if add:
    s = s[:m.end(1)] + ''.join(f", {it[1]}: [Tx('{it[3]}'), '{it[5]}']" for it in add) + s[m.end(1):]
wr('renderer/app.js', s)
print('eingetragen:', len(ITEMS), 'Items')
