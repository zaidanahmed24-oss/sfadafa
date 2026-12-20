package io.github.opponentindicator.render;

import io.github.opponentindicator.config.IndicatorConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.scoreboard.ScoreboardDisplaySlot;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.joml.Matrix4fc;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Draws the indicators on the HUD at the spot above each opponent's head. Drawing in 2D keeps the
 * icons flat and facing the camera, and avoids depth and shader problems.
 */
public final class IndicatorHud {
	/** Panel pixels to blocks, chosen so a full row is about two blocks wide. */
	private static final float BLOCKS_PER_PIXEL = 0.0175f;
	private static final float MIN_AUTO_SCALE = 0.5f, MAX_AUTO_SCALE = 1.5f;
	/** Top of the vanilla name tag above the player's head, plus a small gap. */
	private static final double ABOVE_NAME_TAG = 0.65;
	/** Extra height when the server shows a score below names, which pushes the name tag up. */
	private static final double BELOW_NAME_SCORE = 0.26;

	private static final Projection PROJECTION = new Projection();
	private static Vec3d cameraPos;

	private IndicatorHud() {
	}

	private record Target(IndicatorPanel panel, float x, float y, float scale, double distance) {
	}

	/** Called at the start of each world frame, shortly before the HUD is drawn. */
	public static void captureFrame(Vec3d camera, Matrix4fc view, Matrix4fc projection) {
		cameraPos = camera;
		PROJECTION.set(view, projection);
	}

	public static void render(DrawContext context, RenderTickCounter tickCounter) {
		// Use each captured frame once, so old camera data is never reused after leaving a world.
		Vec3d camera = cameraPos;
		cameraPos = null;

		MinecraftClient client = MinecraftClient.getInstance();
		IndicatorConfig config = IndicatorConfig.get();
		ClientWorld world = client.world;
		Entity viewer = client.getCameraEntity();
		if (!config.enabled || camera == null || world == null || viewer == null || client.player == null
				|| client.options.hudHidden) {
			return;
		}

		float tickProgress = tickCounter.getTickProgress(false);
		double maxDistanceSquared = config.maxDistance * config.maxDistance;
		boolean scoreBelowName = world.getScoreboard().getObjectiveForSlot(ScoreboardDisplaySlot.BELOW_NAME) != null;
		double lift = ABOVE_NAME_TAG + (scoreBelowName ? BELOW_NAME_SCORE : 0) + config.heightOffset;

		List<Target> targets = new ArrayList<>();
		for (PlayerEntity player : world.getPlayers()) {
			// Cheapest checks first. The raycast only runs for players who are close and on screen.
			if (player == client.player || player == viewer || player.isSpectator() || player.isInvisible()
					|| !player.isAlive()) {
				continue;
			}
			Vec3d feet = player.getLerpedPos(tickProgress);
			double distance = feet.squaredDistanceTo(camera);
			if (distance > maxDistanceSquared) {
				continue;
			}
			if (!PROJECTION.project(feet.x - camera.x, feet.y + player.getHeight() + lift - camera.y, feet.z - camera.z,
					context.getScaledWindowWidth(), context.getScaledWindowHeight())) {
				continue;
			}
			float x = PROJECTION.x;
			float y = PROJECTION.y;
			float autoScale = Math.max(MIN_AUTO_SCALE,
					Math.min(MAX_AUTO_SCALE, PROJECTION.pixelsPerBlock * BLOCKS_PER_PIXEL));
			float scale = autoScale * (float) config.scale;

			IndicatorPanel panel = createPanel(player, config);
			if (panel == null || isOffScreen(context, panel, x, y, scale)
					|| !canSee(world, viewer, camera, player.getCameraPosVec(tickProgress))) {
				continue;
			}
			targets.add(new Target(panel, x, y, scale, distance));
		}

		// Farthest first, so closer opponents are drawn on top.
		targets.sort(Comparator.comparingDouble(Target::distance).reversed());
		for (Target target : targets) {
			target.panel.draw(context, client.textRenderer, target.x, target.y, target.scale);
		}
	}

	private static IndicatorPanel createPanel(PlayerEntity player, IndicatorConfig config) {
		List<ItemStack> armor = config.showArmor
				? List.of(player.getEquippedStack(EquipmentSlot.HEAD), player.getEquippedStack(EquipmentSlot.CHEST),
						player.getEquippedStack(EquipmentSlot.LEGS), player.getEquippedStack(EquipmentSlot.FEET))
				: List.of();
		List<ItemStack> held = config.showHeldItems
				? List.of(player.getEquippedStack(EquipmentSlot.MAINHAND), player.getEquippedStack(EquipmentSlot.OFFHAND))
				: List.of();
		return IndicatorPanel.create(armor, held, config.showHealth,
				player.getHealth(), player.getMaxHealth(), player.getAbsorptionAmount());
	}

	private static boolean isOffScreen(DrawContext context, IndicatorPanel panel, float x, float y, float scale) {
		float halfWidth = panel.width() * scale / 2f;
		return x + halfWidth < 0 || x - halfWidth > context.getScaledWindowWidth()
				|| y < 0 || y - panel.height() * scale > context.getScaledWindowHeight();
	}

	/** True if no block hides the opponent's eyes. See-through blocks such as glass don't count. */
	private static boolean canSee(ClientWorld world, Entity viewer, Vec3d camera, Vec3d eyes) {
		RaycastContext ray = new RaycastContext(camera, eyes, RaycastContext.ShapeType.VISUAL,
				RaycastContext.FluidHandling.NONE, viewer);
		return world.raycast(ray).getType() == HitResult.Type.MISS;
	}
}
