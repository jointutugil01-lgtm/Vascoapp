#!/usr/bin/env python3
"""Junta os quadros PNG de uma pasta em um GIF. Uso: montar_gif.py PASTA SAIDA.gif"""
import sys
from pathlib import Path

from PIL import Image

quadros = [Image.open(arquivo).convert("RGB") for arquivo in sorted(Path(sys.argv[1]).glob("*.png"))]
if not quadros:
    sys.exit("Nenhum quadro encontrado")
quadros = [quadro.resize((quadro.width // 2, quadro.height // 2)).quantize(64) for quadro in quadros]
quadros[0].save(sys.argv[2], save_all=True, append_images=quadros[1:], duration=80, loop=0, optimize=True)
print(f"{len(quadros)} quadros, {Path(sys.argv[2]).stat().st_size // 1024} KB")
