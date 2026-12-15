from pathlib import Path

import numpy as np
import typer
from rich.console import Console
from rich.table import Table

from app import app
from config import GRID
from imaging import load_image, validate_pair

console = Console()


@app.command()
def inspect(
	first: Path = typer.Argument(..., exists=True, dir_okay=False),
	second: Path = typer.Argument(..., exists=True, dir_okay=False),
	cell: str = typer.Option("1,2", "--cell", "-c"),
	output: Path = typer.Option(Path("tint_analysis/inspect"), "--output", "-o")
):
	"""Inspect RGB tint transformation in a single atlas cell."""
	try:
		row, col = (int(value) - 1 for value in cell.split(","))
	except ValueError:
		raise typer.BadParameter("Cell must have format ROW,COL")

	if not (0 <= row < GRID and 0 <= col < GRID):
		raise typer.BadParameter(f"Cell must be between 1,1 and {GRID},{GRID}")

	img_a = load_image(first)
	img_b = load_image(second)
	validate_pair(img_a, img_b)

	h, w = img_a.shape[:2]
	x1, x2 = round(col * w / GRID), round((col + 1) * w / GRID)
	y1, y2 = round(row * h / GRID), round((row + 1) * h / GRID)
	a = img_a[y1:y2, x1:x2]
	b = img_b[y1:y2, x1:x2]

	visible_a = a[:, :, 3] > 0
	visible_b = b[:, :, 3] > 0
	common = visible_a & visible_b
	rgb_a = a[:, :, :3][common].astype(np.float64)
	rgb_b = b[:, :, :3][common].astype(np.float64)

	if len(rgb_a) == 0:
		raise typer.BadParameter("No common visible pixels")

	changed = np.any(rgb_a != rgb_b, axis=1)
	source, target = rgb_a[changed], rgb_b[changed]
	if len(source) == 0:
		console.print("[yellow]No RGB changes found.[/yellow]")
		raise typer.Exit()

	output.mkdir(parents=True, exist_ok=True)

	def metrics(prediction):
		error = target - prediction
		return np.mean(np.abs(error)), np.sqrt(np.mean(error ** 2))

	multiplier = np.sum(source * target, axis=0) / np.maximum(np.sum(source ** 2, axis=0), 1e-9)
	multiply_prediction = np.clip(source * multiplier, 0, 255)

	mean_a, mean_b = source.mean(axis=0), target.mean(axis=0)
	centered_a, centered_b = source - mean_a, target - mean_b
	denominator = np.sum(centered_a ** 2, axis=0)
	slope = np.divide(np.sum(centered_a * centered_b, axis=0), denominator, out=np.zeros(3), where=denominator > 1e-9)
	intercept = mean_b - slope * mean_a
	lerp_prediction = np.clip(source * slope + intercept, 0, 255)

	mae, rmse = metrics(multiply_prediction)
	console.print(f"Changed pixels: {len(source)}\nMultiply: {np.round(multiplier, 4)}\nMultiply MAE: {mae:.3f}\nMultiply RMSE: {rmse:.3f}")
	mae, rmse = metrics(lerp_prediction)
	console.print(f"\nLerp slope: {np.round(slope, 4)}\nLerp intercept: {np.round(intercept, 2)}\nLerp MAE: {mae:.3f}\nLerp RMSE: {rmse:.3f}")

	pairs = np.concatenate((rgb_a.astype(np.uint8), rgb_b.astype(np.uint8)), axis=1)
	unique, counts = np.unique(pairs, axis=0, return_counts=True)
	order = np.argsort(counts)[::-1]
	np.savetxt(output / "color_pairs.csv", np.column_stack((unique[order], counts[order])), delimiter=",", fmt="%d", header="A_R,A_G,A_B,B_R,B_G,B_B,count", comments="")

	table = Table(title=f"Tint inspection [{row + 1},{col + 1}]")
	table.add_column("Model")
	table.add_column("Parameters")
	table.add_column("MAE")
	table.add_column("RMSE")
	mae, rmse = metrics(multiply_prediction)
	table.add_row("Multiply", str(np.round(multiplier, 4)), f"{mae:.3f}", f"{rmse:.3f}")
	mae, rmse = metrics(lerp_prediction)
	table.add_row("Lerp / Overlay", f"Slope={np.round(slope, 4)}, B={np.round(intercept, 2)}", f"{mae:.3f}", f"{rmse:.3f}")
	console.print(table)
	console.print(f"\nCommon pixels: {len(rgb_a)}\nChanged RGB pixels: {len(source)}\nOnly A visible: {np.count_nonzero(visible_a & ~visible_b)}\nOnly B visible: {np.count_nonzero(visible_b & ~visible_a)}")

	colors = Table(title="Most frequent color pairs")
	colors.add_column("First RGB")
	colors.add_column("Second RGB")
	colors.add_column("Count")
	for index in order[:20]:
		values = unique[index]
		colors.add_row(str(tuple(values[:3])), str(tuple(values[3:])), str(counts[index]))
	console.print(colors)
	console.print(f"\n[green]CSV saved to:[/green] {(output / 'color_pairs.csv').resolve()}")
