import struct, zipfile, os, sys

A = 'http://schemas.android.com/apk/res/android'
RID = {'theme': 0x01010000, 'label': 0x01010001, 'icon': 0x01010002, 'name': 0x01010003, 'exported': 0x01010010, 'enabled': 0x0101000e, 'targetActivity': 0x01010202, 'drawable': 0x01010199,
       'launchMode': 0x0101001d, 'screenOrientation': 0x0101001e, 'configChanges': 0x0101001f,
       'minSdkVersion': 0x0101020c, 'versionCode': 0x0101021b, 'versionName': 0x0101021c,
       'targetSdkVersion': 0x01010270, 'allowBackup': 0x01010280, 'hardwareAccelerated': 0x010102d3}
T_REF, T_STR, T_DEC, T_HEX, T_BOOL = 0x01, 0x03, 0x10, 0x11, 0x12

def spool(strings):
    offs, data = [], b''
    for s in strings:
        offs.append(len(data))
        u = s.encode('utf-16-le')
        data += struct.pack('<H', len(s)) + u + b'\0\0'
    while len(data) % 4: data += b'\0'
    hdr = 28
    start = hdr + 4 * len(strings)
    body = b''.join(struct.pack('<I', o) for o in offs) + data
    return struct.pack('<HHIIIIII', 0x0001, hdr, hdr + len(body), len(strings), 0, 0, start, 0) + body

# elemento: (tag, [(nome_attr, tipo, valor)], filhos)
def axml(root):
    attr_names = []
    def walk(e):
        for a in e[1]:
            if a[0] in RID and a[0] not in attr_names: attr_names.append(a[0])
        for c in e[2]: walk(c)
    walk(root)
    attr_names.sort(key=lambda n: RID[n])
    strings = list(attr_names)
    def si(s):
        if s not in strings: strings.append(s)
        return strings.index(s)
    for s in ['android', A]: si(s)
    def walk2(e):
        si(e[0])
        for a in e[1]:
            si(a[0])
            if a[1] == T_STR: si(a[2])
        for c in e[2]: walk2(c)
    walk2(root)
    chunks = []
    def el(e):
        attrs = sorted(e[1], key=lambda a: RID.get(a[0], 0x7fffffff))
        ab = b''
        for name, t, v in attrs:
            ns = si(A) if name in RID else 0xffffffff
            if t == T_STR: raw, data = si(v), si(v)
            else: raw, data = 0xffffffff, v & 0xffffffff
            ab += struct.pack('<IIIHBBI', ns, si(name), raw, 8, 0, t, data)
        body = struct.pack('<IIHHHHHH', 0xffffffff, si(e[0]), 0x14, 0x14, len(attrs), 0, 0, 0) + ab
        chunks.append(struct.pack('<HHIII', 0x0102, 16, 16 + len(body), 1, 0xffffffff) + body)
        for c in e[2]: el(c)
        chunks.append(struct.pack('<HHIIIII', 0x0103, 16, 24, 1, 0xffffffff, 0xffffffff, si(e[0])))
    ns_start = struct.pack('<HHIIIII', 0x0100, 16, 24, 1, 0xffffffff, si('android'), si(A))
    el(root)
    ns_end = struct.pack('<HHIIIII', 0x0101, 16, 24, 1, 0xffffffff, si('android'), si(A))
    sp = spool(strings)
    rm = struct.pack('<HHI', 0x0180, 8, 8 + 4 * len(attr_names)) + b''.join(struct.pack('<I', RID[n]) for n in attr_names)
    body = sp + rm + ns_start + b''.join(chunks) + ns_end
    return struct.pack('<HHI', 0x0003, 8, 8 + len(body)) + body

ICONS = ['escuro', 'claro', 'ouro', 'roxo', 'verde', 'azul', 'rosa', 'mono']
N = len(ICONS)
# mipmap: ic_* (0..N-1), fg_* (N..2N-1), bg_* (2N..3N-1)
KEYS = ['ic_' + i for i in ICONS] + ['fg_' + i for i in ICONS] + ['bg_' + i for i in ICONS]
PATHS = ['res/mipmap/ic_' + i + '.png' for i in ICONS] + ['res/mipmap/fg_' + i + '.png' for i in ICONS] + \
        ['res/mipmap/bg_' + i + '.png' for i in ICONS] + ['res/mipmap-anydpi-v26/ic_' + i + '.xml' for i in ICONS]

def cfg_bytes(density=0, sdk=0):
    c = bytearray(64); struct.pack_into('<I', c, 0, 64)
    struct.pack_into('<H', c, 14, density); struct.pack_into('<H', c, 24, sdk)
    return bytes(c)

def type_chunk(cfg, vals):
    hsz = 20 + 64
    offs, entries = b'', b''
    for k, v in enumerate(vals):
        if v is None: offs += struct.pack('<I', 0xffffffff); continue
        offs += struct.pack('<I', len(entries))
        entries += struct.pack('<HHI', 8, 0, k) + struct.pack('<HBBI', 8, 0, T_STR, v)
    return struct.pack('<HHIBBHII', 0x0201, hsz, hsz + len(offs) + len(entries), 1, 0, 0, len(vals), hsz + len(offs)) + cfg + offs + entries

def arsc(pkg):
    n = len(KEYS)
    gp = spool(PATHS)
    tp, kp = spool(['mipmap']), spool(KEYS)
    flags = [0x0500 if k < N else 0x0100 for k in range(n)]
    spec = struct.pack('<HHIBBHI', 0x0202, 16, 16 + 4 * n, 1, 0, 0, n) + b''.join(struct.pack('<I', f) for f in flags)
    t1 = type_chunk(cfg_bytes(0xffff), list(range(3 * N)))
    t2 = type_chunk(cfg_bytes(0xfffe, 26), [3 * N + i for i in range(N)] + [None] * (2 * N))
    name = pkg.encode('utf-16-le').ljust(256, b'\0')
    phdr = 288
    pbody_after = tp + kp + spec + t1 + t2
    ph = struct.pack('<HHII', 0x0200, phdr, phdr + len(pbody_after), 0x7f) + name + struct.pack('<IIIII', phdr, 1, phdr + len(tp), 1, 0)
    body = gp + ph + pbody_after
    return struct.pack('<HHII', 0x0002, 12, 12 + len(body), 1) + body

def adaptive(i):
    return axml(('adaptive-icon', [], [
        ('background', [('drawable', T_REF, 0x7f010000 + 2 * N + i)], []),
        ('foreground', [('drawable', T_REF, 0x7f010000 + N + i)], []),
    ]))

S, D, H, B = T_STR, T_DEC, T_HEX, T_BOOL
man = ('manifest', [('package', S, 'com.flowlabs.bilhao'), ('versionCode', D, 7), ('versionName', S, '1.6.0')], [
    ('uses-sdk', [('minSdkVersion', D, 21), ('targetSdkVersion', D, 34)], []),
    ('uses-permission', [('name', S, 'android.permission.VIBRATE')], []),
    ('uses-permission', [('name', S, 'android.permission.POST_NOTIFICATIONS')], []),
    ('application', [('label', S, 'Bilhão'), ('icon', T_REF, 0x7f010000), ('theme', T_REF, 0x0103000a),
                     ('hardwareAccelerated', B, -1), ('allowBackup', B, -1)], [
        ('activity', [('name', S, 'com.flowlabs.bilhao.Main'), ('exported', B, -1), ('launchMode', D, 2),
                      ('screenOrientation', D, 1), ('configChanges', H, 0x80 | 0x20 | 0x400 | 0x100 | 0x200 | 0x800)], []),
        ('receiver', [('name', S, 'com.flowlabs.bilhao.Notif'), ('exported', B, 0)], []),
    ] + [
        ('activity-alias', [('name', S, 'com.flowlabs.bilhao.I_' + ic), ('targetActivity', S, 'com.flowlabs.bilhao.Main'),
                            ('enabled', B, -1 if ic == 'escuro' else 0), ('exported', B, -1), ('icon', T_REF, 0x7f010000 + i),
                            ('label', S, 'Bilhão')], [
            ('intent-filter', [], [
                ('action', [('name', S, 'android.intent.action.MAIN')], []),
                ('category', [('name', S, 'android.intent.category.LAUNCHER')], []),
            ]),
        ]) for i, ic in enumerate(ICONS)
    ]),
])

www, out = sys.argv[1], sys.argv[2]
files = [('AndroidManifest.xml', axml(man)), ('resources.arsc', arsc('com.flowlabs.bilhao')),
         ('classes.dex', open('classes.dex', 'rb').read())]
AD = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'adaptive')
for i, ic in enumerate(ICONS):
    files.append(('res/mipmap/ic_' + ic + '.png', open(os.path.join(www, 'icons', ic + '.png'), 'rb').read()))
    files.append(('res/mipmap/fg_' + ic + '.png', open(os.path.join(AD, 'fg_' + ic + '.png'), 'rb').read()))
    files.append(('res/mipmap/bg_' + ic + '.png', open(os.path.join(AD, 'bg_' + ic + '.png'), 'rb').read()))
    files.append(('res/mipmap-anydpi-v26/ic_' + ic + '.xml', adaptive(i)))
for r, _, fs in os.walk(www):
    for f in sorted(fs):
        p = os.path.join(r, f)
        rel = os.path.relpath(p, www)
        if rel.endswith(('.md', '.json', '.zip')): continue
        files.append(('assets/www/' + rel, open(p, 'rb').read()))

# zip com entradas STORED alinhadas em 4 bytes (resources.arsc precisa disso)
with open(out, 'wb') as fh:
    z = zipfile.ZipFile(fh, 'w')
    for name, data in files:
        stored = name == 'resources.arsc' or name.endswith('.png')
        zi = zipfile.ZipInfo(name, (2020, 1, 1, 0, 0, 0))
        zi.compress_type = zipfile.ZIP_STORED if stored else zipfile.ZIP_DEFLATED
        if stored:
            off = fh.tell() + 30 + len(name.encode())
            pad = (4 - off % 4) % 4
            zi.extra = b'\0' * pad
        z.writestr(zi, data)
    z.close()
print('ok', len(files), 'arquivos')
