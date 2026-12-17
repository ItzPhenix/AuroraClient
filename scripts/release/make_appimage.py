import os, sys, struct, zlib, time, hashlib, urllib.request

BLOCK = 131072
META = 8192
RUNTIME_URL = 'https://github.com/AppImage/type2-runtime/releases/download/continuous/runtime-'
RUNTIME_ARCH = {'x64': 'x86_64', 'arm64': 'aarch64'}

APPRUN = b'#!/bin/sh\nHERE="$(dirname "$(readlink -f "$0")")"\nexec "$HERE/aurora-client" "$@"\n'
DESKTOP = (
    '[Desktop Entry]\nType=Application\nName=Aurora Client\n'
    'Comment=Minecraft Launcher mit Mod-Installer und Freunden\n'
    'Exec=aurora-client %U\nIcon=aurora-client\nTerminal=false\nCategories=Game;\n'
    'StartupWMClass=Aurora Client\n'
).encode()


class Node:
    def __init__(self, kind, src=None, mode=0o644):
        self.kind = kind
        self.src = src
        self.mode = mode
        self.kids = {}
        self.no = 0
        self.ref = 0
        self.block = 0
        self.off = 0


def classify(head):
    return 0o755 if head[:4] == b'\x7fELF' or head[:2] == b'#!' else 0o644


def scan(path):
    n = Node('dir', mode=0o755)
    for e in os.scandir(path):
        if e.is_dir(follow_symlinks=False):
            n.kids[e.name.encode()] = scan(e.path)
        elif e.is_symlink():
            n.kids[e.name.encode()] = Node('link', os.readlink(e.path).encode(), 0o777)
        else:
            with open(e.path, 'rb') as f:
                head = f.read(4)
            n.kids[e.name.encode()] = Node('file', e.path, classify(head))
    return n


class Meta:
    def __init__(self):
        self.buf = bytearray()

    def pos(self):
        return len(self.buf)

    def add(self, b):
        self.buf += b

    def ref(self, p):
        return (p // META) * (META + 2), p % META

    def dump(self):
        out = bytearray()
        for i in range(0, len(self.buf), META):
            c = bytes(self.buf[i:i + META])
            out += struct.pack('<H', 0x8000 | len(c)) + c
        return bytes(out)


def number(n, counter):
    counter[0] += 1
    n.no = counter[0]
    for k in sorted(n.kids):
        number(n.kids[k], counter)


def build(root, out, mtime):
    counter = [0]
    number(root, counter)
    total = counter[0]
    inodes = Meta()
    dirs = Meta()
    f = out
    f.write(b'\0' * 96)

    def hdr(typ, mode, no):
        return struct.pack('<HHHHII', typ, mode, 0, 0, mtime, no)

    def emit(n, parent_no):
        if n.kind == 'dir':
            ents = []
            for k in sorted(n.kids):
                c = n.kids[k]
                emit(c, n.no)
                ents.append((k, c))
            start = dirs.pos()
            size = 0
            i = 0
            while i < len(ents):
                blk0 = ents[i][1].block
                base = ents[i][1].no
                grp = []
                while i < len(ents) and len(grp) < 256 and ents[i][1].block == blk0 and abs(ents[i][1].no - base) < 30000:
                    grp.append(ents[i])
                    i += 1
                dirs.add(struct.pack('<III', len(grp) - 1, blk0, base))
                size += 12
                for k, c in grp:
                    typ = {'dir': 1, 'file': 2, 'link': 3}[c.kind]
                    dirs.add(struct.pack('<HhHH', c.off, c.no - base, typ, len(k) - 1) + k)
                    size += 8 + len(k)
            db, doff = dirs.ref(start)
            p = inodes.pos()
            n.block, n.off = inodes.ref(p)
            nlink = 2 + sum(1 for c in n.kids.values() if c.kind == 'dir')
            inodes.add(hdr(1, n.mode, n.no) + struct.pack('<IIHHI', db, nlink, size + 3, doff, parent_no))
        elif n.kind == 'link':
            p = inodes.pos()
            n.block, n.off = inodes.ref(p)
            inodes.add(hdr(3, 0o777, n.no) + struct.pack('<II', 1, len(n.src)) + n.src)
        else:
            if isinstance(n.src, bytes):
                data = n.src
                sizes = []
                start = f.tell()
                for i in range(0, len(data), BLOCK):
                    sizes.append(write_block(f, data[i:i + BLOCK]))
                fsize = len(data)
            else:
                start = f.tell()
                sizes = []
                fsize = 0
                with open(n.src, 'rb') as g:
                    while True:
                        b = g.read(BLOCK)
                        if not b:
                            break
                        fsize += len(b)
                        sizes.append(write_block(f, b))
            if not sizes:
                start = 0
            p = inodes.pos()
            n.block, n.off = inodes.ref(p)
            inodes.add(hdr(2, n.mode, n.no) + struct.pack('<IIII', start, 0xFFFFFFFF, 0, fsize) + b''.join(struct.pack('<I', s) for s in sizes))

    emit(root, total + 1)
    inode_start = f.tell()
    f.write(inodes.dump())
    dir_start = f.tell()
    f.write(dirs.dump())
    frag_start = f.tell()
    id_block = f.tell()
    f.write(struct.pack('<H', 0x8000 | 4) + struct.pack('<I', 0))
    id_start = f.tell()
    f.write(struct.pack('<Q', id_block))
    used = f.tell()
    pad = (-used) % 4096
    f.write(b'\0' * pad)
    sb = struct.pack('<IIIIIHHHHHH', 0x73717368, total, mtime, BLOCK, 0, 1, 17, 0x1 | 0x8 | 0x10 | 0x200, 1, 4, 0)
    sb += struct.pack('<QQQQQQQQ', (root.block << 16) | root.off, used, id_start, 0xFFFFFFFFFFFFFFFF, inode_start, dir_start, frag_start, 0xFFFFFFFFFFFFFFFF)
    f.seek(0)
    f.write(sb)


def write_block(f, b):
    c = zlib.compress(b, 9)
    if len(c) < len(b):
        f.write(c)
        return len(c)
    f.write(b)
    return len(b) | (1 << 24)


def runtime(arch, cache):
    os.makedirs(cache, exist_ok=True)
    p = os.path.join(cache, 'runtime-' + RUNTIME_ARCH[arch])
    if not os.path.exists(p):
        req = urllib.request.Request(RUNTIME_URL + RUNTIME_ARCH[arch], headers={'User-Agent': 'aurora-build'})
        with urllib.request.urlopen(req) as r, open(p, 'wb') as g:
            g.write(r.read())
    return p


def main():
    unpacked, icon, arch, out, cache = sys.argv[1:6]
    root = scan(unpacked)
    root.kids[b'AppRun'] = Node('file', APPRUN, 0o755)
    root.kids[b'aurora-client.desktop'] = Node('file', DESKTOP, 0o644)
    png = open(icon, 'rb').read()
    root.kids[b'aurora-client.png'] = Node('file', png, 0o644)
    root.kids[b'.DirIcon'] = Node('file', png, 0o644)
    rt = open(runtime(arch, cache), 'rb').read()
    sq = out + '.squashfs'
    with open(sq, 'wb') as f:
        build(root, f, int(time.time()))
    with open(out, 'wb') as o:
        o.write(rt)
        with open(sq, 'rb') as s:
            while True:
                b = s.read(1 << 20)
                if not b:
                    break
                o.write(b)
    os.remove(sq)
    print(out, os.path.getsize(out), hashlib.sha256(open(out, 'rb').read()).hexdigest(), 'runtime', len(rt))


main()
