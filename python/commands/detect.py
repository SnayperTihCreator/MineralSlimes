from pathlib import Path

import numpy as np
import typer
from PIL import Image
from rich.console import Console
from rich.table import Table

from analysis.colors import evaluate_models, group_colors
from app import app
from imaging import load_image, validate_pair

console = Console()


@app.command()
def detect(
	first: Path = typer.Argument(..., exists=True, dir_okay=False),
	second: Path = typer.Argument(..., exists=True, dir_okay=False),
	threshold: float = typer.Option(12.0, "--threshold", "-t"),
	output: Path = typer.Option(Path("tint_analysis/detect"), "--output", "-o")
):
	"""Analyze color, alpha and spatial changes across two atlases."""
	img_a = load_image(first)
	img_b = load_image(second)
	validate_pair(img_a, img_b)

	if threshold <= 0:
		raise typer.BadParameter("Threshold must be greater than zero")

	height, width = img_a.shape[:2]
	rgb_a = img_a[:, :, :3]
	rgb_b = img_b[:, :, :3]
	alpha_a = img_a[:, :, 3]
	alpha_b = img_b[:, :, 3]

	visible_a = alpha_a > 0
	visible_b = alpha_b > 0
	common = visible_a & visible_b
	only_a = visible_a & ~visible_b
	only_b = visible_b & ~visible_a
	alpha_changed = alpha_a != alpha_b
	rgb_changed = common & np.any(rgb_a != rgb_b, axis=2)

	changed_pixels = rgb_changed | alpha_changed
	y_coords, x_coords = np.where(changed_pixels)

	source = rgb_a[rgb_changed].astype(np.float64)
	target = rgb_b[rgb_changed].astype(np.float64)

	output.mkdir(parents=True, exist_ok=True)

	console.print("[bold]Atlas statistics[/bold]")
	console.print(
		f"Image size: {width}x{height}"
		f"\nCommon visible pixels: {np.count_nonzero(common)}"
		f"\nChanged RGB pixels: {np.count_nonzero(rgb_changed)}"
		f"\nUnchanged RGB pixels: {np.count_nonzero(common) - np.count_nonzero(rgb_changed)}"
		f"\nChanged alpha pixels: {np.count_nonzero(alpha_changed)}"
		f"\nOnly first visible: {np.count_nonzero(only_a)}"
		f"\nOnly second visible: {np.count_nonzero(only_b)}"
	)

	# Spatial masks
	rgb_mask = np.zeros((height, width), dtype=np.uint8)
	rgb_mask[rgb_changed] = 255
	Image.fromarray(rgb_mask).save(output / "rgb_changes.png")

	alpha_mask = np.abs(alpha_a.astype(np.int16) - alpha_b.astype(np.int16)).astype(np.uint8)
	Image.fromarray(alpha_mask).save(output / "alpha_difference.png")

	visibility_mask = np.zeros((height, width, 3), dtype=np.uint8)
	visibility_mask[only_a] = (255, 0, 255)
	visibility_mask[only_b] = (0, 255, 255)
	visibility_mask[common & alpha_changed] = (255, 255, 0)
	Image.fromarray(visibility_mask).save(output / "visibility_changes.png")

	# Coordinate and RGBA data for every changed pixel
	rows = []
	for y, x in zip(y_coords, x_coords):
		cell_col = min(int(x * 4 / width), 3) + 1
		cell_row = min(int(y * 4 / height), 3) + 1
		a = img_a[y, x]
		b = img_b[y, x]
		rows.append([
			x, y, cell_row, cell_col,
			*a.tolist(), *b.tolist(),
			* (b[:3].astype(np.int16) - a[:3].astype(np.int16)).tolist(),
			int(b[3]) - int(a[3]),
			int(rgb_changed[y, x]),
			int(alpha_changed[y, x])
		])

	if rows:
		np.savetxt(
			output / "changed_pixels.csv",
			np.asarray(rows, dtype=np.int32),
			delimiter=",",
			fmt="%d",
			header="x,y,cell_row,cell_col,A_R,A_G,A_B,A_A,B_R,B_G,B_B,B_A,DIFF_R,DIFF_G,DIFF_B,DIFF_A,rgb_changed,alpha_changed",
			comments=""
		)

	# Color groups and candidate transformation models
	if len(source):
		groups = group_colors(source, target, threshold)
		table = Table(title=f"Color groups (threshold={threshold})")
		table.add_column("Source RGB")
		table.add_column("Target RGB")
		table.add_column("Source deviation")
		table.add_column("Target deviation")
		table.add_column("Pixels")
		table.add_column("Unique colors")

		group_rows = []
		for group in groups:
			a = group["source"]
			b = group["target"]
			table.add_row(
				str(np.round(a, 2)),
				str(np.round(b, 2)),
				str(np.round(group["source_std"], 2)),
				str(np.round(group["target_std"], 2)),
				str(group["count"]),
				str(group["source_colors"])
			)
			group_rows.append([
				*a, *b, *group["source_std"], *group["target_std"],
				group["count"], group["source_colors"]
			])

		console.print(table)
		np.savetxt(
			output / "color_groups.csv",
			np.asarray(group_rows),
			delimiter=",",
			fmt="%.4f",
			header="A_R,A_G,A_B,B_R,B_G,B_B,A_STD_R,A_STD_G,A_STD_B,B_STD_R,B_STD_G,B_STD_B,count,unique_colors",
			comments=""
		)

		models = evaluate_models(source, target)
		model_table = Table(title="Transformation models")
		model_table.add_column("Model")
		model_table.add_column("Parameters")
		model_table.add_column("MAE")
		model_table.add_column("RMSE")
		model_table.add_column("Max error")
		for model in models:
			model_table.add_row(
				model["name"], model["parameters"],
				f"{model['mae']:.3f}", f"{model['rmse']:.3f}",
				f"{model['max_error']:.3f}"
			)
		console.print(model_table)
		np.savetxt(
			output / "models.csv",
			np.asarray([[m["mae"], m["rmse"], m["max_error"]] for m in models]),
			delimiter=",", fmt="%.6f",
			header="MAE,RMSE,MAX_ERROR", comments=""
		)

		swatches = []
		for group in groups:
			pair = np.zeros((64, 256, 3), dtype=np.uint8)
			pair[:, :128] = np.clip(group["source"], 0, 255).astype(np.uint8)
			pair[:, 128:] = np.clip(group["target"], 0, 255).astype(np.uint8)
			swatches.append(pair)
		Image.fromarray(np.concatenate(swatches, axis=0)).save(output / "color_mapping.png")
	else:
		console.print("[yellow]No RGB changes found.[/yellow]")

	# Unchanged RGB color pairs
	unchanged = common & ~rgb_changed
	if np.any(unchanged):
		pairs = np.concatenate((rgb_a[unchanged], rgb_b[unchanged]), axis=1)
		unique, counts = np.unique(pairs, axis=0, return_counts=True)
		order = np.argsort(counts)[::-1]
		np.savetxt(
			output / "unchanged_colors.csv",
			np.column_stack((unique[order], counts[order])),
			delimiter=",", fmt="%d",
			header="A_R,A_G,A_B,B_R,B_G,B_B,count", comments=""
		)

	console.print(f"\nChanged pixel coordinates saved: {len(rows)}")
	console.print(f"[green]Results saved to:[/green] {output.resolve()}")
