"""Ship to game files: <out>.mesh (16 bytes a vertex + index list), <out>_color.jpg, <out>_glow.jpg.
Env: SHIP_OUT, SHIP_TRIS (0 = keep all), SHIP_SIZE (texture)."""
import bpy, os, struct, time
import numpy as np
OUT = os.environ["SHIP_OUT"]; TRIS = int(os.environ.get("SHIP_TRIS", 0)); SIZE = int(os.environ.get("SHIP_SIZE", 2048))
t0 = time.time(); sc = bpy.context.scene
src = [o for o in sc.objects if o.type == "MESH" and "plume" not in o.name.lower() and not o.hide_render]
dg = bpy.context.evaluated_depsgraph_get()
new = []
for o in src:
    n = bpy.data.objects.new("x_" + o.name, bpy.data.meshes.new_from_object(o.evaluated_get(dg), depsgraph=dg))
    n.matrix_world = o.matrix_world.copy(); new.append(n)
for o in list(sc.objects): bpy.data.objects.remove(o, do_unlink=True)
for n in new: sc.collection.objects.link(n)
bpy.ops.object.select_all(action="DESELECT")
for n in new: n.select_set(True)
bpy.context.view_layer.objects.active = new[0]
bpy.ops.object.join(); ship = bpy.context.view_layer.objects.active
bpy.ops.object.transform_apply(location=True, rotation=True, scale=True)

def tris():
    ship.data.calc_loop_triangles(); return len(ship.data.loop_triangles)
full = tris()
if TRIS and full > TRIS:
    m = ship.modifiers.new("flat", "DECIMATE"); m.decimate_type = "DISSOLVE"; m.angle_limit = 0.02; m.delimit = {"MATERIAL"}
    bpy.ops.object.modifier_apply(modifier=m.name)
    flat = tris()
    if flat > TRIS:
        m = ship.modifiers.new("tri", "TRIANGULATE"); bpy.ops.object.modifier_apply(modifier=m.name)
        m = ship.modifiers.new("less", "DECIMATE"); m.ratio = TRIS / flat
        bpy.ops.object.modifier_apply(modifier=m.name)
    print("TRIS full", full, "flat", flat, "now", tris())
me = ship.data
if me.has_custom_normals:
    bpy.ops.mesh.customdata_custom_splitnormals_clear()
me.polygons.foreach_set("use_smooth", [True] * len(me.polygons)); me.set_sharp_from_angle(angle=0.55)
uv = me.uv_layers.new(name="bake"); me.uv_layers.active = uv
bpy.ops.object.mode_set(mode="EDIT"); bpy.ops.mesh.select_all(action="SELECT")
bpy.ops.uv.smart_project(angle_limit=1.15, island_margin=2.0 / SIZE)
bpy.ops.object.mode_set(mode="OBJECT")

imgs = {k: bpy.data.images.new(k, SIZE, SIZE) for k in ("color", "ao", "glow")}
nodes, swaps = [], []
for mat in {s.material for s in ship.material_slots}:
    nt = mat.node_tree; ns, ls = nt.nodes, nt.links
    for n in list(ns):
        if n.type == "BSDF_PRINCIPLED":
            c, g = ns.new("ShaderNodeEmission"), ns.new("ShaderNodeEmission")
            i = n.inputs["Base Color"]
            if i.is_linked: ls.new(i.links[0].from_socket, c.inputs[0])
            else: c.inputs[0].default_value = i.default_value
            lit = max(n.inputs["Emission Color"].default_value[:3]) > 0 and n.inputs["Emission Strength"].default_value > 0
            if lit: c.inputs[0].default_value = n.inputs["Emission Color"].default_value
            g.inputs[0].default_value = (1, 1, 1, 1) if lit else (0, 0, 0, 1)
            swaps.append((ls, [l.to_socket for l in n.outputs[0].links], c.outputs[0], g.outputs[0]))
        elif n.type == "EMISSION":
            g = ns.new("ShaderNodeEmission"); g.inputs[0].default_value = (1, 1, 1, 1); n.inputs[1].default_value = 1
            swaps.append((ls, [l.to_socket for l in n.outputs[0].links], n.outputs[0], g.outputs[0]))
    t = ns.new("ShaderNodeTexImage")
    for n in ns: n.select = False
    t.select = True; ns.active = t; nodes.append(t)
sc.render.engine = "CYCLES"; sc.cycles.device = "CPU"
def bake(kind, samples, img):
    for t in nodes: t.image = imgs[img]
    sc.cycles.samples = samples; bpy.ops.object.bake(type=kind, margin=max(3, SIZE // 512))
    a = np.empty(SIZE * SIZE * 4, "f"); imgs[img].pixels.foreach_get(a); return a.reshape(-1, 4)
ao = bake("AO", 32, "ao")
for ls, to, c, g in swaps:
    for s in to: ls.new(c, s)
col = bake("EMIT", 4, "color")
for ls, to, c, g in swaps:
    for s in to: ls.new(g, s)
glow = bake("EMIT", 4, "glow")
gl = np.clip(glow[:, :1], 0, 1)
col[:, :3] = np.clip(col[:, :3], 0, 1) * ((0.25 + 0.75 * ao[:, :1]) * (1 - gl) + gl); col[:, 3] = 1
glow[:, :3] = gl; glow[:, 3] = 1
sc.render.image_settings.color_mode = "RGB"
for k, a in (("color", col), ("glow", glow)):
    imgs[k].pixels.foreach_set(a.ravel())
    if k == "glow": imgs[k].scale(SIZE // 2, SIZE // 2)
    imgs[k].filepath_raw = f"{OUT}_{k}.jpg"; imgs[k].file_format = "JPEG"; imgs[k].save(quality=90)

me.calc_loop_triangles(); n = len(me.loop_triangles)
loops = np.empty(n * 3, "i"); me.loop_triangles.foreach_get("loops", loops)
vi = np.empty(len(me.loops), "i"); me.loops.foreach_get("vertex_index", vi)
co = np.empty(len(me.vertices) * 3, "f"); me.vertices.foreach_get("co", co); co = co.reshape(-1, 3)
no = np.array([c.vector[:] for c in me.corner_normals], "f")
u = np.empty(len(me.loops) * 2, "f"); me.uv_layers["bake"].data.foreach_get("uv", u); u = u.reshape(-1, 2)
lo, hi = co.min(0), co.max(0); mid = (lo + hi) / 2; half = float((hi - lo).max() / 2)
v = np.zeros(n * 3, dtype=[("p", ">i2", 4), ("n", "i1", 4), ("t", ">i2", 2)])
v["p"][:, :3] = np.round((co[vi[loops]] - mid) / half * 32767)
v["n"][:, :3] = np.round(no[loops] * 127); v["t"] = np.round(np.clip(u[loops], 0, 1) * 32767)
uni, idx = np.unique(v.view("V16"), return_inverse=True)
with open(OUT + ".mesh", "wb") as f:
    f.write(struct.pack(">4i", 0x484F5431, len(uni), n * 3, 0)); f.write(uni.tobytes()); f.write(idx.astype(">i4").tobytes())
print("DONE", os.path.basename(OUT), "tris", n, "verts", len(uni), "seconds", round(time.time() - t0))
