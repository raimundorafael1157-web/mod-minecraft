"""Gera os 5 quadros do clarão de impacto (32x32). Uso: python3 tools/impact_texture.py

Desenho próprio, feito só por código; precisa de Pillow. Um quadro por tick: núcleo claro, raios e anel que se abre.
"""
import math
import random
from pathlib import Path

from PIL import Image

OUTPUT = Path(__file__).parents[1] / "src/main/resources/assets/modminecraft/textures/particle"
SIZE = 32
WHITE, YELLOW, ORANGE, RED = (255, 250, 226), (255, 214, 92), (246, 142, 34), (196, 74, 28)

# núcleo, início e fim dos raios, raio e espessura do anel, opacidade
FRAMES = [
    (3.5, 3, 11, 0, 0, 255),
    (2.5, 4, 14, 6, 1.6, 245),
    (0, 7, 15.5, 9.5, 1.3, 220),
    (0, 10, 15.5, 12.5, 1.1, 170),
    (0, 13, 15.5, 14.5, 0.9, 100),
]

random.seed(5)
RAYS = [(i * math.tau / 11 + random.uniform(-0.18, 0.18), random.uniform(0.65, 1.0)) for i in range(11)]


def pixel(x, y, core, start, end, ring, thickness, alpha):
    dx, dy = x - SIZE / 2 + 0.5, y - SIZE / 2 + 0.5
    distance, angle = math.hypot(dx, dy), math.atan2(dy, dx)
    if distance <= core:
        return (*(WHITE if distance < core * 0.7 else YELLOW), alpha)
    for direction, length in RAYS:
        away = abs((angle - direction + math.pi) % math.tau - math.pi) * distance
        reach = start + (end - start) * length
        # Raio afina até a ponta
        if start <= distance <= reach and away < 0.4 + 1.1 * (reach - distance) / (end - start):
            return (*(YELLOW if distance < start + 3 else ORANGE), alpha)
    if ring and abs(distance - ring) < thickness / 2:
        return (*(ORANGE if ring < 12 else RED), alpha)
    return 0, 0, 0, 0


OUTPUT.mkdir(parents=True, exist_ok=True)
for number, frame in enumerate(FRAMES):
    image = Image.new("RGBA", (SIZE, SIZE))
    for y in range(SIZE):
        for x in range(SIZE):
            image.putpixel((x, y), pixel(x, y, *frame))
    image.save(OUTPUT / f"impact_{number}.png")
