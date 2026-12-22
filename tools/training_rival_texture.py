"""Gera a textura do Rival de Treinamento (formato de skin 64x64). Uso: python3 tools/training_rival_texture.py

Desenho próprio, feito só por código; precisa de Pillow. A semente fixa mantém o resultado igual a cada execução.
"""
import random
from pathlib import Path

from PIL import Image

OUTPUT = Path(__file__).parents[1] / "src/main/resources/assets/modminecraft/textures/entity/training_rival.png"

HAIR, SKIN = (226, 228, 238), (216, 160, 122)
GI, PANTS, TRIM = (38, 100, 110), (27, 66, 80), (236, 152, 44)
WRAP, SASH, BOOT = (232, 226, 210), (242, 242, 236), (46, 41, 50)

random.seed(17)
image = Image.new("RGBA", (64, 64), (0, 0, 0, 0))


def shade(color, factor):
    return tuple(max(0, min(255, round(c * factor))) for c in color)


def put(x, y, color, factor=1.0, noise=0.03):
    image.putpixel((x, y), (*shade(color, factor + random.uniform(-noise, noise)), 255))


def fill(x, y, w, h, color, factor=1.0, noise=0.03):
    for j in range(h):
        for i in range(w):
            put(x + i, y + j, color, factor, noise)


def limb(x, y, rows):
    """Quatro lados de um braço ou perna 4x12x4. As quinas mais escuras separam os membros à distância."""
    for j, color in enumerate(rows):
        for i in range(16):
            edge = 0.88 if i % 4 in (0, 3) else 1.05
            put(x + i, y + 4 + j, color, edge - 0.012 * j)


def hair(x, y, w, h, factor=1.0):
    """Mechas verticais de larguras diferentes."""
    tone = 1.0
    for i in range(w):
        if i % 3 != 1:
            tone = random.choice((0.82, 0.92, 1.0, 1.06))
        for j in range(h):
            put(x + i, y + j, HAIR, factor * tone * (1.04 - 0.02 * j), 0.015)


def head():
    hair(8, 0, 8, 8)
    fill(16, 0, 8, 8, SKIN, 0.8)
    for x in (0, 8, 16):
        fill(x, 8, 8, 8, SKIN)
    hair(24, 8, 8, 7)
    fill(24, 15, 8, 1, SKIN, 0.85)
    # Têmporas e costeletas
    hair(0, 8, 8, 2)
    hair(3, 10, 5, 3)
    hair(16, 8, 8, 2)
    hair(16, 10, 5, 3)
    hair(8, 8, 8, 1)
    # Faixa na testa, com o nó atrás: mostra de longe para que lado ele olha
    fill(0, 9, 32, 1, TRIM)
    fill(0, 10, 32, 1, TRIM, 0.82)
    fill(27, 9, 2, 3, TRIM, 0.7)
    # Rosto
    for x in (9, 10, 13, 14):
        put(x, 11, (92, 92, 108))
    for x, color in ((9, (250, 250, 250)), (10, (24, 92, 104)), (13, (24, 92, 104)), (14, (250, 250, 250))):
        put(x, 12, color, 1, 0)
    fill(11, 13, 2, 1, SKIN, 0.86)
    fill(11, 14, 2, 1, (158, 96, 82))
    fill(8, 15, 8, 1, SKIN, 0.9)


def hat():
    """Mechas soltas e pontas da faixa, na camada externa."""
    hair(40, 0, 8, 8, 1.04)
    for start, lengths in ((32, (1, 2, 1, 3, 2, 4, 3, 5)), (40, (3, 1, 2, 1, 0, 1, 3, 2)),
                           (48, (5, 3, 4, 2, 3, 1, 2, 1)), (56, (5, 6, 4, 0, 0, 5, 6, 4))):
        for i, length in enumerate(lengths):
            if length:
                hair(start + i, 8, 1, length, 1.04)
    fill(59, 10, 1, 5, TRIM, 0.95)
    fill(60, 10, 1, 4, TRIM, 0.8)


def body():
    fill(20, 16, 8, 4, GI)
    fill(28, 16, 8, 4, PANTS, 0.8)
    for j in range(12):
        for i in range(24):
            fold = 0.9 if (i * 5 + j * 2) % 11 == 0 else 1.0
            put(16 + i, 20 + j, GI if j < 9 else PANTS, fold * (1.08 - 0.02 * j))
    # Gola em V sobre camiseta escura
    for j in range(5):
        for i in range(8):
            if j <= i <= 7 - j:
                border = i in (j, 7 - j)
                put(20 + i, 20 + j, TRIM if border else SKIN if j < 2 else BOOT)
    fill(16, 28, 24, 1, SASH)
    fill(16, 29, 24, 1, SASH, 0.86)
    fill(25, 30, 1, 2, SASH)
    fill(26, 30, 1, 1, SASH, 0.86)
    # Emblema das costas: losango próprio
    for j, half in enumerate((1, 2, 3, 3, 2, 1)):
        for i in range(4 - half, 4 + half):
            put(32 + i, 21 + j, TRIM, 1.0 if i < 4 else 0.86)
    fill(35, 23, 2, 2, GI, 0.8)


def arms():
    rows = [GI] * 3 + [TRIM] + [SKIN] * 2 + [WRAP] * 4 + [TRIM] * 2
    for x, y in ((40, 16), (32, 48)):
        fill(x + 4, y, 4, 4, GI)
        fill(x + 8, y, 4, 4, TRIM, 0.85)
        limb(x, y, rows)
        # Voltas da bandagem
        for i in range(16):
            put(x + i, y + 4 + 6 + (i % 4) // 2, WRAP, 0.8)
            put(x + i, y + 4 + 8 + (i % 4) // 2, WRAP, 0.8)


def legs():
    rows = [PANTS] * 8 + [TRIM] + [BOOT] * 3
    for x, y in ((0, 16), (16, 48)):
        fill(x + 4, y, 4, 4, PANTS)
        fill(x + 8, y, 4, 4, BOOT, 0.8)
        limb(x, y, rows)
        # Biqueira
        fill(x + 4, y + 15, 4, 1, BOOT, 1.5)


head()
hat()
body()
arms()
legs()
image.save(OUTPUT)
