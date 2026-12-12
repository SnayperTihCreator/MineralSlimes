from pathlib import Path

import cv2
import numpy as np
import typer
from PIL import Image

from config import GRID, SIZE


def load_image(path: Path) -> np.ndarray:
	if not path.is_file():
		raise typer.BadParameter(f"File not found: {path}")

	try:
		return np.array(Image.open(path).convert("RGBA"))
	except Exception as error:
		raise typer.BadParameter(f"Cannot load {path}: {error}")


def extract_cells(image: np.ndarray) -> list[np.ndarray]:
	h, w = image.shape[:2]
	cells = []

	for row in range(GRID):
		for col in range(GRID):
			x1 = round(col * w / GRID)
			x2 = round((col + 1) * w / GRID)
			y1 = round(row * h / GRID)
			y2 = round((row + 1) * h / GRID)

			cell = image[y1:y2, x1:x2]
			cell = cv2.resize(cell, (SIZE, SIZE), interpolation=cv2.INTER_NEAREST)
			cells.append(cell)

	return cells


def validate_pair(first: np.ndarray, second: np.ndarray) -> None:
	if first.shape != second.shape:
		raise typer.BadParameter(
			f"Image dimensions differ: {first.shape} vs {second.shape}"
		)
