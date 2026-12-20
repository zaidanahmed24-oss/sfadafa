package io.github.opponentindicator.render;

import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector4f;

/** Converts a point in the world to a point on the GUI. */
final class Projection {
	private static final float NEAR = 0.1f;

	private final Matrix4f viewProjection = new Matrix4f();
	private final Vector4f point = new Vector4f();
	private float focalLength;

	/** Results of the last successful {@link #project} call. */
	float x, y, pixelsPerBlock;

	void set(Matrix4fc view, Matrix4fc projection) {
		projection.mul(view, viewProjection);
		focalLength = Math.abs(projection.m11());
	}

	/** Coordinates are relative to the camera. Returns false if the point is behind the camera. */
	boolean project(double dx, double dy, double dz, int guiWidth, int guiHeight) {
		viewProjection.transform(point.set((float) dx, (float) dy, (float) dz, 1f));
		if (!(point.w > NEAR)) {
			return false;
		}
		x = (point.x / point.w * 0.5f + 0.5f) * guiWidth;
		y = (0.5f - point.y / point.w * 0.5f) * guiHeight;
		pixelsPerBlock = focalLength * guiHeight * 0.5f / point.w;
		return true;
	}
}
