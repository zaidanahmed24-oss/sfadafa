package io.github.opponentindicator.render;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import org.joml.Matrix3x2fStack;

import java.util.ArrayList;
import java.util.List;

/** One indicator: an optional health bar on top, then a centered row of item icons with durability bars. */
public final class IndicatorPanel {
	private static final int PADDING = 4;
	private static final int ICON = 16, ICON_GAP = 3;
	private static final int DURABILITY_BAR_GAP = 1, DURABILITY_BAR_WIDTH = 14, DURABILITY_BAR_HEIGHT = 2;
	private static final int HEART = 9, HEART_GAP = 3, HEALTH_BAR_HEIGHT = 5;
	private static final int SECTION_GAP = 3;
	private static final int MIN_HEALTH_WIDTH = 64;

	private static final int BACKGROUND = 0x90101014;
	private static final int BAR_TRACK = 0xB0000000;
	private static final int ABSORPTION = 0xFFFFC83D;

	private static final Identifier HEART_CONTAINER = Identifier.ofVanilla("hud/heart/container");
	private static final Identifier HEART_FULL = Identifier.ofVanilla("hud/heart/full");
	private static final Identifier HEART_ABSORBING = Identifier.ofVanilla("hud/heart/absorbing_full");

	private final List<ItemStack> items;
	private final boolean showHealth;
	private final float health, maxHealth, absorption;
	private final boolean hasDurabilityBars;
	private final int itemsWidth, contentWidth, width, height;

	private IndicatorPanel(List<ItemStack> items, boolean showHealth, float health, float maxHealth, float absorption) {
		this.items = items;
		this.showHealth = showHealth;
		this.health = health;
		this.maxHealth = maxHealth;
		this.absorption = absorption;

		boolean bars = false;
		for (ItemStack stack : items) {
			bars |= stack.isDamageable();
		}
		hasDurabilityBars = bars;

		itemsWidth = items.isEmpty() ? 0 : items.size() * ICON + (items.size() - 1) * ICON_GAP;
		contentWidth = showHealth ? Math.max(itemsWidth, MIN_HEALTH_WIDTH) : itemsWidth;

		int content = 0;
		if (showHealth) {
			content += HEART;
		}
		if (!items.isEmpty()) {
			content += (showHealth ? SECTION_GAP : 0) + ICON
					+ (bars ? DURABILITY_BAR_GAP + DURABILITY_BAR_HEIGHT : 0);
		}
		width = contentWidth + PADDING * 2;
		height = content + PADDING * 2;
	}

	/** Empty slots are dropped so the row stays centered. Returns null if there is nothing to show. */
	public static IndicatorPanel create(List<ItemStack> armor, List<ItemStack> held, boolean showHealth,
			float health, float maxHealth, float absorption) {
		List<ItemStack> items = new ArrayList<>(6);
		addPresent(items, armor);
		addPresent(items, held);
		if (items.isEmpty() && !showHealth) {
			return null;
		}
		return new IndicatorPanel(items, showHealth, health, maxHealth, absorption);
	}

	private static void addPresent(List<ItemStack> target, List<ItemStack> source) {
		for (ItemStack stack : source) {
			if (stack != null && !stack.isEmpty()) {
				target.add(stack);
			}
		}
	}

	public int width() {
		return width;
	}

	public int height() {
		return height;
	}

	/** Draws the panel with the middle of its bottom edge at the given GUI position. */
	public void draw(DrawContext context, TextRenderer textRenderer, float centerX, float bottomY, float scale) {
		Matrix3x2fStack matrices = context.getMatrices();
		matrices.pushMatrix();
		matrices.translate(centerX, bottomY);
		matrices.scale(scale, scale);
		matrices.translate(-width / 2f, -height);

		drawRoundedRect(context, width, height, BACKGROUND);

		int y = PADDING;
		if (showHealth) {
			drawHealth(context, PADDING, y);
			y += HEART + SECTION_GAP;
		}

		// A half-pixel offset is possible here, so shift the matrix instead of rounding.
		matrices.translate(PADDING + (contentWidth - itemsWidth) / 2f, y);
		for (int i = 0; i < items.size(); i++) {
			drawItem(context, textRenderer, items.get(i), i * (ICON + ICON_GAP));
		}
		matrices.popMatrix();
	}

	private void drawItem(DrawContext context, TextRenderer textRenderer, ItemStack stack, int x) {
		context.drawItem(stack, x, 0);
		if (stack.getCount() > 1) {
			String count = Integer.toString(stack.getCount());
			context.drawText(textRenderer, count, x + ICON + 1 - textRenderer.getWidth(count), ICON - 8, 0xFFFFFFFF, true);
		}
		// False for unbreakable items and for items without durability, which show only their icon.
		if (hasDurabilityBars && stack.isDamageable()) {
			int max = stack.getMaxDamage();
			float remaining = IndicatorMath.fraction(max - stack.getDamage(), max);
			int barX = x + (ICON - DURABILITY_BAR_WIDTH) / 2;
			int barY = ICON + DURABILITY_BAR_GAP;
			context.fill(barX, barY, barX + DURABILITY_BAR_WIDTH, barY + DURABILITY_BAR_HEIGHT, BAR_TRACK);
			fillExact(context, barX, barY, remaining * DURABILITY_BAR_WIDTH, DURABILITY_BAR_HEIGHT,
					IndicatorMath.barColor(remaining));
		}
	}

	private void drawHealth(DrawContext context, int x, int y) {
		drawHeart(context, HEART_FULL, x, y);
		int barX = x + HEART + HEART_GAP;
		int barWidth = contentWidth - HEART - HEART_GAP;
		boolean absorbing = absorption > 0;
		if (absorbing) {
			barWidth -= HEART + HEART_GAP;
			drawHeart(context, HEART_ABSORBING, barX + barWidth + HEART_GAP, y);
		}

		int barY = y + (HEART - HEALTH_BAR_HEIGHT) / 2;
		context.fill(barX, barY, barX + barWidth, barY + HEALTH_BAR_HEIGHT, BAR_TRACK);

		// Absorption extends the bar, so both parts share one scale and never overflow.
		float extra = absorbing ? absorption : 0f;
		float total = Math.max(maxHealth, health) + extra;
		float healthWidth = IndicatorMath.fraction(health, total) * barWidth;
		float extraWidth = IndicatorMath.fraction(extra, total) * barWidth;
		fillExact(context, barX, barY, healthWidth, HEALTH_BAR_HEIGHT,
				IndicatorMath.barColor(IndicatorMath.fraction(health, maxHealth)));
		fillExact(context, barX + healthWidth, barY, extraWidth, HEALTH_BAR_HEIGHT, ABSORPTION);
	}

	private static void drawHeart(DrawContext context, Identifier sprite, int x, int y) {
		context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, HEART_CONTAINER, x, y, HEART, HEART);
		context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, sprite, x, y, HEART, HEART);
	}

	/** fill() only takes whole pixels, so scale a 1x1 square to get the exact length. */
	private static void fillExact(DrawContext context, float x, float y, float width, float height, int color) {
		if (!(width > 0)) {
			return;
		}
		Matrix3x2fStack matrices = context.getMatrices();
		matrices.pushMatrix();
		matrices.translate(x, y);
		matrices.scale(width, height);
		context.fill(0, 0, 1, 1, color);
		matrices.popMatrix();
	}

	/** Strips that never overlap, so the transparency stays even. */
	private static void drawRoundedRect(DrawContext context, int width, int height, int color) {
		context.fill(2, 0, width - 2, 1, color);
		context.fill(1, 1, width - 1, 2, color);
		context.fill(0, 2, width, height - 2, color);
		context.fill(1, height - 2, width - 1, height - 1, color);
		context.fill(2, height - 1, width - 2, height, color);
	}
}
