import numpy as np
from sklearn.cluster import DBSCAN


def group_colors(
	source: np.ndarray,
	target: np.ndarray,
	threshold: float = 12.0
) -> list[dict]:
	unique, inverse, counts = np.unique(
		source.astype(np.uint8),
		axis=0,
		return_inverse=True,
		return_counts=True
	)

	labels = DBSCAN(
		eps=threshold,
		min_samples=1,
		metric="euclidean"
	).fit_predict(unique, sample_weight=counts)

	groups = []

	for label in np.unique(labels):
		color_indices = np.flatnonzero(labels == label)
		pixel_mask = np.isin(inverse, color_indices)

		group_source = source[pixel_mask]
		group_target = target[pixel_mask]

		groups.append({
			"source": group_source.mean(axis=0),
			"target": group_target.mean(axis=0),
			"source_std": group_source.std(axis=0),
			"target_std": group_target.std(axis=0),
			"count": len(group_source),
			"source_colors": len(color_indices)
		})

	return sorted(groups, key=lambda group: group["count"], reverse=True)


def evaluate_models(source: np.ndarray, target: np.ndarray) -> list[dict]:
	models = []

	def add_model(name: str, prediction: np.ndarray, parameters: str):
		error = target - prediction

		models.append({
			"name": name,
			"parameters": parameters,
			"mae": np.mean(np.abs(error)),
			"rmse": np.sqrt(np.mean(error ** 2)),
			"max_error": np.max(np.abs(error))
		})

	multiplier = np.divide(
		np.sum(source * target, axis=0),
		np.sum(source ** 2, axis=0),
		out=np.zeros(3),
		where=np.sum(source ** 2, axis=0) > 1e-9
	)
	add_model("Multiply", np.clip(source * multiplier, 0, 255), f"M={np.round(multiplier, 4)}")

	offset = np.mean(target - source, axis=0)
	add_model("Add", np.clip(source + offset, 0, 255), f"C={np.round(offset, 2)}")

	mean_a = source.mean(axis=0)
	mean_b = target.mean(axis=0)
	centered_a = source - mean_a
	centered_b = target - mean_b
	denominator = np.sum(centered_a ** 2)
	slope = np.sum(centered_a * centered_b) / denominator if denominator > 1e-9 else 0.0
	intercept = mean_b - slope * mean_a
	tint = intercept / (1.0 - slope) if abs(1.0 - slope) > 1e-9 else np.full(3, np.nan)
	prediction = np.clip(source * slope + intercept, 0, 255)
	add_model("Lerp", prediction, f"T={1 - slope:.4f}, C={np.round(tint, 2)}")

	slope_rgb = np.divide(
		np.sum(centered_a * centered_b, axis=0),
		np.sum(centered_a ** 2, axis=0),
		out=np.zeros(3),
		where=np.sum(centered_a ** 2, axis=0) > 1e-9
	)
	offset_rgb = mean_b - slope_rgb * mean_a
	prediction = np.clip(source * slope_rgb + offset_rgb, 0, 255)
	add_model("Affine", prediction, f"M={np.round(slope_rgb, 4)}, C={np.round(offset_rgb, 2)}")

	return sorted(models, key=lambda model: model["rmse"])
