package io.github.opponentindicator.config;

import io.github.opponentindicator.render.IndicatorPanel;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.CyclingButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;

public final class IndicatorConfigScreen extends Screen {
	private static final int COLUMN = 150, GAP = 8, ROW = 24, BUTTON_HEIGHT = 20;
	private static final int TOP = 30;

	private final Screen parent;
	private List<ItemStack> previewArmor = List.of();
	private List<ItemStack> previewHeld = List.of();

	public IndicatorConfigScreen(Screen parent) {
		super(Text.translatable("opponentindicator.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		IndicatorConfig config = IndicatorConfig.get();
		int left = width / 2 - COLUMN - GAP / 2;
		int right = width / 2 + GAP / 2;

		toggle("enabled", left, 0, COLUMN * 2 + GAP, config.enabled, v -> config.enabled = v);
		toggle("armor", left, 1, COLUMN, config.showArmor, v -> config.showArmor = v);
		toggle("held", right, 1, COLUMN, config.showHeldItems, v -> config.showHeldItems = v);
		toggle("health", left, 2, COLUMN, config.showHealth, v -> config.showHealth = v);

		addDrawableChild(new ValueSlider(right, rowY(2), IndicatorConfig.MIN_SCALE, IndicatorConfig.MAX_SCALE, 0.05,
				config.scale, v -> config.scale = v,
				v -> Text.translatable("opponentindicator.scale", Math.round(v * 100))));
		addDrawableChild(new ValueSlider(left, rowY(3), IndicatorConfig.MIN_HEIGHT, IndicatorConfig.MAX_HEIGHT, 0.05,
				config.heightOffset, v -> config.heightOffset = v,
				v -> Text.translatable("opponentindicator.height", String.format(Locale.ROOT, "%.2f", v))));
		addDrawableChild(new ValueSlider(right, rowY(3), IndicatorConfig.MIN_DISTANCE, IndicatorConfig.MAX_DISTANCE, 1,
				config.maxDistance, v -> config.maxDistance = v,
				v -> Text.translatable("opponentindicator.distance", Math.round(v))));

		addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"), button -> close())
				.dimensions(width / 2 - 100, height - 26, 200, BUTTON_HEIGHT)
				.build());

		previewArmor = List.of(
				worn(new ItemStack(Items.DIAMOND_HELMET), 0.95),
				worn(new ItemStack(Items.DIAMOND_CHESTPLATE), 0.65),
				worn(new ItemStack(Items.DIAMOND_LEGGINGS), 0.4),
				worn(new ItemStack(Items.DIAMOND_BOOTS), 0.12));
		previewHeld = List.of(worn(new ItemStack(Items.DIAMOND_SWORD), 0.8), new ItemStack(Items.GOLDEN_APPLE, 12));
	}

	private static int rowY(int row) {
		return TOP + row * ROW;
	}

	private static ItemStack worn(ItemStack stack, double remaining) {
		stack.setDamage((int) Math.round(stack.getMaxDamage() * (1 - remaining)));
		return stack;
	}

	private void toggle(String key, int x, int row, int width, boolean value, Consumer<Boolean> setter) {
		CyclingButtonWidget<Boolean> button = CyclingButtonWidget.onOffBuilder(value)
				.build(x, rowY(row), width, BUTTON_HEIGHT, Text.translatable("opponentindicator." + key),
						(widget, newValue) -> setter.accept(newValue));
		button.setTooltip(Tooltip.of(Text.translatable("opponentindicator." + key + ".tooltip")));
		addDrawableChild(button);
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
		super.render(context, mouseX, mouseY, deltaTicks);
		context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 12, 0xFFFFFFFF);
		renderPreview(context);
	}

	private void renderPreview(DrawContext context) {
		IndicatorConfig config = IndicatorConfig.get();
		int top = rowY(4) + 2;
		int bottom = height - 32;
		IndicatorPanel panel = config.enabled
				? IndicatorPanel.create(config.showArmor ? previewArmor : List.of(),
						config.showHeldItems ? previewHeld : List.of(), config.showHealth, 15, 20, 4)
				: null;
		if (panel == null) {
			context.drawCenteredTextWithShadow(textRenderer, Text.translatable("opponentindicator.preview.empty"),
					width / 2, (top + bottom) / 2 - 4, 0xFFA0A0A0);
			return;
		}
		// Shrink only if the window is too small to fit the chosen scale.
		float fit = Math.min((float) (bottom - top) / panel.height(), (float) (width - 20) / panel.width());
		float scale = Math.min((float) config.scale, fit);
		if (scale > 0) {
			panel.draw(context, textRenderer, width / 2f, (top + bottom) / 2f + panel.height() * scale / 2f, scale);
		}
	}

	@Override
	public void removed() {
		IndicatorConfig.save();
	}

	@Override
	public void close() {
		client.setScreen(parent);
	}

	private static final class ValueSlider extends SliderWidget {
		private final double min, max, step;
		private final DoubleConsumer setter;
		private final DoubleFunction<Text> label;

		ValueSlider(int x, int y, double min, double max, double step, double current,
				DoubleConsumer setter, DoubleFunction<Text> label) {
			super(x, y, COLUMN, BUTTON_HEIGHT, Text.empty(), (current - min) / (max - min));
			this.min = min;
			this.max = max;
			this.step = step;
			this.setter = setter;
			this.label = label;
			updateMessage();
		}

		private double actualValue() {
			double stepped = Math.round((min + value * (max - min)) / step) * step;
			// Adding 0.0 turns -0.0 into 0.0 so the label never reads "-0.00".
			return Math.max(min, Math.min(max, stepped)) + 0.0;
		}

		@Override
		protected void updateMessage() {
			setMessage(label.apply(actualValue()));
		}

		@Override
		protected void applyValue() {
			setter.accept(actualValue());
		}
	}
}
