import os, re, shutil, sys

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
SRC = os.path.join(ROOT, 'mod', 'src', 'main', 'java')
DST = os.path.join(ROOT, 'mod-neoforge-1.21.1', 'src', 'main', 'java')

IMPORTS = {
    'net.minecraft.client.gui.GuiGraphicsExtractor': 'net.aurora.boost.gfx.GuiGraphicsExtractor',
    'net.minecraft.client.input.KeyEvent': 'net.aurora.boost.gfx.KeyEvent',
    'net.minecraft.client.input.MouseButtonEvent': 'net.aurora.boost.gfx.MouseButtonEvent',
    'net.minecraft.client.input.MouseButtonInfo': 'net.aurora.boost.gfx.MouseButtonInfo',
    'net.minecraft.resources.Identifier': 'net.minecraft.resources.ResourceLocation',
    'org.jspecify.annotations.Nullable': 'org.jetbrains.annotations.Nullable',
}

SKIP = {'ClickTest.java', 'MenuTest.java', 'MpTest.java', 'SelfTest.java', 'SocialTest.java', 'StyleTest.java', 'WorldTest.java'}

def convert(text):
    for a, b in IMPORTS.items():
        text = text.replace('import ' + a + ';', 'import ' + b + ';')
    text = re.sub(r'\bIdentifier\b', 'ResourceLocation', text)
    text = text.replace('FabricLoader.getInstance().getConfigDir()', 'net.aurora.boost.platform.Loader.configDir()')
    text = text.replace('FabricLoader.getInstance().isModLoaded(', 'net.aurora.boost.platform.Loader.isLoaded(')
    text = re.sub(r'import net\.fabricmc\.loader\.api\.FabricLoader;\n', '', text)
    text = re.sub(r'\b([A-Za-z_][\w]*(?:\.[A-Za-z_]\w*\(\))?)\.setPixel\(', r'net.aurora.boost.compat.Img.set(\1, ', text)
    text = re.sub(r'\b([A-Za-z_][\w]*(?:\.[A-Za-z_]\w*\(\))?)\.getPixel\(', r'net.aurora.boost.compat.Img.get(\1, ', text)
    return text

def main():
    skip = set(sys.argv[1:])
    for base, dirs, files in os.walk(SRC):
        rel = os.path.relpath(base, SRC)
        for f in files:
            if not f.endswith('.java'):
                continue
            key = os.path.normpath(os.path.join(rel, f)).replace('\\', '/')
            if key in skip or f in SKIP or key.startswith('mixin/'):
                continue
            out = os.path.join(DST, rel, f)
            if os.path.exists(out) and '--force' not in skip:
                continue
            os.makedirs(os.path.dirname(out), exist_ok=True)
            with open(os.path.join(base, f), encoding='utf-8') as h:
                t = h.read()
            with open(out, 'w', encoding='utf-8', newline='\n') as h:
                h.write(convert(t))

main()
