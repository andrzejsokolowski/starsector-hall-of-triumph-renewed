"""Renders the hullmod icons in Blender and saves them at the game's size.

blender -b -t 6 --python tools/hullmod_icons.py -- <output folder> [names...]
Writes <name>_256.png. Scale it to 32x32 and save it as graphics/hullmods/htr_<name>.png.
"""
import bpy, math, os, random, sys
from mathutils import Vector

args = sys.argv[sys.argv.index("--") + 1:]
OUT, names = os.path.abspath(args[0]), args[1:]
sc = None


def mat(n, col, rough=.4, metal=0., emit=None, power=0, bump=0, alpha=None):
    m = bpy.data.materials.new(n); m.use_nodes = True; t = m.node_tree; b = t.nodes["Principled BSDF"]
    b.inputs["Base Color"].default_value = (*col, 1); b.inputs["Roughness"].default_value = rough; b.inputs["Metallic"].default_value = metal
    if emit: b.inputs["Emission Color"].default_value = (*emit, 1); b.inputs["Emission Strength"].default_value = power
    if bump:
        n_ = t.nodes.new("ShaderNodeTexNoise"); n_.inputs["Scale"].default_value = 4; n_.inputs["Detail"].default_value = 8
        u = t.nodes.new("ShaderNodeBump"); u.inputs["Strength"].default_value = bump; t.links.new(n_.outputs[0], u.inputs["Height"]); t.links.new(u.outputs[0], b.inputs["Normal"])
        w_ = t.nodes.new("ShaderNodeTexNoise"); w_.inputs["Scale"].default_value = 1.6; w_.inputs["Detail"].default_value = 12; w_.inputs["Roughness"].default_value = .75
        cr = t.nodes.new("ShaderNodeValToRGB"); cr.color_ramp.elements[0].position = .38; cr.color_ramp.elements[1].position = .62
        cr.color_ramp.elements[0].color = (*[c * .25 for c in col], 1); cr.color_ramp.elements[1].color = (*[min(1, c * 1.5) for c in col], 1)
        t.links.new(w_.outputs[0], cr.inputs[0]); t.links.new(cr.outputs[0], b.inputs["Base Color"])
    return m
def spike(a, b, r0, m):
    a, b = Vector(a), Vector(b); bpy.ops.mesh.primitive_cone_add(radius1=r0, radius2=0, depth=(b - a).length, location=(a + b) / 2, rotation=(b - a).to_track_quat("Z", "Y").to_euler()); bpy.context.object.data.materials.append(m)
def box(p, s, m, r=(0, 0, 0), bev=.06):
    bpy.ops.mesh.primitive_cube_add(size=1, location=p, rotation=r); o = bpy.context.object; o.scale = s
    bpy.ops.object.transform_apply(location=False, rotation=False, scale=True); o.data.materials.append(m)
    v = o.modifiers.new("b", "BEVEL"); v.width = bev; v.segments = 3; return o
def ball(p, r, m, s=(1, 1, 1)):
    bpy.ops.mesh.primitive_uv_sphere_add(radius=r, location=p, segments=48, ring_count=24); o = bpy.context.object; o.scale = s; o.data.materials.append(m); bpy.ops.object.shade_smooth(); return o
def tube(pts, r, m):
    c = bpy.data.curves.new("c", "CURVE"); c.dimensions = "3D"; c.bevel_depth = r; c.materials.append(m); s = c.splines.new("POLY"); s.points.add(len(pts) - 1)
    for q, p in zip(s.points, pts): q.co = (*p, 1)
    o = bpy.data.objects.new("c", c); bpy.context.scene.collection.objects.link(o); return o
def light(p, col, e, size=2):
    l = bpy.data.lights.new("l", "AREA"); l.energy = e; l.color = col; l.size = size; o = bpy.data.objects.new("l", l); bpy.context.scene.collection.objects.link(o)
    o.location = p; o.rotation_euler = (-Vector(p)).to_track_quat("-Z", "Y").to_euler()
def R(d): return math.radians(d)
def steel(n="steel", c=(.3, .29, .28), b=.45): return mat(n, c, .42, .85, bump=b)
def glow(n, c, p): return mat(n, (0, 0, 0), emit=c, power=p)
def space(c=(.004, .006, .016)): box((0, 0, -2.2), (12, 12, .1), mat("space", c, 1))
def ring(c, r, w, m, a0=0, a1=360, z=0): return tube([(c[0] + r * math.cos(R(a)), c[1] + r * math.sin(R(a)), z) for a in range(a0, a1 + 1, 4)], w, m)
def plate(pts, z, h, m, bev=.08):
    me = bpy.data.meshes.new("p"); n = len(pts); v = [(x, y, z) for x, y in pts] + [(x, y, z + h) for x, y in pts]
    me.from_pydata(v, [], [tuple(range(n))[::-1], tuple(range(n, 2 * n))] + [(i, (i + 1) % n, n + (i + 1) % n, n + i) for i in range(n)]); me.materials.append(m)
    o = bpy.data.objects.new("p", me); bpy.context.scene.collection.objects.link(o); b = o.modifiers.new("b", "BEVEL"); b.width = bev; b.segments = 3; return o
def cyl(a, b, r, m, r2=None):
    a, b = Vector(a), Vector(b); bpy.ops.mesh.primitive_cone_add(radius1=r, radius2=r if r2 is None else r2, depth=(b - a).length, location=(a + b) / 2, rotation=(b - a).to_track_quat("Z", "Y").to_euler(), vertices=40); o = bpy.context.object; o.data.materials.append(m); return o
def point(p, col, e):
    l = bpy.data.lights.new("p", "POINT"); l.energy = e; l.color = col; o = bpy.data.objects.new("p", l); bpy.context.scene.collection.objects.link(o); o.location = p
def burst(c, n, r, m, m2, w=.07):
    ball(c, r * .2, m)
    for k in range(n):
        a = random.uniform(0, 6.28); d = r * random.uniform(.45, 1); spike(c, Vector(c) + Vector((math.cos(a) * d, math.sin(a) * d, .1)), w * random.uniform(.6, 1.2), m if k % 3 else m2)
def key(): light((-4, 4, 5), (1, .93, .82), 500); light((4, -3, 4), (.5, .68, 1), 220)

def loose_motes():
    space((.012, .004, .02)); hull = steel("h", (.17, .15, .2))
    plate([(-.55, -2.6), (.55, -2.6), (.8, -1.2), (.25, .1), (-.25, .1), (-.8, -1.2)], 0, .5, hull)
    ball((0, -1.0, .55), .2, glow("e", (.6, .1, 1), 8))
    for x, y, r, a in ((-1.45, .1, .34, 200), (-.55, 1.45, .42, 130), (1.0, 1.2, .36, 60), (1.6, -.35, .3, 340)):
        c, h = glow("c", (1, .72, 1), 9), glow("t", (.45, .03, 1), 1.7)
        ball((x, y, .6), r * .62, c); ring((x, y), r * .85, .05, h, z=.6)
        for k in range(12):
            t = k / 12; aa = math.atan2(y + .8, x) - t * .75; d = math.hypot(x, y + .8) * (1 - t * .25); ball((d * math.cos(aa), d * math.sin(aa) - .8, .5), r * .42 * (1 - t), h)
    point((0, .6, 2), (.7, .3, 1), 120); key()
def fallen_star():
    space((.006, .004, .018)); shell = steel("s", (.2, .19, .24)); c = Vector((-.45, -.45, .4)); hot = glow("hot", (1, .5, .95), 9); v = glow("v", (.36, .03, 1), 1.2)
    for o, w in ((0, .5), (.42, .26), (-.42, .26), (.8, .12), (-.8, .12)):
        s = c + Vector((o * -.7, o * .7, -.7)); spike(s, s + Vector((3.4, 3.4, 0)) * (1 - abs(o) * .3), w, v)
    ball(c, .92, shell)
    for k in range(8):
        a = R(k * 45 + 22); d = Vector((math.cos(a), math.sin(a), .1)); cyl(c + d * .8, c + d * 1.45, .17, shell, .06); ball(c + d * 1.45, .1, hot)
    cyl(c + Vector((0, 0, .7)), c + Vector((0, 0, 1.05)), .5, steel("k", (.08, .08, .1))); ball(c + Vector((0, 0, 1.0)), .36, hot); point(c + Vector((0, 0, 2.2)), (1, .4, 1), 60); key()
def stitched_hull():
    box((0, 0, -.7), (7, 7, .3), mat("d", (.02, .02, .02), .8)); a = steel("rust", (.34, .13, .05)); b = steel("olive", (.2, .24, .13)); c = steel("grey", (.33, .33, .35)); th = mat("th", (.75, .7, .6), .3, 1.)
    plate([(-3, 3), (-3, -.9), (-.9, -.35), (.35, 3)], 0, .4, a); plate([(.6, 3), (-.65, -.35), (3, .7), (3, 3)], .06, .4, b); plate([(-3, -1.15), (3, .45), (3, -3), (-3, -3)], .1, .4, c)
    def st(p, ang):
        p = Vector(p); d = Vector((math.cos(R(ang)), math.sin(R(ang)), 0)); tube([p - d * .42 + Vector((0, 0, .3)), p - d * .36 + Vector((0, 0, .72)), p + d * .36 + Vector((0, 0, .72)), p + d * .42 + Vector((0, 0, .3))], .11, th)
        for s in (-1, 1): ball(p + d * .42 * s + Vector((0, 0, .46)), .15, mat("hole", (.01, .01, .01)))
    for t in (0, 1, 2, 3, 4): st((-2.05 + t * 1.02, -.89 + t * .272, 0), 105 + (t % 2) * 8 - 4)
    for t in (0, 1, 2): st((.1 + t * .42, .62 + t * .85 + .0, 0), -26 + (t % 2) * 10)
    key()
def deep_magazines():
    box((0, 0, -.9), (7, 7, .3), mat("d", (.03, .035, .04), .6, .5)); body = steel("b", (.42, .43, .45), .2); red = mat("r", (.5, .03, .015), .4, .3, bump=.2); band = mat("y", (.75, .42, .03), .4, .3); rack = steel("rk", (.13, .14, .15)); g = glow("g", (1, .45, .05), 5)
    for i, x in enumerate((-1.65, -.55, .55, 1.65)):
        full = i >= 2
        if full:
            cyl((x, -1.6, .2), (x, .95, .2), .4, body); cyl((x, .95, .2), (x, 1.95, .2), .4, red, .03); cyl((x, -.2, .2), (x, .1, .2), .415, band)
        else: cyl((x, -1.5, -.3), (x, -1.2, -.3), .36, steel(f"cup{i}", (.2, .2, .21))); spike((x, -1.2, -.1), (x, -.2, -.1), .2, glow(f"dim{i}", (1, .16, .01), 1.6))
        box((x - .55, 0, .1), (.12, 4.1, .9), rack)
    box((2.2, 0, .1), (.12, 4.1, .9), rack); box((0, -1.75, .55), (5, .5, .5), rack, bev=.1)
    for x in (-1.65, -.55, .55, 1.65): box((x, -1.75, .85), (.55, .16, .1), g if x > 0 else mat("off", (.05, .02, .01)), bev=.03)
    key()
def quick_pulse():
    box((0, 0, -.6), (7, 7, .3), mat("d", (.03, .035, .045), .5, .6, bump=.2)); rim = steel("rim", (.3, .31, .34)); c = (0, -.1)
    ring(c, 1.98, .2, rim, z=0); on = glow("on", (1, .17, .01), 1.9); off = mat("off", (.05, .12, .16), .4, .2); hand = glow("hand", (1, .85, .55), 9)
    for k in range(10):
        a0 = 225 - k * 27; a = [R(a0 - 3 - j * 3) for j in range(8)]; r0, r1 = 1.1, 1.66
        pts = [(c[0] + r1 * math.cos(x), c[1] + r1 * math.sin(x)) for x in a] + [(c[0] + r0 * math.cos(x), c[1] + r0 * math.sin(x)) for x in reversed(a)]; plate(pts[::-1], .0, .25, on if k >= 7 else off, .02)
    for j, (deg, p) in enumerate(((-18, 9), (4, 2.2), (24, .8))):
        d = Vector((math.cos(R(deg)), math.sin(R(deg)), 0)); m = hand if j == 0 else glow(f"gh{j}", (1, .4, .08), p); spike(Vector((*c, .5 - j * .08)), Vector((*c, .5 - j * .08)) + d * 1.75, .15, m)
    ball((*c, .5), .34, steel("hub", (.4, .4, .42))); point((1.4, -.8, 1.6), (1, .4, .1), 70); key()
def payback():
    space((.02, .006, .004)); hull = steel("h", (.36, .1, .06)); gun = steel("g", (.28, .28, .3), .25); hot = glow("hot", (1, .12, .01), 2); w = glow("w", (1, .5, .12), 5)
    plate([(-3, .6), (-3, -3), (1.2, -3), (-.3, -1.2), (-1.2, .3)], 0, .5, hull)
    for p, q in (((-2.2, -1.95), (-1.35, -2.1)), ((-1.95, -2.3), (-.9, -1.75))): spike((*p, .55), (*q, .55), .13, hot); spike((*p, .55), (p[0] - .35, p[1] - .1, .55), .13, hot)
    u = Vector((.7071, .7071, 0)); n = Vector((-.7071, .7071, 0)); b = Vector((-1.0, -.85, .8))
    box(b, (1.3, 1.25, .7), gun, (0, 0, R(45)), .15)
    for s in (-.33, .33):
        p = b + n * s + Vector((0, 0, .25)); cyl(p, p + u * 1.75, .17, gun); cyl(p + u * 1.5, p + u * 1.8, .23, gun)
        e = p + u * 1.85; spike(e, e + u * 2.4, .26, w)
        for k in range(9): spike(e, e + (u * random.uniform(.3, 1) + n * random.uniform(-.8, .8)) * 1.0, .07, hot)
    point(b + u * 2.2 + Vector((0, 0, 1.2)), (1, .5, .15), 90); key()
def quiet_void():
    space((.006, .01, .03)); black = mat("bk", (.0, .0, .0), 1); c = (0, -.05)
    ball((*c, .3), 1.35, black); ring(c, 1.4, .05, glow("w", (.65, .95, 1), 7), z=.4)
    for k in range(10): ring(c, 1.46 + k * .075, .045, glow(f"h{k}", (.04, .35, 1), 2.6 * .7 ** k), z=.2 - k * .02)
    hull = steel("sil", (.2, .3, .5), .3); light((-3, 3, 6), (.5, .75, 1), 420); plate([(-.14, .85), (.14, .85), (.3, .1), (.72, -.6), (.3, -.8), (-.3, -.8), (-.72, -.6), (-.3, .1)], 1.75, .3, hull, .1); ball((0, -.35, 2.05), .15, glow("eng", (.2, .7, 1), 5))
    for _ in range(16):
        a = random.uniform(0, 6.28); r = random.uniform(2.2, 3.1); ball((r * math.cos(a), r * math.sin(a), 0), random.uniform(.02, .05), glow("st", (.8, .9, 1), 5))
def duet():
    space((.004, .012, .014)); hull = steel("h", (.34, .35, .36)); acc = mat("a", (.05, .32, .3), .4, .4, bump=.2); fl = glow("f", (.03, .4, 1), 2.6); link = glow("l", (.06, 1, .5), 2)
    for x, y, s in ((-1.05, -.35, 1), (1.05, .35, 1)):
        P = lambda q: [(x + a, y + b) for a, b in q]
        plate(P([(-.2, 1.45), (.2, 1.45), (.42, .3), (.85, -.6), (.75, -1.1), (-.75, -1.1), (-.85, -.6), (-.42, .3)]), 0, .45, hull); plate(P([(-.12, .9), (.12, .9), (.25, -.7), (-.25, -.7)]), .45, .2, acc, .05)
        for e in (-.42, .42): spike((x + e, y - 1.12, .25), (x + e, y - 2.2, .25), .2, fl)
    for k, m in ((0, link), (1, glow("l2", (.05, .7, .5), 2.5))): tube([(-1.05 + 2.1 * t / 20, -.1 + .7 * t / 20 + .0 + (.0) , .85 + math.sin(math.pi * t / 20) * .3) for t in range(21)], .06 + k * .08, m)
    for x, y in ((-1.05, -.1), (1.05, .6)): ball((x, y, .85), .2, link)
    key()
def bounty_hunter():
    box((0, 0, -.7), (7, 7, .3), mat("d", (.02, .035, .06), .6, .5, bump=.3)); gold = mat("gold", (.85, .5, .12), .28, 1., bump=.15); red = glow("red", (1, .012, .008), 1.6)
    plate([((1.2 if k % 2 == 0 else .52) * math.cos(R(90 + k * 36)), (1.2 if k % 2 == 0 else .52) * math.sin(R(90 + k * 36))) for k in range(10)], 0, .4, gold, .1)
    ring((0, 0), 1.6, .1, red, z=.6)
    for a in (0, 90, 180, 270): d = Vector((math.cos(R(a)), math.sin(R(a)), 0)); cyl(d * 1.25 + Vector((0, 0, .6)), d * 2.15 + Vector((0, 0, .6)), .1, red)
    ball((0, 0, .7), .13, red); key()
def crowd_favorite():
    box((0, 0, -.7), (7, 7, .3), mat("d", (.10, .012, .02), .6, .3, bump=.3)); gold = mat("gold", (.9, .55, .13), .28, 1., bump=.1); w = glow("w", (1, .72, .35), 8); hot = glow("hot", (1, .16, .01), 2.2)
    for s in (-1, 1):
        ring((0, 0), 1.6, .07, gold, *((-86, 58) if s > 0 else (122, 266)), z=0)
        for k in range(7):
            a = R(-74 + k * 22) if s > 0 else R(254 - k * 22); p = Vector((1.6 * math.cos(a), 1.6 * math.sin(a), .1)); t = Vector((-math.sin(a), math.cos(a), 0)) * s; o_ = Vector((math.cos(a), math.sin(a), 0))
            for q in (.55, -.55):
                d = (t + o_ * q).normalized(); L = ball(p + d * .3, .34, gold, (1, .4, .3)); L.rotation_euler = (0, 0, math.atan2(d.y, d.x))
    burst((0, .1, .4), 22, 1.05, w, hot, .1); point((0, 0, 1.8), (1, .5, .2), 60); key()
def bare_steel():
    steel = mat("steel", (.3, .29, .28), .42, .85, bump=.45); dark = mat("dark", (.05, .05, .055), .6, .6); bolt = mat("bolt", (.55, .5, .42), .3, 1.)
    hot = mat("hot", (0, 0, 0), emit=(1, .33, .05), power=14); red = mat("red", (.16, .018, .012), .55, .3, bump=.3)
    box((0, 0, -.6), (6, 6, .3), dark)
    # Three thick plates like roof tiles, the middle one struck.
    for i, y in enumerate((1.55, 0, -1.55)):
        box((0, y, .1 * i), (4.6, 1.75, .5), red if i == 0 else steel, (math.radians(13), 0, 0), .12)
        for x in (-1.75, 1.75): ball((x, y - .45, .1 * i + .2), .17, bolt, (1, 1, .55))
    c = Vector((.3, -.1, .5)); w = mat("w", (0, 0, 0), emit=(1, .62, .22), power=9)
    ball((c.x, c.y, .3), .62, mat("scorch", (.012, .01, .01), .9), (1.35, 1, .22)); ball((c.x, c.y, .42), .26, w, (1.3, 1, .4))
    for k in range(34):
        a = random.uniform(0, 6.28); d = random.uniform(.5, 2.1) * (1.15 if math.sin(a) > 0 else .6)
        spike(c + Vector((math.cos(a) * .12, math.sin(a) * .12, .2)), c + Vector((math.cos(a) * d, math.sin(a) * d, .9)), random.uniform(.03, .075), w if k % 3 else hot)
    l = bpy.data.lights.new("p", "POINT"); l.energy = 90; l.color = (1, .5, .15); o = bpy.data.objects.new("p", l); bpy.context.scene.collection.objects.link(o); o.location = c + Vector((0, .3, 1))
    light((-4, 4, 5), (1, .93, .82), 500); light((4, -3, 4), (.5, .68, 1), 220)

def storm_shield():
    hull = mat("hull", (.16, .17, .19), .45, .8, bump=.2); rim = mat("rim", (0, 0, 0), emit=(.02, .14, 1), power=5); core = mat("core", (0, 0, 0), emit=(.45, .72, 1), power=7); thin = mat("thin", (0, 0, 0), emit=(.05, .2, 1), power=4)
    box((0, 0, -1.2), (9, 9, .1), mat("space", (.004, .006, .016), 1))
    # A prow at the lower left behind a curved shield; bolts leave it to the upper right.
    box((-1.5, -1.5, 0), (2.2, 1.1, .7), hull, (0, 0, math.radians(45)), .2); box((-1.0, -1.0, .3), (1.2, .5, .5), hull, (0, 0, math.radians(45)), .12)
    for r, w, m in ((2.35, .07, rim), (2.42, .035, core)):
        tube([(-1.9 + r * math.cos(math.radians(a)), -1.9 + r * math.sin(math.radians(a)), .3) for a in range(-22, 114, 3)], w, m)
    def bolt(p, a, length, w, depth=0):
        p = Vector(p); step = length / 11
        for i in range(11):
            q = p + Vector((math.cos(a), math.sin(a), 0)) * step + Vector((random.uniform(-1, 1), random.uniform(-1, 1), 0)) * step * .75
            k = 1 - i / 13; tube([p, q], w * k, core); tube([p + Vector((0, 0, -.1)), q + Vector((0, 0, -.1))], w * k * 2.6, thin); ball(q, w * k, core); p = q
            if depth < 1 and i in (3, 6): bolt(p, a + random.choice((-.8, .8)), length * .45, w * .5, 1)
    for a, L_, w in ((46, 4.4, .06), (12, 2.7, .035), (82, 2.7, .035)):
        a = math.radians(a); s = (-1.9 + 2.4 * math.cos(a), -1.9 + 2.4 * math.sin(a), .5); ball(s, w * 2.6, core); bolt(s, a, L_, w)
    # The shield is a glassy glow, brightest at its edge.
    for k in range(9): tube([(-1.9 + (2.3 - k * .07) * math.cos(math.radians(a)), -1.9 + (2.3 - k * .07) * math.sin(math.radians(a)), .1) for a in range(-22, 114, 3)], .036, mat(f"g{k}", (0, 0, 0), emit=(.02, .16, 1), power=1.6 * .72 ** k))
    light((-5, 1, 5), (.5, .7, 1), 260); light((1, -5, 4), (1, .85, .7), 160)

def render(name, seed):
    global sc
    bpy.ops.wm.read_factory_settings(use_empty=True); sc = bpy.context.scene; random.seed(seed)
    globals()[name]()
    cam = bpy.data.cameras.new("c"); cam.type = "ORTHO"; cam.ortho_scale = 4.6; co = bpy.data.objects.new("c", cam); bpy.context.scene.collection.objects.link(co); co.location = (0, -2.2, 9); co.rotation_euler = (-Vector(co.location)).to_track_quat("-Z", "Y").to_euler(); sc.camera = co
    w = bpy.data.worlds.new("w"); sc.world = w; w.use_nodes = True; w.node_tree.nodes["Background"].inputs[0].default_value = (.03, .035, .05, 1)
    sc.render.engine = "CYCLES"; sc.cycles.samples = 48; sc.cycles.use_denoising = True; sc.view_settings.view_transform = "AgX"; sc.view_settings.look = "AgX - High Contrast"
    sc.render.image_settings.file_format = "PNG"
    sc.render.resolution_x = sc.render.resolution_y = 256; sc.render.filepath = f"{OUT}/{name}_256.png"; bpy.ops.render.render(write_still=True)


ALL = ("bare_steel", "storm_shield", "loose_motes", "fallen_star", "stitched_hull", "deep_magazines", "quick_pulse", "payback", "quiet_void", "duet", "bounty_hunter", "crowd_favorite")
for name in names or ALL:
    render(name, 5 if name in ("bare_steel", "storm_shield") else 7)
