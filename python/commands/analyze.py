from pathlib import Path

import numpy as np
import typer
from PIL import Image
from rich.console import Console
from rich.table import Table

from app import app
from config import GRID
from imaging import extract_cells, load_image, validate_pair

console = Console()


@app.command()
def analyze(
	first: Path = typer.Argument(..., exists=True, dir_okay=False),
	second: Path = typer.Argument(..., exists=True, dir_okay=False),
	output: Path = typer.Option(Path("tint_analysis"), "--output", "-o")
):
	"""Compare two slime face texture atlases."""
	img_a = load_image(first)
	img_b = load_image(second)
	validate_pair(img_a, img_b)

	cells_a = extract_cells(img_a)
	cells_b = extract_cells(img_b)
	output.mkdir(parents=True, exist_ok=True)

	table = Table(title="Tint analysis")
	table.add_column("Cell")
	table.add_column("Mean difference")
	table.add_column("Max difference")
	table.add_column("Alpha changes")

	for index, (a, b) in enumerate(zip(cells_a, cells_b)):
		row, col = divmod(index, GRID)
		visible_a = a[:, :, 3] > 0
		visible_b = b[:, :, 3] > 0
		common = visible_a & visible_b
		changed = visible_a ^ visible_b
		rgb_diff = np.abs(a[:, :, :3].astype(np.int16) - b[:, :, :3].astype(np.int16))

		if common.any():
			color_diff = rgb_diff[common]
			mean_diff = color_diff.mean()
			max_diff = color_diff.max()
		else:
			mean_diff = 0
			max_diff = 0

		heatmap = np.zeros((*a.shape[:2], 3), dtype=np.uint8)
		heatmap[common] = np.clip(rgb_diff[common].mean(axis=1)[:, None] * 4, 0, 255).astype(np.uint8)
		heatmap[changed] = (255, 0, 255)
		comparison = np.concatenate((a, b, np.dstack((heatmap, np.full(heatmap.shape[:2], 255, dtype=np.uint8)))), axis=1)
		Image.fromarray(comparison).save(output / f"cell_{index:02}.png")
		table.add_row(f"[{row + 1}, {col + 1}]", f"{mean_diff:.3f}", str(max_diff), str(np.count_nonzero(changed)))

	console.print(table)
	console.print(f"[green]Results saved to:[/green] {output.resolve()}")
