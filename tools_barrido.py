#!/usr/bin/env python3
"""Añade la animación 'barrido' (una vuelta completa con la mano) a qumara.qani, derivada de 'cyclone'."""
import struct, math, sys
path = sys.argv[1]
d = bytearray(open(path, 'rb').read())
o = 8
def ri():
    global o; v = struct.unpack('>i', d[o:o+4])[0]; o += 4; return v
def rs():
    global o; v = struct.unpack('>h', d[o:o+2])[0]; o += 2; return v
def rutf():
    global o; n = struct.unpack('>H', d[o:o+2])[0]; s = d[o+2:o+2+n].decode(); o += 2+n; return s
nb = ri(); nm = []
for i in range(nb):
    nm.append(rutf()); rs(); o += 12
na_pos = o; na = ri()
anims = {}
for a in range(na):
    n = rutf(); L = struct.unpack('>f', d[o:o+4])[0]; o += 4; loop = d[o]; o += 1; fr = ri()
    rot = []; pos = []
    for i in range(rs()):
        b = rs(); rot.append((b, list(struct.unpack('>%df' % (fr*4), d[o:o+fr*16])))); o += fr*16
    for i in range(rs()):
        b = rs(); pos.append((b, list(struct.unpack('>%df' % (fr*3), d[o:o+fr*12])))); o += fr*12
    h = d[o]; o += 1; hand = None
    if h:
        hand = list(struct.unpack('>%df' % (fr*3), d[o:o+fr*12])); o += fr*12
    anims[n] = dict(L=L, loop=loop, fr=fr, rot=rot, pos=pos, hand=hand)
assert 'barrido' not in anims, 'ya existe'
c = anims['cyclone']
FPS = 30.0
TR = nm.index('tronco')

def samp(arr, k, tsec):
    f = max(0.0, min(c['fr'] - 1, tsec * FPS)); i0 = int(f); i1 = min(i0 + 1, c['fr'] - 1); u = f - i0
    a = arr[i0*k:i0*k+k]; b = arr[i1*k:i1*k+k]
    if k == 4 and sum(x*y for x, y in zip(a, b)) < 0: b = [-x for x in b]
    v = [x*(1-u) + y*u for x, y in zip(a, b)]
    if k == 4:
        m = math.sqrt(sum(x*x for x in v)) or 1.0; v = [x/m for x in v]
    return v

def yaw(q):
    x, y, z, w = q; return math.degrees(math.atan2(2*(w*y + x*z), 1 - 2*(y*y + x*x)))
# guiñada acumulada del tronco en el ciclón
trq = dict(c['rot'])[TR]
Y = []; prev = 0.0; acc = 0.0
for f in range(c['fr']):
    yv = yaw(trq[f*4:f*4+4]); acc += (yv - prev + 180) % 360 - 180; prev = yv; Y.append(acc)
def Yat(tsec):
    f = max(0.0, min(c['fr'] - 1, tsec * FPS)); i0 = int(f); i1 = min(i0 + 1, c['fr'] - 1); u = f - i0
    return Y[i0]*(1-u) + Y[i1]*u
Y64 = Yat(64 / 20.0)

T0, T1, TOT = 20.0, 44.0, 72.0   # ticks
def remap(ticks):
    """tiempo del ciclón (ticks) y giro extra (grados) para el barrido."""
    if ticks <= T0:
        return ticks, 0.0
    if ticks <= T1:
        tc = 20 + (ticks - T0) * 44.0 / (T1 - T0)
        return tc, -Yat(tc / 20.0) * 360.0 / Y64
    return ticks + 20.0, -360.0

frames = int(round(TOT / 20.0 * FPS)) + 1
rot = []; pos = []; hand = []
for b, arr in c['rot']:
    out = []
    for f in range(frames):
        tc, dlt = remap(f / FPS * 20.0)
        q = samp(arr, 4, tc / 20.0)
        if b == TR and dlt != 0.0:
            h = math.radians(dlt) / 2; ry = (0.0, math.sin(h), 0.0, math.cos(h))
            x1, y1, z1, w1 = ry; x2, y2, z2, w2 = q
            q = [w1*x2 + x1*w2 + y1*z2 - z1*y2, w1*y2 - x1*z2 + y1*w2 + z1*x2, w1*z2 + x1*y2 - y1*x2 + z1*w2, w1*w2 - x1*x2 - y1*y2 - z1*z2]
        out += q
    rot.append((b, out))
for b, arr in c['pos']:
    out = []
    for f in range(frames):
        tc, _ = remap(f / FPS * 20.0); out += samp(arr, 3, tc / 20.0)
    pos.append((b, out))
for f in range(frames):
    tc, dlt = remap(f / FPS * 20.0)
    x, y, z = samp(c['hand'], 3, tc / 20.0); a = math.radians(dlt)
    hand += [x*math.cos(a) + z*math.sin(a), y, -x*math.sin(a) + z*math.cos(a)]

blob = bytearray()
nmb = 'barrido'.encode()
blob += struct.pack('>H', len(nmb)) + nmb + struct.pack('>f', TOT / 20.0) + bytes([0]) + struct.pack('>i', frames)
blob += struct.pack('>h', len(rot))
for b, arr in rot: blob += struct.pack('>h', b) + struct.pack('>%df' % len(arr), *arr)
blob += struct.pack('>h', len(pos))
for b, arr in pos: blob += struct.pack('>h', b) + struct.pack('>%df' % len(arr), *arr)
blob += bytes([1]) + struct.pack('>%df' % len(hand), *hand)
assert o == len(d)
d[na_pos:na_pos+4] = struct.pack('>i', na + 1)
d += blob
open(path, 'wb').write(d)
print('barrido añadido:', frames, 'frames; Y64 =', round(Y64, 1))
