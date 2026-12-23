"""One-off orthographic previews of generated GLBs. Not part of the app."""
import json
import struct
from pathlib import Path
from PIL import Image

ROOT = Path(r"K:\pico互动")
MODELS = ROOT / "app" / "src" / "main" / "assets" / "models"
OUT = ROOT / "generation" / "previews"
OUT.mkdir(parents=True, exist_ok=True)

COMP = {
    5120: ("b", 1),
    5121: ("B", 1),
    5122: ("h", 2),
    5123: ("H", 2),
    5125: ("I", 4),
    5126: ("f", 4),
}
NUM = {"SCALAR": 1, "VEC2": 2, "VEC3": 3, "VEC4": 4}


def load_glb(path: Path):
    data = path.read_bytes()
    off = 12
    gltf = None
    blob = None
    while off + 8 <= len(data):
        clen, ctype = struct.unpack_from("<I4s", data, off)
        off += 8
        chunk = data[off : off + clen]
        off += clen
        if ctype == b"JSON":
            gltf = json.loads(chunk)
        elif ctype == b"BIN\x00":
            blob = chunk
    return gltf, blob


def read_accessor(gltf, blob, index):
    acc = gltf["accessors"][index]
    bv = gltf["bufferViews"][acc["bufferView"]]
    start = bv.get("byteOffset", 0) + acc.get("byteOffset", 0)
    fmt, csize = COMP[acc["componentType"]]
    ncomp = NUM[acc["type"]]
    count = acc["count"]
    stride = bv.get("byteStride", csize * ncomp)
    out = []
    for i in range(count):
        out.append(struct.unpack_from("<" + fmt * ncomp, blob, start + i * stride))
    return out


def color_image(gltf, blob):
    mat = gltf["materials"][0]
    tex_index = mat["pbrMetallicRoughness"]["baseColorTexture"]["index"]
    image_index = gltf["textures"][tex_index]["source"]
    image = gltf["images"][image_index]
    bv = gltf["bufferViews"][image["bufferView"]]
    start = bv.get("byteOffset", 0)
    raw = blob[start : start + bv["byteLength"]]
    img = Image.open(__import__("io").BytesIO(raw)).convert("RGB")
    return img


def render(name, positions, uvs, tex):
    pix = tex.load()
    tw, th = tex.size
    size = 360
    views = {
        "from_plus_z": lambda p: (p[0], p[1], p[2]),
        "from_minus_z": lambda p: (-p[0], p[1], -p[2]),
        "from_plus_x": lambda p: (-p[2], p[1], p[0]),
        "from_minus_x": lambda p: (p[2], p[1], -p[0]),
    }
    colors = []
    for u, v in uvs:
        x = int(min(max(u, 0.0), 0.999) * (tw - 1))
        y = int(min(max(1.0 - v, 0.0), 0.999) * (th - 1))
        colors.append(pix[x, y])

    xs = [p[0] for p in positions]
    ys = [p[1] for p in positions]
    zs = [p[2] for p in positions]
    print(
        name,
        "verts",
        len(positions),
        "tex",
        tw,
        th,
        "span",
        round(max(xs) - min(xs), 3),
        round(max(ys) - min(ys), 3),
        round(max(zs) - min(zs), 3),
    )

    for view, project in views.items():
        projected = [project(p) for p in positions]
        minx = min(p[0] for p in projected)
        maxx = max(p[0] for p in projected)
        miny = min(p[1] for p in projected)
        maxy = max(p[1] for p in projected)
        span = max(maxx - minx, maxy - miny, 1e-6)
        cx = (minx + maxx) / 2
        cy = (miny + maxy) / 2
        img = Image.new("RGB", (size, size), (18, 22, 28))
        depth = [-1e9] * (size * size)
        dst = img.load()
        order = sorted(range(len(projected)), key=lambda i: projected[i][2])
        for i in order:
            x, y, z = projected[i]
            sx = int((x - cx) / span * (size * 0.86) + size / 2)
            sy = int(size / 2 - (y - cy) / span * (size * 0.86))
            col = colors[i]
            for dx in (0, 1):
                for dy in (0, 1):
                    px = sx + dx
                    py = sy + dy
                    if 0 <= px < size and 0 <= py < size:
                        k = py * size + px
                        if z >= depth[k]:
                            depth[k] = z
                            dst[px, py] = col
        img.save(OUT / f"{name}_{view}.png")


def main():
    for name in ("christmas_tree", "snowman", "bauble_red", "gift_box"):
        gltf, blob = load_glb(MODELS / f"{name}.glb")
        prim = gltf["meshes"][0]["primitives"][0]
        positions = read_accessor(gltf, blob, prim["attributes"]["POSITION"])
        uvs = read_accessor(gltf, blob, prim["attributes"]["TEXCOORD_0"])
        tex = color_image(gltf, blob)
        tex.save(OUT / f"{name}_albedo.jpg", quality=80)
        render(name, positions, uvs, tex)


if __name__ == "__main__":
    main()
