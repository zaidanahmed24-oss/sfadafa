package io.github.opponentindicator.render;

/** Small calculations kept free of Minecraft classes. */
final class IndicatorMath {
	private IndicatorMath() {
	}

	/** Remaining share of a value from 0 to 1. Bad data from a server becomes 0 instead of a crash. */
	static float fraction(float value, float max) {
		if (!(max > 0) || !(value > 0)) {
			return 0f;
		}
		return Math.min(1f, value / max);
	}

	/** Green at 1, yellow at 0.5, red at 0, blended smoothly. */
	static int barColor(float fraction) {
		float f = Math.max(0f, Math.min(1f, fraction));
		int red, green, blue;
		if (f >= 0.5f) {
			float t = (f - 0.5f) * 2f;
			red = lerp(255, 76, t);
			green = lerp(214, 217, t);
			blue = lerp(51, 100, t);
		} else {
			float t = f * 2f;
			red = 255;
			green = lerp(59, 214, t);
			blue = lerp(48, 51, t);
		}
		return 0xFF000000 | red << 16 | green << 8 | blue;
	}

	private static int lerp(int from, int to, float t) {
		return Math.round(from + (to - from) * t);
	}
}
