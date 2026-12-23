"""Build metric GLB props for the Christmas living room.

Meshes are authored here from the reference photos. This script does not call
the PICO generation service. Models are Y-up, face +Z, and sit on y = 0
with the origin at the bottom center. Studio pedestals are not included.
"""

from __future__ import annotations

import io
import json
import math
import struct
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(r"K:\pico互动")
OUT = ROOT / "app" / "src" / "main" / "assets" / "models" / "handmade"
PREVIEW = ROOT / "generation" / "previews"

I3 = ((1.0, 0.0, 0.0), (0.0, 1.0, 0.0), (0.0, 0.0, 1.0))


def vadd(a, b):
    return (a[0] + b[0], a[1] + b[1], a[2] + b[2])


def vsub(a, b):
    return (a[0] - b[0], a[1] - b[1], a[2] - b[2])


def vmul(a, s):
    return (a[0] * s, a[1] * s, a[2] * s)


def vdot(a, b):
    return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]


def vcross(a, b):
    return (
        a[1] * b[2] - a[2] * b[1],
        a[2] * b[0] - a[0] * b[2],
        a[0] * b[1] - a[1] * b[0],
    )


def vlen(a):
    return math.sqrt(max(0.0, vdot(a, a)))


def vnorm(a):
    length = vlen(a)
    if length < 1e-8:
        return (0.0, 1.0, 0.0)
    return (a[0] / length, a[1] / length, a[2] / length)


def matmul(a, b):
    return tuple(
        tuple(sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)) for i in range(3)
    )


def rot_x(angle):
    c, s = math.cos(angle), math.sin(angle)
    return ((1.0, 0.0, 0.0), (0.0, c, -s), (0.0, s, c))


def rot_y(angle):
    c, s = math.cos(angle), math.sin(angle)
    return ((c, 0.0, s), (0.0, 1.0, 0.0), (-s, 0.0, c))


def rot_z(angle):
    c, s = math.cos(angle), math.sin(angle)
    return ((c, -s, 0.0), (s, c, 0.0), (0.0, 0.0, 1.0))


def rot_from_y(direction):
    d = vnorm(direction)
    c = d[1]
    if c > 0.9999:
        return I3
    if c < -0.9999:
        return rot_x(math.pi)
    axis = vnorm(vcross((0.0, 1.0, 0.0), d))
    s = math.sqrt(max(0.0, 1.0 - c * c))
    x, y, z = axis
    oc = 1.0 - c
    return (
        (c + x * x * oc, x * y * oc - z * s, x * z * oc + y * s),
        (y * x * oc + z * s, c + y * y * oc, y * z * oc - x * s),
        (z * x * oc - y * s, z * y * oc + x * s, c + z * z * oc),
    )


def apply(rotation, point):
    return (
        rotation[0][0] * point[0] + rotation[0][1] * point[1] + rotation[0][2] * point[2],
        rotation[1][0] * point[0] + rotation[1][1] * point[1] + rotation[1][2] * point[2],
        rotation[2][0] * point[0] + rotation[2][1] * point[1] + rotation[2][2] * point[2],
    )


class Mesh:
    def __init__(self):
        self.p = []
        self.n = []
        self.uv = []
        self.idx = []

    def add(self, position, normal, uv=(0.0, 0.0)):
        self.p.append(position)
        self.n.append(vnorm(normal))
        self.uv.append(uv)
        return len(self.p) - 1

    def tri(self, a, b, c):
        self.idx.extend((a, b, c))

    def tris(self):
        return len(self.idx) // 3


def merge(dst, src, rotation=I3, translation=(0.0, 0.0, 0.0)):
    base = len(dst.p)
    for position, normal, uv in zip(src.p, src.n, src.uv):
        dst.p.append(vadd(apply(rotation, position), translation))
        dst.n.append(vnorm(apply(rotation, normal)))
        dst.uv.append(uv)
    dst.idx.extend(index + base for index in src.idx)


def winding_score(mesh):
    score = 0.0
    for triangle in range(0, len(mesh.idx), 3):
        a, b, c = mesh.idx[triangle : triangle + 3]
        face = vcross(vsub(mesh.p[b], mesh.p[a]), vsub(mesh.p[c], mesh.p[a]))
        score += vdot(face, mesh.n[a])
    return score


def fix_winding(mesh):
    if winding_score(mesh) < 0.0:
        for triangle in range(0, len(mesh.idx), 3):
            mesh.idx[triangle + 1], mesh.idx[triangle + 2] = (
                mesh.idx[triangle + 2],
                mesh.idx[triangle + 1],
            )


def sphere(stacks, slices, radius):
    mesh = Mesh()
    grid = []
    for i in range(stacks + 1):
        v = i / stacks
        phi = v * math.pi
        row = []
        for j in range(slices + 1):
            u = j / slices
            theta = u * math.tau - math.pi
            normal = (
                math.sin(phi) * math.sin(theta),
                math.cos(phi),
                math.sin(phi) * math.cos(theta),
            )
            row.append(mesh.add(vmul(normal, radius), normal, (u, 1.0 - v)))
        grid.append(row)
    for i in range(stacks):
        for j in range(slices):
            a, b = grid[i][j], grid[i][j + 1]
            c, d = grid[i + 1][j], grid[i + 1][j + 1]
            mesh.tri(a, b, d)
            mesh.tri(a, d, c)
    return mesh


def lathe(profile, slices, uv_scale=1.0):
    mesh = Mesh()
    rings = []
    for index, (y, radius) in enumerate(profile):
        v = index / max(1, len(profile) - 1)
        ring = []
        for j in range(slices + 1):
            u = j / slices
            theta = u * math.tau
            normal = vnorm((math.sin(theta), 0.0, math.cos(theta)))
            if index > 0:
                y0, r0 = profile[index - 1]
                side = vnorm((radius - r0, y - y0, 0.0))
                normal = vnorm((side[0] * math.sin(theta), side[1], side[0] * math.cos(theta)))
            ring.append(
                mesh.add((radius * math.sin(theta), y, radius * math.cos(theta)), normal, (u * uv_scale, v))
            )
        rings.append(ring)
    for i in range(len(profile) - 1):
        for j in range(slices):
            a, b = rings[i][j], rings[i][j + 1]
            c, d = rings[i + 1][j], rings[i + 1][j + 1]
            mesh.tri(a, c, b)
            mesh.tri(b, c, d)
    fix_winding(mesh)
    return mesh


def box_aabb(x0, x1, y0, y1, z0, z1):
    mesh = Mesh()
    corners = (
        (x0, y0, z0),
        (x1, y0, z0),
        (x1, y1, z0),
        (x0, y1, z0),
        (x0, y0, z1),
        (x1, y0, z1),
        (x1, y1, z1),
        (x0, y1, z1),
    )

    def corner(index, normal, uv):
        return mesh.add(corners[index], normal, uv)

    faces = (
        ((4, 5, 6, 7), (0.0, 0.0, 1.0)),
        ((1, 0, 3, 2), (0.0, 0.0, -1.0)),
        ((5, 1, 2, 6), (1.0, 0.0, 0.0)),
        ((0, 4, 7, 3), (-1.0, 0.0, 0.0)),
        ((3, 7, 6, 2), (0.0, 1.0, 0.0)),
        ((0, 1, 5, 4), (0.0, -1.0, 0.0)),
    )
    for quad, normal in faces:
        a = corner(quad[0], normal, (0.0, 0.0))
        b = corner(quad[1], normal, (1.0, 0.0))
        c = corner(quad[2], normal, (1.0, 1.0))
        d = corner(quad[3], normal, (0.0, 1.0))
        mesh.tri(a, b, c)
        mesh.tri(a, c, d)
    return mesh


def box(size):
    x, y, z = size
    return box_aabb(-x / 2, x / 2, -y / 2, y / 2, -z / 2, z / 2)


def torus(major, minor, major_seg=28, minor_seg=12, uv_repeat=1.0):
    mesh = Mesh()
    rings = []
    for i in range(major_seg + 1):
        u = i / major_seg
        theta = u * math.tau
        center = (major * math.cos(theta), 0.0, major * math.sin(theta))
        ring = []
        for j in range(minor_seg + 1):
            v = j / minor_seg
            phi = v * math.tau
            normal = (
                math.cos(phi) * math.cos(theta),
                math.sin(phi),
                math.cos(phi) * math.sin(theta),
            )
            ring.append(mesh.add(vadd(center, vmul(normal, minor)), normal, (u * uv_repeat, v)))
        rings.append(ring)
    for i in range(major_seg):
        for j in range(minor_seg):
            a, b = rings[i][j], rings[i][j + 1]
            c, d = rings[i + 1][j], rings[i + 1][j + 1]
            mesh.tri(a, c, b)
            mesh.tri(b, c, d)
    fix_winding(mesh)
    return mesh


def _frames(points):
    frames = []
    for index, _point in enumerate(points):
        if index == 0:
            tangent = vsub(points[1], points[0])
        elif index == len(points) - 1:
            tangent = vsub(points[-1], points[-2])
        else:
            tangent = vsub(points[index + 1], points[index - 1])
        tangent = vnorm(tangent)
        helper = (0.0, 1.0, 0.0) if abs(tangent[1]) < 0.85 else (1.0, 0.0, 0.0)
        side = vnorm(vcross(tangent, helper))
        up = vnorm(vcross(side, tangent))
        frames.append((side, up))
    return frames


def tube(points, radius, sides=8, uv_repeat=1.0):
    mesh = Mesh()
    frames = _frames(points)
    rings = []
    radii = radius if isinstance(radius, list) else [radius] * len(points)
    for index, point in enumerate(points):
        side, up = frames[index]
        ring = []
        for s in range(sides):
            angle = s / sides * math.tau
            normal = vadd(vmul(side, math.cos(angle)), vmul(up, math.sin(angle)))
            ring.append(
                mesh.add(
                    vadd(point, vmul(normal, radii[index])),
                    normal,
                    (s / sides, index / max(1, len(points) - 1) * uv_repeat),
                )
            )
        rings.append(ring)
    for index in range(len(points) - 1):
        for s in range(sides):
            s2 = (s + 1) % sides
            a, b = rings[index][s], rings[index][s2]
            c, d = rings[index + 1][s], rings[index + 1][s2]
            mesh.tri(a, c, b)
            mesh.tri(b, c, d)
    fix_winding(mesh)
    return mesh


def ribbon_flat(points, width, thickness, uv_repeat=4.0):
    """Ribbon whose wide face points toward +Z, so bows read from the front."""
    mesh = Mesh()
    rings = []
    for index, point in enumerate(points):
        if index == 0:
            tangent = vsub(points[1], points[0])
        elif index == len(points) - 1:
            tangent = vsub(points[-1], points[-2])
        else:
            tangent = vsub(points[index + 1], points[index - 1])
        tangent = vnorm(tangent)
        side = vcross(tangent, (0.0, 0.0, 1.0))
        if vlen(side) < 0.25:
            side = vcross(tangent, (0.0, 1.0, 0.0))
        side = vnorm(side)
        facing = (0.0, 0.0, 1.0)
        v = index / max(1, len(points) - 1) * uv_repeat
        corners = (
            (vadd(vmul(side, width / 2), vmul(facing, thickness / 2)), facing),
            (vadd(vmul(side, -width / 2), vmul(facing, thickness / 2)), facing),
            (vadd(vmul(side, -width / 2), vmul(facing, -thickness / 2)), vmul(facing, -1)),
            (vadd(vmul(side, width / 2), vmul(facing, -thickness / 2)), vmul(facing, -1)),
        )
        rings.append([mesh.add(vadd(point, corner), normal, (s / 3, v)) for s, (corner, normal) in enumerate(corners)])
    for index in range(len(points) - 1):
        for s in range(4):
            s2 = (s + 1) % 4
            a, b = rings[index][s], rings[index][s2]
            c, d = rings[index + 1][s], rings[index + 1][s2]
            mesh.tri(a, b, d)
            mesh.tri(a, d, c)
    fix_winding(mesh)
    return mesh


def ribbon(points, width, thickness, uv_repeat=4.0):
    mesh = Mesh()
    frames = _frames(points)
    rings = []
    for index, point in enumerate(points):
        side, up = frames[index]
        offsets = (
            (vmul(side, width / 2), (1.0, 0.5)),
            (vmul(side, -width / 2), (0.0, 0.5)),
            (vadd(vmul(side, -width / 2), vmul(up, thickness)), (0.0, 1.0)),
            (vadd(vmul(side, width / 2), vmul(up, thickness)), (1.0, 1.0)),
            (vadd(vmul(side, width / 2), vmul(up, -thickness)), (1.0, 0.0)),
            (vadd(vmul(side, -width / 2), vmul(up, -thickness)), (0.0, 0.0)),
        )
        # Rebuild as an actual rectangular tube: four edges.
        del offsets
        hw = vmul(side, width / 2)
        ht = vmul(up, thickness / 2)
        corners = (
            vadd(hw, ht),
            vsub(vmul(hw, -1), vmul(ht, -1)) if False else vadd(vmul(side, -width / 2), ht),
            vadd(vmul(side, -width / 2), vmul(up, -thickness / 2)),
            vadd(hw, vmul(up, -thickness / 2)),
        )
        normals = (up, vmul(side, -1), vmul(up, -1), side)
        ring = []
        v = index / max(1, len(points) - 1) * uv_repeat
        for corner, normal in zip(corners, normals):
            ring.append(mesh.add(vadd(point, corner), normal, (0.5, v)))
        # Duplicate the first corner so the seam has two uv columns. Indices wrap instead.
        rings.append(ring)
    for index in range(len(points) - 1):
        for s in range(4):
            s2 = (s + 1) % 4
            a, b = rings[index][s], rings[index][s2]
            c, d = rings[index + 1][s], rings[index + 1][s2]
            mesh.tri(a, b, d)
            mesh.tri(a, d, c)
    fix_winding(mesh)
    return mesh


def ellipse(cx, cy, cz, rx, ry, a0, a1, count, z_wave=0.0):
    points = []
    for i in range(count):
        t = a0 + (a1 - a0) * i / (count - 1)
        points.append((cx + rx * math.cos(t), cy + ry * math.sin(t), cz + z_wave * math.sin(t)))
    return points


def wavy_tier(y0, y1, radius, stacks=4, slices=40, amplitude=0.07, phase=0.0):
    profile = []
    for i in range(stacks + 1):
        t = i / stacks
        y = y0 + (y1 - y0) * t
        taper = 1.0 - t * 0.72
        profile.append((y, radius * taper))
    mesh = Mesh()
    rings = []
    for index, (y, base_radius) in enumerate(profile):
        ring = []
        v = index / stacks
        for j in range(slices + 1):
            u = j / slices
            theta = u * math.tau
            wave = 1.0 + amplitude * math.sin(5 * theta + phase) + 0.035 * math.sin(9 * theta - phase)
            radius_here = base_radius * wave
            normal = vnorm((math.sin(theta), 0.35, math.cos(theta)))
            ring.append(mesh.add((radius_here * math.sin(theta), y, radius_here * math.cos(theta)), normal, (u, v)))
        rings.append(ring)
    for i in range(stacks):
        for j in range(slices):
            a, b = rings[i][j], rings[i][j + 1]
            c, d = rings[i + 1][j], rings[i + 1][j + 1]
            mesh.tri(a, c, b)
            mesh.tri(b, c, d)
    fix_winding(mesh)
    return mesh


def star_mesh(outer, inner, depth):
    mesh = Mesh()
    points = []
    for i in range(10):
        angle = -math.pi / 2 + i * math.pi / 5
        radius = outer if i % 2 == 0 else inner
        points.append((radius * math.cos(angle), radius * math.sin(angle)))
    front = []
    back = []
    for x, y in points:
        front.append(mesh.add((x, y, depth / 2), (0.0, 0.0, 1.0), (x, y)))
        back.append(mesh.add((x, y, -depth / 2), (0.0, 0.0, -1.0), (x, y)))
    hub_f = mesh.add((0.0, 0.0, depth * 0.85), (0.0, 0.0, 1.0), (0.0, 0.0))
    hub_b = mesh.add((0.0, 0.0, -depth * 0.85), (0.0, 0.0, -1.0), (0.0, 0.0))
    count = 10
    for i in range(count):
        j = (i + 1) % count
        mesh.tri(hub_f, front[i], front[j])
        mesh.tri(hub_b, back[j], back[i])
        mesh.tri(front[i], back[i], front[j])
        mesh.tri(front[j], back[i], back[j])
    fix_winding(mesh)
    return mesh


def srgb(red, green, blue):
    def convert(channel):
        channel = channel / 255.0
        if channel <= 0.04045:
            return channel / 12.92
        return ((channel + 0.055) / 1.055) ** 2.4

    return [convert(red), convert(green), convert(blue), 1.0]


def jpeg_bytes(image, quality=88):
    buffer = io.BytesIO()
    image.convert("RGB").save(buffer, format="JPEG", quality=quality)
    return buffer.getvalue()


def paint_bauble():
    width, height = 1024, 512
    image = Image.new("RGB", (width, height), (128, 18, 28))
    pixels = image.load()
    for y in range(height):
        v = y / (height - 1)
        shade = 1.0 - 0.18 * abs(v - 0.42)
        for x in range(width):
            noise = ((x * 37 + y * 17) % 29) / 29.0
            red = int(max(0, min(255, (132 + noise * 18) * shade)))
            green = int(max(0, min(255, (16 + noise * 8) * shade)))
            blue = int(max(0, min(255, (24 + noise * 6) * shade)))
            pixels[x, y] = (red, green, blue)
    draw = ImageDraw.Draw(image)
    gold = (214, 176, 96)
    gold_dark = (168, 124, 58)

    def snowflake(cx, cy, radius, stroke):
        for arm in range(6):
            angle = arm * math.pi / 3 - math.pi / 2
            x1 = cx + radius * math.cos(angle)
            y1 = cy + radius * math.sin(angle)
            draw.line((cx, cy, x1, y1), fill=gold, width=stroke)
            for branch in (0.42, 0.68):
                bx = cx + radius * branch * math.cos(angle)
                by = cy + radius * branch * math.sin(angle)
                for side in (-0.55, 0.55):
                    a2 = angle + side
                    length = radius * 0.28 * (1.15 - branch)
                    draw.line(
                        (bx, by, bx + length * math.cos(a2), by + length * math.sin(a2)),
                        fill=gold,
                        width=max(1, stroke - 1),
                    )
        draw.ellipse((cx - 4, cy - 4, cx + 4, cy + 4), fill=gold_dark)

    def scroll(cx, cy, scale):
        pts = []
        for i in range(28):
            t = i / 27
            ang = -1.1 + t * 2.4
            pts.append((cx + math.cos(ang) * scale * t, cy + t * scale * 1.6 + math.sin(ang) * scale * 0.35))
        draw.line(pts, fill=gold, width=3)
        draw.arc((cx - scale, cy - scale * 0.2, cx + scale * 0.2, cy + scale), 200, 40, fill=gold, width=3)

    for u, v, radius in (
        (0.50, 0.58, 78),
        (0.22, 0.62, 64),
        (0.78, 0.60, 64),
        (0.50, 0.30, 48),
        (0.30, 0.34, 36),
        (0.70, 0.33, 36),
    ):
        snowflake(int(u * width), int(v * height), radius, 4 if radius > 50 else 3)
    for u, v, scale in ((0.36, 0.48, 34), (0.64, 0.48, 34), (0.50, 0.74, 28), (0.16, 0.46, 26), (0.84, 0.46, 26)):
        scroll(int(u * width), int(v * height), scale)
    # Teardrop on the front.
    cx, cy = width // 2, int(height * 0.47)
    draw.polygon([(cx, cy - 52), (cx + 16, cy + 8), (cx, cy + 22), (cx - 16, cy + 8)], outline=gold)
    draw.line((cx, cy - 52, cx, cy + 22), fill=gold, width=3)
    draw.ellipse((cx - 5, cy + 28, cx + 5, cy + 38), outline=gold, width=2)
    orm = Image.new("RGB", (width, height), (255, 150, 28))
    orm_px = orm.load()
    color_px = image.load()
    for y in range(height):
        for x in range(width):
            red, green, blue = color_px[x, y]
            if green > 90 and red > 140:
                orm_px[x, y] = (255, 70, 235)
            else:
                orm_px[x, y] = (255, 150, 24)
    return image, orm


def paint_knit(base, stitch, size=256):
    image = Image.new("RGB", (size, size), base)
    draw = ImageDraw.Draw(image)
    step = 16
    for row in range(0, size + step, step):
        for col in range(0, size + step, step):
            shift = step // 2 if (row // step) % 2 else 0
            x = col + shift
            draw.arc((x - 7, row - 8, x + 7, row + 6), 200, 340, fill=stitch, width=2)
            draw.arc((x - 6, row - 2, x + 6, row + 10), 20, 160, fill=tuple(max(0, c - 28) for c in stitch), width=2)
    return image


def paint_wood():
    image = Image.new("RGB", (256, 256), (92, 58, 32))
    pixels = image.load()
    for y in range(256):
        for x in range(256):
            grain = math.sin(y * 0.35 + math.sin(x * 0.08) * 3.0)
            knot = math.sin(x * 0.2) * 0.5
            red = int(max(0, min(255, 118 + grain * 24 + knot * 10)))
            green = int(max(0, min(255, 74 + grain * 16)))
            blue = int(max(0, min(255, 40 + grain * 8)))
            pixels[x, y] = (red, green, blue)
    return image


class Model:
    def __init__(self, name):
        self.name = name
        self.prims = []
        self.materials = {}

    def material(self, name, color, metallic=0.0, roughness=0.6, emissive=(0, 0, 0), texture=None, orm=None, double_sided=False):
        self.materials[name] = {
            "color": color,
            "metallic": metallic,
            "roughness": roughness,
            "emissive": emissive,
            "texture": texture,
            "orm": orm,
            "double_sided": double_sided,
        }

    def add(self, mesh, material, rotation=I3, translation=(0.0, 0.0, 0.0)):
        baked = Mesh()
        merge(baked, mesh, rotation, translation)
        fix_winding(baked)
        if baked.tris() == 0:
            return
        self.prims.append((baked, material))

    def ground(self):
        points = [point for mesh, _material in self.prims for point in mesh.p]
        min_x = min(point[0] for point in points)
        max_x = max(point[0] for point in points)
        min_y = min(point[1] for point in points)
        max_y = max(point[1] for point in points)
        min_z = min(point[2] for point in points)
        max_z = max(point[2] for point in points)
        shift = (-(min_x + max_x) / 2, -min_y, -(min_z + max_z) / 2)
        for mesh, _material in self.prims:
            mesh.p = [vadd(point, shift) for point in mesh.p]
        return {
            "size": (max_x - min_x, max_y - min_y, max_z - min_z),
            "tris": sum(mesh.tris() for mesh, _material in self.prims),
        }

    def write(self, path):
        images = []
        image_of = {}

        def add_image(pil):
            key = id(pil)
            if key not in image_of:
                image_of[key] = len(images)
                images.append(jpeg_bytes(pil))
            return image_of[key]

        blob = bytearray()
        buffer_views = []
        accessors = []

        def push(data, target=None):
            while len(blob) % 4:
                blob.append(0)
            view = {"buffer": 0, "byteOffset": len(blob), "byteLength": len(data)}
            if target is not None:
                view["target"] = target
            buffer_views.append(view)
            blob.extend(data)
            return len(buffer_views) - 1

        primitives = []
        material_order = []
        material_index = {}
        for _mesh, material_name in self.prims:
            if material_name not in material_index:
                material_index[material_name] = len(material_order)
                material_order.append(material_name)

        for mesh, material_name in self.prims:
            position = [component for point in mesh.p for component in point]
            normal = [component for point in mesh.n for component in point]
            uv = [component for point in mesh.uv for component in point]
            indices = mesh.idx
            pos_view = push(struct.pack("<" + "f" * len(position), *position), 34962)
            nrm_view = push(struct.pack("<" + "f" * len(normal), *normal), 34962)
            uv_view = push(struct.pack("<" + "f" * len(uv), *uv), 34962)
            idx_view = push(struct.pack("<" + "I" * len(indices), *indices), 34963)

            def accessor(view, component_type, type_name, count, minimum=None, maximum=None):
                entry = {
                    "bufferView": view,
                    "componentType": component_type,
                    "count": count,
                    "type": type_name,
                }
                if minimum is not None:
                    entry["min"] = minimum
                    entry["max"] = maximum
                accessors.append(entry)
                return len(accessors) - 1

            xs = mesh.p[0::1]
            pos_acc = accessor(
                pos_view,
                5126,
                "VEC3",
                len(mesh.p),
                [min(point[0] for point in mesh.p), min(point[1] for point in mesh.p), min(point[2] for point in mesh.p)],
                [max(point[0] for point in mesh.p), max(point[1] for point in mesh.p), max(point[2] for point in mesh.p)],
            )
            nrm_acc = accessor(nrm_view, 5126, "VEC3", len(mesh.n))
            uv_acc = accessor(uv_view, 5126, "VEC2", len(mesh.uv))
            idx_acc = accessor(idx_view, 5125, "SCALAR", len(indices))
            primitives.append(
                {
                    "attributes": {"POSITION": pos_acc, "NORMAL": nrm_acc, "TEXCOORD_0": uv_acc},
                    "indices": idx_acc,
                    "material": material_index[material_name],
                    "mode": 4,
                }
            )

        image_views = []
        for encoded in images:
            image_views.append(push(encoded))

        gltf_images = []
        textures = []
        for view in image_views:
            image_index = len(gltf_images)
            gltf_images.append({"bufferView": view, "mimeType": "image/jpeg"})
            textures.append({"sampler": 0, "source": image_index})

        gltf_materials = []
        for name in material_order:
            spec = self.materials[name]
            pbr = {
                "baseColorFactor": spec["color"],
                "metallicFactor": spec["metallic"],
                "roughnessFactor": spec["roughness"],
            }
            if spec["texture"] is not None:
                pbr["baseColorTexture"] = {"index": add_image(spec["texture"])}
                pbr["baseColorFactor"] = [1.0, 1.0, 1.0, 1.0]
            if spec["orm"] is not None:
                orm_index = add_image(spec["orm"])
                pbr["metallicRoughnessTexture"] = {"index": orm_index}
            material = {
                "name": name,
                "pbrMetallicRoughness": pbr,
                "emissiveFactor": list(spec["emissive"]),
                "doubleSided": spec["double_sided"],
            }
            if spec["orm"] is not None:
                material["occlusionTexture"] = {"index": add_image(spec["orm"])}
            gltf_materials.append(material)

        # Images referenced above were appended after the mesh blob. Rebuild is unnecessary
        # because add_image was called before this loop... wait, add_image is called HERE,
        # after image_views was snapshotted. Fix by collecting images first.
        raise RuntimeError("writer control flow is completed below")


def _write(model, path):
    # Collect textures in a stable order before packing the buffer.
    image_list = []
    image_index = {}

    def use_image(pil):
        if pil is None:
            return None
        key = id(pil)
        if key not in image_index:
            image_index[key] = len(image_list)
            image_list.append(jpeg_bytes(pil))
        return image_index[key]

    material_order = []
    for _mesh, material_name in model.prims:
        if material_name not in material_order:
            material_order.append(material_name)
    texture_slots = {}
    for name in material_order:
        spec = model.materials[name]
        texture_slots[name] = (use_image(spec["texture"]), use_image(spec["orm"]))

    blob = bytearray()
    buffer_views = []
    accessors = []

    def push(data, target=None):
        while len(blob) % 4:
            blob.append(0)
        view = {"buffer": 0, "byteOffset": len(blob), "byteLength": len(data)}
        if target is not None:
            view["target"] = target
        buffer_views.append(view)
        blob.extend(data)
        return len(buffer_views) - 1

    primitives = []
    for mesh, material_name in model.prims:
        position = [component for point in mesh.p for component in point]
        normal = [component for point in mesh.n for component in point]
        uv = [component for point in mesh.uv for component in point]
        pos_view = push(struct.pack("<" + "f" * len(position), *position), 34962)
        nrm_view = push(struct.pack("<" + "f" * len(normal), *normal), 34962)
        uv_view = push(struct.pack("<" + "f" * len(uv), *uv), 34962)
        idx_view = push(struct.pack("<" + "I" * len(mesh.idx), *mesh.idx), 34963)

        def accessor(view, component_type, type_name, count, minimum=None, maximum=None):
            entry = {"bufferView": view, "componentType": component_type, "count": count, "type": type_name}
            if minimum is not None:
                entry["min"] = [round(value, 6) for value in minimum]
                entry["max"] = [round(value, 6) for value in maximum]
            accessors.append(entry)
            return len(accessors) - 1

        primitives.append(
            {
                "attributes": {
                    "POSITION": accessor(
                        pos_view,
                        5126,
                        "VEC3",
                        len(mesh.p),
                        [min(p[0] for p in mesh.p), min(p[1] for p in mesh.p), min(p[2] for p in mesh.p)],
                        [max(p[0] for p in mesh.p), max(p[1] for p in mesh.p), max(p[2] for p in mesh.p)],
                    ),
                    "NORMAL": accessor(nrm_view, 5126, "VEC3", len(mesh.n)),
                    "TEXCOORD_0": accessor(uv_view, 5126, "VEC2", len(mesh.uv)),
                },
                "indices": accessor(idx_view, 5125, "SCALAR", len(mesh.idx)),
                "material": material_order.index(material_name),
                "mode": 4,
            }
        )

    gltf_images = []
    for encoded in image_list:
        gltf_images.append({"bufferView": push(encoded), "mimeType": "image/jpeg"})

    materials = []
    for name in material_order:
        spec = model.materials[name]
        color_index, orm_index = texture_slots[name]
        pbr = {
            "baseColorFactor": spec["color"] if color_index is None else [1, 1, 1, 1],
            "metallicFactor": spec["metallic"],
            "roughnessFactor": spec["roughness"],
        }
        if color_index is not None:
            pbr["baseColorTexture"] = {"index": color_index}
        if orm_index is not None:
            pbr["metallicRoughnessTexture"] = {"index": orm_index}
        material = {
            "name": name,
            "pbrMetallicRoughness": pbr,
            "emissiveFactor": list(spec["emissive"]),
            "doubleSided": spec["double_sided"],
        }
        if orm_index is not None:
            material["occlusionTexture"] = {"index": orm_index}
        materials.append(material)

    gltf = {
        "asset": {"version": "2.0", "generator": "snowman-butler-handmade"},
        "scene": 0,
        "scenes": [{"nodes": [0]}],
        "nodes": [{"name": model.name, "mesh": 0}],
        "meshes": [{"name": model.name, "primitives": primitives}],
        "materials": materials,
        "accessors": accessors,
        "bufferViews": buffer_views,
        "buffers": [{"byteLength": len(blob)}],
    }
    if gltf_images:
        gltf["images"] = gltf_images
        gltf["textures"] = [{"sampler": 0, "source": index} for index in range(len(gltf_images))]
        gltf["samplers"] = [{"magFilter": 9729, "minFilter": 9987, "wrapS": 10497, "wrapT": 10497}]

    json_chunk = json.dumps(gltf, separators=(",", ":")).encode("utf-8")
    while len(json_chunk) % 4:
        json_chunk += b" "
    bin_chunk = bytes(blob)
    while len(bin_chunk) % 4:
        bin_chunk += b"\x00"
    total = 12 + 8 + len(json_chunk) + 8 + len(bin_chunk)
    data = bytearray()
    data += struct.pack("<III", 0x46546C67, 2, total)
    data += struct.pack("<I", len(json_chunk)) + b"JSON" + json_chunk
    data += struct.pack("<I", len(bin_chunk)) + b"BIN\x00" + bin_chunk
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(data)


def bow(model, material, origin, scale=1.0, loops=2, tail=0.09):
    x, y, z = origin
    for side in (-1, 1):
        for loop_index in range(loops):
            radius_x = (0.055 - loop_index * 0.012) * scale
            radius_y = (0.042 - loop_index * 0.008) * scale
            points = ellipse(
                x + side * radius_x * 0.55,
                y + radius_y * 0.15,
                z,
                radius_x,
                radius_y,
                0.35,
                math.tau - 0.35,
                18,
                z_wave=0.008 * scale,
            )
            model.add(ribbon_flat(points, 0.032 * scale, 0.004 * scale, uv_repeat=3.0), material)
    for side, tilt in ((-1, -0.5), (1, 0.35)):
        points = [
            (x, y, z + 0.01 * scale),
            (x + side * 0.028 * scale, y - tail * 0.45, z + 0.016 * scale),
            (x + side * 0.05 * scale, y - tail, z + 0.02 * scale),
        ]
        model.add(ribbon_flat(points, 0.026 * scale, 0.003 * scale, uv_repeat=2.0), material)
    knot = sphere(8, 10, 0.016 * scale)
    model.add(knot, material, translation=(x, y, z + 0.006 * scale))


def build_bauble():
    color, orm = paint_bauble()
    model = Model("bauble_red")
    model.material("lacquer", srgb(140, 20, 30), 0.15, 0.22, texture=color, orm=orm)
    model.material("gold", srgb(214, 176, 90), 1.0, 0.28)
    radius = 0.055
    model.add(sphere(28, 40, radius), "lacquer", translation=(0.0, radius, 0.0))
    cap_y = radius * 2 - 0.006
    model.add(lathe([(0.0, 0.012), (0.008, 0.014), (0.014, 0.016), (0.020, 0.013)], 20), "gold", translation=(0.0, cap_y, 0.0))
    model.add(torus(0.015, 0.0032, 18, 8), "gold", rot_x(math.pi / 2), (0.0, cap_y + 0.004, 0.0))
    ring = torus(0.007, 0.0022, 16, 8)
    model.add(ring, "gold", translation=(0.0, cap_y + 0.028, 0.0))
    rope = []
    for i in range(10):
        t = i / 9
        rope.append((t * 0.012, cap_y + 0.026 + t * 0.012, t * 0.004))
    loop = ellipse(0.018, cap_y + 0.046, 0.006, 0.010, 0.008, math.pi * 0.15, math.pi * 1.85, 14)
    model.add(tube(rope + loop, 0.0036, sides=8), "gold")
    return model


def build_snowman():
    model = Model("snowman")
    knit = paint_knit((176, 42, 46), (214, 92, 92))
    model.material("snow", srgb(236, 240, 244), 0.0, 0.78)
    model.material("snow_deep", srgb(214, 224, 232), 0.0, 0.86)
    model.material("coal", srgb(28, 30, 34), 0.15, 0.45)
    model.material("carrot", srgb(214, 112, 36), 0.0, 0.55)
    model.material("cloth", srgb(186, 36, 42), 0.0, 0.72, texture=knit)
    model.material("fur", srgb(244, 244, 246), 0.0, 0.92)
    model.material("twig", srgb(92, 58, 34), 0.0, 0.84, texture=paint_wood())
    mound = lathe([(0.0, 0.02), (0.025, 0.34), (0.07, 0.28), (0.11, 0.12), (0.13, 0.02)], 24)
    model.add(mound, "snow_deep")
    model.add(sphere(22, 32, 0.30), "snow", translation=(0.0, 0.32, 0.0))
    model.add(sphere(18, 28, 0.175), "snow", translation=(0.0, 0.72, 0.0))
    # Face toward +Z.
    for dx, dy in ((-0.055, 0.745), (0.055, 0.745)):
        model.add(sphere(6, 8, 0.018), "coal", translation=(dx, dy, 0.158))
    model.add(lathe([(0.0, 0.02), (0.055, 0.012), (0.09, 0.004)], 10), "carrot", rot_x(math.pi / 2), (0.0, 0.715, 0.15))
    for i, angle in enumerate((-0.55, -0.28, 0.0, 0.28, 0.55)):
        model.add(
            sphere(5, 6, 0.011),
            "coal",
            translation=(math.sin(angle) * 0.055, 0.655 - abs(angle) * 0.01, 0.155 + math.cos(angle) * 0.01),
        )
    for dy, radius in ((0.46, 0.022), (0.38, 0.020), (0.30, 0.018)):
        model.add(sphere(6, 8, radius), "coal", translation=(0.0, dy, 0.27))
    scarf = torus(0.145, 0.028, 28, 10, uv_repeat=5.0)
    model.add(scarf, "cloth", translation=(0.0, 0.60, 0.02))
    model.add(ribbon_flat([(0.01, 0.58, 0.24), (0.035, 0.44, 0.38), (0.05, 0.30, 0.40)], 0.075, 0.01, 3.0), "cloth")
    for side in (-0.03, -0.01, 0.01, 0.03):
        model.add(box_aabb(0.04 + side, 0.05 + side, 0.22, 0.31, 0.385, 0.405), "cloth")
    hat_rot = rot_z(-0.32)
    brim_at = (0.0, 0.86, 0.0)
    brim = torus(0.13, 0.022, 24, 8)
    for index, point in enumerate(brim.p):
        brim.p[index] = (point[0], point[1] * 0.42, point[2])
    model.add(brim, "cloth", hat_rot, brim_at)
    fur = torus(0.10, 0.028, 22, 8)
    for index, point in enumerate(fur.p):
        fur.p[index] = (point[0], point[1] * 0.7, point[2])
    model.add(fur, "fur", hat_rot, (0.0, 0.89, 0.0))
    cone = lathe([(0.0, 0.085), (0.15, 0.038), (0.22, 0.01)], 16, uv_scale=3.0)
    model.add(cone, "cloth", hat_rot, (0.0, 0.90, 0.0))
    tip = vadd((0.0, 0.90, 0.0), apply(hat_rot, (0.0, 0.22, 0.0)))
    model.add(sphere(8, 10, 0.04), "fur", translation=tip)

    def arm(sign):
        start = (sign * 0.26, 0.50, 0.02)
        mid = (sign * 0.48, 0.60, 0.03)
        tip = (sign * 0.64, 0.66, 0.0)
        model.add(tube([start, mid, tip], [0.016, 0.012, 0.008], sides=6), "twig")
        model.add(tube([mid, (sign * 0.58, 0.74, 0.06), (sign * 0.66, 0.78, 0.08)], [0.01, 0.007, 0.004], 5), "twig")
        model.add(tube([vadd(mid, (sign * 0.06, 0.02, 0.0)), (sign * 0.70, 0.58, -0.02)], [0.008, 0.004], 5), "twig")

    arm(1)
    arm(-1)
    return model


def build_gift(name, wrap, band, width, height, depth, bow_scale, loops):
    model = Model(name)
    model.material("wrap", wrap, 0.25, 0.42)
    model.material("band", band, 0.85, 0.32, double_sided=True)
    x, y, z = width / 2, height, depth / 2
    model.add(box_aabb(-x, x, 0.0, height, -z, z), "wrap")
    ribbon_w = min(width, depth) * 0.16
    model.add(box_aabb(-ribbon_w / 2, ribbon_w / 2, 0.0, height + 0.008, -z - 0.006, z + 0.006), "band")
    belt_y = height * 0.46
    model.add(box_aabb(-x - 0.006, x + 0.006, belt_y, belt_y + ribbon_w, -z - 0.006, z + 0.006), "band")
    # Diagonal crease, slightly darker wrap.
    model.material("crease", [c * 0.82 for c in wrap[:3]] + [1], 0.2, 0.5)
    model.add(box_aabb(-x * 0.55, -x * 0.50, height * 0.15, height * 0.92, z - 0.0015, z + 0.0015), "crease")
    model.add(box_aabb(x * 0.50, x * 0.55, height * 0.15, height * 0.92, z - 0.0015, z + 0.0015), "crease")
    bow(model, "band", (0.0, height + 0.01, 0.0), bow_scale, loops, tail=height * 0.55)
    return model


def foliage_radius(y):
    tiers = (
        (0.34, 0.58),
        (0.55, 0.50),
        (0.76, 0.42),
        (0.96, 0.33),
        (1.16, 0.24),
        (1.34, 0.16),
        (1.50, 0.08),
    )
    if y <= tiers[0][0]:
        return tiers[0][1]
    if y >= tiers[-1][0]:
        return tiers[-1][1]
    for (y0, r0), (y1, r1) in zip(tiers, tiers[1:]):
        if y0 <= y <= y1:
            t = (y - y0) / (y1 - y0)
            return r0 + (r1 - r0) * t
    return 0.2


def build_tree():
    model = Model("christmas_tree")
    wood = paint_wood()
    model.material("needle", srgb(28, 92, 46), 0.0, 0.82)
    model.material("needle_dark", srgb(16, 62, 34), 0.0, 0.88)
    model.material("snow", srgb(236, 240, 244), 0.0, 0.8)
    model.material("wood", srgb(110, 70, 38), 0.0, 0.72, texture=wood)
    model.material("red", srgb(154, 24, 32), 0.35, 0.28)
    model.material("gold", srgb(212, 170, 78), 1.0, 0.3)
    model.material("light", srgb(255, 236, 196), 0.0, 0.35, emissive=(1.0, 0.78, 0.38))
    model.material("star", srgb(255, 214, 120), 0.7, 0.28, emissive=(0.85, 0.62, 0.22))
    model.add(box_aabb(-0.20, 0.20, 0.0, 0.028, -0.045, 0.045), "wood")
    model.add(box_aabb(-0.045, 0.045, 0.0, 0.028, -0.20, 0.20), "wood")
    model.add(lathe([(0.03, 0.055), (0.22, 0.04), (0.40, 0.028)], 12, 2.0), "wood")
    tiers = (
        (0.30, 0.62, 0.58, 0.0),
        (0.50, 0.84, 0.50, 0.6),
        (0.70, 1.04, 0.42, 1.2),
        (0.90, 1.22, 0.33, 0.4),
        (1.08, 1.38, 0.24, 1.0),
        (1.26, 1.52, 0.15, 0.2),
    )
    for index, (y0, y1, radius, phase) in enumerate(tiers):
        model.add(wavy_tier(y0, y1, radius, 4, 36, 0.16, phase), "needle" if index % 2 == 0 else "needle_dark")
        for j in range(8):
            theta = j / 8 * math.tau + phase
            rim = radius * (1.0 + 0.06 * math.sin(5 * theta))
            model.add(
                sphere(4, 6, 0.028),
                "snow",
                translation=(rim * math.sin(theta), y0 + 0.02, rim * math.cos(theta)),
            )
    for j in range(18):
        theta = j / 18 * math.tau
        y = 0.48 + (j % 6) * 0.16
        direction = (math.sin(theta), 0.25, math.cos(theta))
        branch = lathe([(0.0, 0.01), (0.18, 0.028), (0.30, 0.0)], 6)
        model.add(branch, "needle_dark", rot_from_y(direction), (math.sin(theta) * foliage_radius(y) * 0.55, y, math.cos(theta) * foliage_radius(y) * 0.55))
    colors = ("red", "gold")
    for i in range(16):
        t = i / 15
        y = 0.42 + t * 1.05
        theta = t * 8.0 + (0.4 if i % 2 else 0.0)
        radius = foliage_radius(y) * 0.78
        model.add(sphere(8, 12, 0.038 if i % 3 else 0.046), colors[i % 2], translation=(radius * math.sin(theta), y, radius * math.cos(theta)))
    for i in range(28):
        t = i / 27
        y = 0.40 + t * 1.12
        theta = t * 11.0
        radius = foliage_radius(y) * 0.7
        model.add(
            sphere(4, 6, 0.012),
            "light",
            translation=(radius * math.sin(theta), y, radius * math.cos(theta)),
        )
    model.add(star_mesh(0.09, 0.04, 0.025), "star", translation=(0.0, 1.64, 0.0))
    return model


def build_wreath():
    model = Model("wreath")
    model.material("needle", srgb(26, 86, 42), 0.0, 0.84)
    model.material("needle_dark", srgb(16, 58, 30), 0.0, 0.88)
    model.material("berry", srgb(168, 28, 36), 0.2, 0.32)
    model.material("cone", srgb(120, 72, 40), 0.0, 0.7)
    model.material("bow", srgb(176, 32, 42), 0.05, 0.4, double_sided=True)
    ring = torus(0.18, 0.045, 36, 10)
    model.add(ring, "needle", rot_x(math.pi / 2))
    for i in range(40):
        theta = i / 40 * math.tau
        direction = (math.cos(theta), math.sin(theta), 0.15 * math.sin(3 * theta))
        sprig = lathe([(0.0, 0.006), (0.045, 0.014), (0.06, 0.0)], 5)
        center = (0.18 * math.cos(theta), 0.18 * math.sin(theta), 0.0)
        model.add(sprig, "needle_dark" if i % 2 else "needle", rot_from_y(direction), center)
    for theta in (0.4, 1.2, 2.2, 2.8, 4.0, 5.1):
        center = (0.18 * math.cos(theta), 0.18 * math.sin(theta), 0.03)
        for offset in ((0, 0), (0.014, 0.006), (-0.01, 0.012)):
            model.add(sphere(6, 8, 0.016), "berry", translation=vadd(center, (offset[0], offset[1], 0.02)))
    for theta in (3.4, 4.3, 2.4):
        cone = lathe([(0.0, 0.016), (0.035, 0.012), (0.055, 0.004)], 8)
        outward = (math.cos(theta), math.sin(theta), 0.35)
        model.add(cone, "cone", rot_from_y(outward), (0.16 * math.cos(theta), 0.16 * math.sin(theta), 0.03))
    bow(model, "bow", (0.02, 0.16, 0.04), 0.72, loops=2, tail=0.07)
    return model


def build_star():
    model = Model("star")
    model.material("glow", srgb(255, 220, 150), 0.35, 0.25, emissive=(1.0, 0.78, 0.35))
    model.add(star_mesh(0.10, 0.045, 0.028), "glow")
    return model


def build_bells():
    model = Model("bells")
    model.material("gold", srgb(212, 170, 78), 1.0, 0.26)
    model.material("gold_dark", srgb(150, 110, 48), 1.0, 0.35)
    model.material("bow", srgb(176, 32, 42), 0.05, 0.38, double_sided=True)
    profile = (
        (0.0, 0.055),
        (0.008, 0.048),
        (0.022, 0.034),
        (0.05, 0.022),
        (0.072, 0.016),
        (0.086, 0.018),
    )
    for side, tilt in ((-1, 0.18), (1, -0.18)):
        model.add(lathe(profile, 20), "gold", rot_z(tilt * side), (side * 0.038, 0.0, 0.0))
        model.add(sphere(6, 8, 0.008), "gold_dark", translation=(side * 0.038, 0.028, 0.0))
    model.add(torus(0.012, 0.003, 12, 6), "gold", translation=(0.0, 0.098, 0.0))
    bow(model, "bow", (0.0, 0.11, 0.0), 0.55, loops=2, tail=0.035)
    return model


def build_stocking():
    model = Model("stocking")
    knit = paint_knit((168, 36, 44), (236, 230, 226))
    model.material("knit", srgb(168, 36, 44), 0.0, 0.78, texture=knit)
    model.material("cuff", srgb(244, 244, 246), 0.0, 0.9)
    model.material("loop", srgb(120, 24, 30), 0.0, 0.6)
    foot = lathe([(0.0, 0.038), (0.09, 0.036), (0.12, 0.02)], 12, 3.0)
    model.add(foot, "knit", rot_z(-math.pi / 2), (0.02, 0.04, 0.0))
    model.add(sphere(10, 14, 0.04), "knit", translation=(0.02, 0.055, 0.0))
    leg = lathe([(0.0, 0.042), (0.12, 0.046), (0.18, 0.05)], 14, 3.0)
    model.add(leg, "knit", translation=(-0.01, 0.07, 0.0))
    model.add(lathe([(0.0, 0.055), (0.055, 0.058), (0.07, 0.052)], 16), "cuff", translation=(-0.01, 0.24, 0.0))
    model.add(torus(0.014, 0.004, 12, 6), "loop", rot_x(math.pi / 2), (0.015, 0.325, 0.0))
    return model


def preview(model, path):
    size = 380
    span_points = [point for mesh, _material in model.prims for point in mesh.p]
    min_x = min(point[0] for point in span_points)
    max_x = max(point[0] for point in span_points)
    min_y = min(point[1] for point in span_points)
    max_y = max(point[1] for point in span_points)
    span = max(max_x - min_x, max_y - min_y, 1e-6)
    cx = (min_x + max_x) / 2
    cy = (min_y + max_y) / 2
    image = Image.new("RGB", (size, size), (32, 34, 38))
    pixels = image.load()
    depth = [-1e9] * (size * size)
    light = vnorm((0.15, 0.75, 0.6))

    def project(point):
        return (
            (point[0] - cx) / span * (size * 0.84) + size / 2,
            size / 2 - (point[1] - cy) / span * (size * 0.84),
            point[2],
        )

    for mesh, material_name in model.prims:
        spec = model.materials[material_name]
        base = tuple(int(max(0, min(255, (channel ** (1 / 2.2)) * 255))) for channel in spec["color"][:3])
        texture = spec["texture"]
        tex_px = texture.load() if texture is not None else None
        tw, th = texture.size if texture is not None else (1, 1)
        glow = spec["emissive"][0] > 0.4
        for triangle in range(0, len(mesh.idx), 3):
            ids = mesh.idx[triangle : triangle + 3]
            projected = []
            for index in ids:
                sx, sy, z = project(mesh.p[index])
                projected.append((sx, sy, z, mesh.n[index], mesh.uv[index]))
            min_px = max(0, int(min(item[0] for item in projected)))
            max_px = min(size - 1, int(max(item[0] for item in projected)) + 1)
            min_py = max(0, int(min(item[1] for item in projected)))
            max_py = min(size - 1, int(max(item[1] for item in projected)) + 1)
            a, b, c = projected
            denominator = (b[1] - c[1]) * (a[0] - c[0]) + (c[0] - b[0]) * (a[1] - c[1])
            if abs(denominator) < 1e-6:
                continue
            for py in range(min_py, max_py + 1):
                for px in range(min_px, max_px + 1):
                    w0 = ((b[1] - c[1]) * (px - c[0]) + (c[0] - b[0]) * (py - c[1])) / denominator
                    w1 = ((c[1] - a[1]) * (px - c[0]) + (a[0] - c[0]) * (py - c[1])) / denominator
                    w2 = 1.0 - w0 - w1
                    if w0 < -0.002 or w1 < -0.002 or w2 < -0.002:
                        continue
                    z = w0 * a[2] + w1 * b[2] + w2 * c[2]
                    slot = py * size + px
                    if z < depth[slot]:
                        continue
                    depth[slot] = z
                    if tex_px is not None:
                        u = w0 * a[4][0] + w1 * b[4][0] + w2 * c[4][0]
                        v = w0 * a[4][1] + w1 * b[4][1] + w2 * c[4][1]
                        tx = int(min(max(u % 1.0, 0.0), 0.999) * (tw - 1))
                        ty = int(min(max(1.0 - (v % 1.0), 0.0), 0.999) * (th - 1))
                        rgb = tex_px[tx, ty]
                    else:
                        rgb = base
                    if glow:
                        rgb = (255, 214, 140)
                    else:
                        normal = vnorm(
                            (
                                w0 * a[3][0] + w1 * b[3][0] + w2 * c[3][0],
                                w0 * a[3][1] + w1 * b[3][1] + w2 * c[3][1],
                                w0 * a[3][2] + w1 * b[3][2] + w2 * c[3][2],
                            )
                        )
                        shade = 0.38 + 0.62 * max(0.0, vdot(normal, light))
                        rgb = tuple(int(min(255, channel * shade)) for channel in rgb)
                    pixels[px, py] = rgb
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path)


def main():
    builders = {
        "bauble_red.glb": build_bauble,
        "snowman.glb": build_snowman,
            "gift_red.glb": lambda: build_gift(
            "gift_red", srgb(168, 34, 40), srgb(214, 176, 90), 0.24, 0.20, 0.24, 0.95, 2
        ),
        "gift_gold.glb": lambda: build_gift(
            "gift_gold", srgb(196, 154, 64), srgb(168, 28, 40), 0.22, 0.18, 0.22, 0.85, 2
        ),
        "christmas_tree.glb": build_tree,
        "wreath.glb": build_wreath,
        "star.glb": build_star,
        "bells.glb": build_bells,
        "stocking.glb": build_stocking,
    }
    print(f"{'file':<22}{'tris':>8}{'width':>8}{'height':>8}{'depth':>8}")
    for filename, builder in builders.items():
        model = builder()
        stats = model.ground()
        _write(model, OUT / filename)
        preview(model, PREVIEW / f"handmade_{filename.replace('.glb', '')}.png")
        width, height, depth = stats["size"]
        print(f"{filename:<22}{stats['tris']:8d}{width:8.3f}{height:8.3f}{depth:8.3f}")


if __name__ == "__main__":
    main()
