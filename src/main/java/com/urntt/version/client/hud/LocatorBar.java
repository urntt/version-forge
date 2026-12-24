package com.urntt.version.client.hud;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.screen.Sprites;
import com.urntt.version.gamerule.NewerGameRule;
import com.urntt.version.locator.Waypoint;
import com.urntt.version.mixin.client.camera.FovInvoker;
import com.urntt.version.network.LocatorPayload;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiEnchantment;
import net.minecraft.client.gui.GuiRepair;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

/**
 * {@link NewerGameRule#LOCATOR_BAR}: the bar of 26.4.1 ({@code contextualbar.LocatorBar}) in the place of the experience,
 * with a dot in the direction of every other player the server tells of.
 */
public final class LocatorBar {
	private static final int WIDTH = 182;
	private static final int HEIGHT = 5;
	/** How far the bar's upper edge is from the bottom of the screen. */
	private static final int RISE = 29;
	private static final String BACKGROUND = "hud/locator_bar_background";
	private static final int BACKGROUND_WIDTH = 12;
	private static final int BACKGROUND_EDGE = 5;

	private static final int DOT_SIZE = 9;
	private static final int DOT_RISE = 2;
	/** The angle to either side that the bar shows, in degrees. */
	private static final double SEEN_ANGLE = 60.0;
	private static final double DOT_WAY = 173.0;
	private static final int NEAR = 128;
	private static final int FAR = 332;
	/** The first is for near players, the last for far ones, and the others for those between them. */
	private static final int LAST_DOT = 3;
	private static final float BRIGHTNESS = 0.9F;

	private static final int ARROW_WIDTH = 7;
	private static final int ARROW_HEIGHT = 5;
	private static final int ARROW_DISTANCE = 6;
	/** The arrows' second picture follows their first one after 10 of 14 ticks. */
	private static final int ARROW_TICKS = 14;
	private static final int FIRST_ARROW_TICKS = 10;

	/** How far someone can have moved since the server told where they are. */
	private static final int MOST_BLOCKS_AWAY = 3;
	/** How long new experience is shown instead, in ticks. */
	private static final int EXPERIENCE_TICKS = 100;
	private static final int LEVEL_COLOR = 0x80FF20;
	private static final int LEVEL_RISE = 35;

	private final Minecraft minecraft = Minecraft.getMinecraft();
	private final Map<UUID, Waypoint> waypoints = new HashMap<>();
	private boolean wasUsed;

	private EntityPlayerSP player;
	private float experience;
	private boolean knowsExperience;
	/** When the player got experience or started to spend it, in the ticks of their life. */
	private int experienceTick;
	private GuiScreen screen;
	private int ticks;

	public void onTold(final LocatorPayload payload) {
		for (Waypoint waypoint : payload.waypoints()) {
			if (waypoint.kind() == Waypoint.Kind.NONE) {
				this.waypoints.remove(waypoint.id());
			} else {
				this.waypoints.put(waypoint.id(), waypoint);
				this.wasUsed = true;
			}
		}
	}

	/** Forgets what the last server told. */
	public void reset() {
		this.waypoints.clear();
	}

	/** Whether a server has told of other players since the game started. */
	public boolean wasUsed() {
		return this.wasUsed;
	}

	/** Called in every tick. */
	public void tick() {
		this.ticks++;
		EntityPlayerSP current = this.minecraft.thePlayer;
		if (current == null) {
			return;
		}
		if (current != this.player) {
			this.player = current;
			this.experience = 0.0F;
			this.knowsExperience = false;
			this.experienceTick = -EXPERIENCE_TICKS;
		}
		if (current.experience != this.experience) {
			this.experience = current.experience;
			// The first is what the player had before.
			this.experienceTick = this.knowsExperience ? current.ticksExisted : this.experienceTick;
			this.knowsExperience = true;
		}
		if (this.minecraft.currentScreen != this.screen) {
			this.screen = this.minecraft.currentScreen;
			if (this.screen instanceof GuiRepair || this.screen instanceof GuiEnchantment) {
				this.experienceTick = current.ticksExisted;
			}
		}
	}

	/** Whether the bar is to be drawn instead of the experience or, for someone who rides a horse, its jump. */
	public boolean isShown(final boolean rides) {
		if (this.waypoints.isEmpty() || !ClientProxy.controller().isEnabled()) {
			return false;
		}
		if (rides && this.minecraft.thePlayer.getHorseJumpPower() > 0.0F) {
			return false;
		}
		return !this.minecraft.playerController.gameIsSurvivalOrAdventure()
				|| this.experienceTick + EXPERIENCE_TICKS <= this.minecraft.thePlayer.ticksExisted;
	}

	public void draw(final ScaledResolution screen, final float partialTicks) {
		int width = screen.getScaledWidth();
		int top = screen.getScaledHeight() - RISE;
		drawBackground((width - WIDTH) / 2, top);
		if (this.minecraft.playerController.gameIsSurvivalOrAdventure() && this.minecraft.thePlayer.experienceLevel > 0) {
			this.drawLevel(width, screen.getScaledHeight() - LEVEL_RISE);
		}
		Entity viewer = this.minecraft.getRenderViewEntity();
		if (viewer == null) {
			return;
		}
		Camera camera = new Camera(this.minecraft, viewer, partialTicks);
		List<Waypoint> sorted = new ArrayList<>(this.waypoints.values());
		// The nearest one is drawn last.
		sorted.sort(Comparator.<Waypoint>comparingDouble(waypoint -> distance(waypoint, viewer)).reversed());
		for (Waypoint waypoint : sorted) {
			if (!waypoint.id().equals(viewer.getUniqueID())) {
				this.drawDot(waypoint, viewer, camera, MathHelper.ceiling_float_int((width - DOT_SIZE) / 2.0F), top);
			}
		}
	}

	/** Its picture is stretched in the middle by repeating it, as the newer game does with the parts of a frame. */
	private static void drawBackground(final int left, final int top) {
		int middle = BACKGROUND_WIDTH - 2 * BACKGROUND_EDGE;
		drawBackground(left, top, 0, BACKGROUND_EDGE);
		for (int x = BACKGROUND_EDGE; x < WIDTH - BACKGROUND_EDGE; x += middle) {
			drawBackground(left + x, top, BACKGROUND_EDGE, middle);
		}
		drawBackground(left + WIDTH - BACKGROUND_EDGE, top, BACKGROUND_WIDTH - BACKGROUND_EDGE, BACKGROUND_EDGE);
	}

	private static void drawBackground(final int x, final int y, final int u, final int width) {
		Sprites.drawPart(BACKGROUND, x, y, u, 0, width, HEIGHT, BACKGROUND_WIDTH, HEIGHT);
	}

	private void drawLevel(final int width, final int y) {
		FontRenderer font = this.minecraft.fontRendererObj;
		String level = Integer.toString(this.minecraft.thePlayer.experienceLevel);
		int x = (width - font.getStringWidth(level)) / 2;
		font.drawString(level, x + 1, y, 0);
		font.drawString(level, x - 1, y, 0);
		font.drawString(level, x, y + 1, 0);
		font.drawString(level, x, y - 1, 0);
		font.drawString(level, x, y, LEVEL_COLOR);
	}

	private void drawDot(final Waypoint waypoint, final Entity viewer, final Camera camera, final int middle, final int top) {
		Vec3 place = this.place(waypoint, camera);
		double angle = MathHelper.wrapAngleTo180_double(camera.yawTo(place, waypoint.direction()) - camera.yaw);
		if (angle <= -SEEN_ANGLE || angle > SEEN_ANGLE) {
			return;
		}
		int x = middle + MathHelper.floor_double(angle * DOT_WAY / 2.0 / SEEN_ANGLE);
		int color = waypoint.color() == Waypoint.NO_COLOR ? ownColor(waypoint.id()) : waypoint.color();
		Sprites.draw("hud/locator_bar_dot/default_" + dot(distance(waypoint, viewer)), x, top - DOT_RISE, DOT_SIZE, DOT_SIZE, color);

		// Only players nearby are known to be above or below; for others, it is the horizon.
		double height = waypoint.kind() == Waypoint.Kind.BLOCK ? camera.heightOf(place) : camera.heightOfHorizon();
		if (Math.abs(height) > 1.0) {
			int frame = this.ticks % ARROW_TICKS < FIRST_ARROW_TICKS ? 0 : 1;
			Sprites.drawPart(height > 0.0 ? "hud/locator_bar_arrow_up" : "hud/locator_bar_arrow_down", x + 1,
					height > 0.0 ? top - ARROW_DISTANCE : top + ARROW_DISTANCE, 0, frame * ARROW_HEIGHT, ARROW_WIDTH, ARROW_HEIGHT, ARROW_WIDTH,
					2 * ARROW_HEIGHT);
		}
	}

	private static int dot(final double distance) {
		if (distance < NEAR) {
			return 0;
		}
		return distance >= FAR ? LAST_DOT : 1 + (int) ((distance - NEAR) / (FAR - NEAR) * (LAST_DOT - 1));
	}

	/** Where the client believes the player to be, or null if it only knows the direction. */
	private Vec3 place(final Waypoint waypoint, final Camera camera) {
		switch (waypoint.kind()) {
			case BLOCK:
				BlockPos told = new BlockPos(waypoint.x(), waypoint.y(), waypoint.z());
				EntityPlayer seen = this.minecraft.theWorld.getPlayerEntityByUUID(waypoint.id());
				if (seen != null && blocksBetween(new BlockPos(seen), told) <= MOST_BLOCKS_AWAY) {
					return seen.getPositionEyes(camera.partialTicks);
				}
				return new Vec3(told.getX() + 0.5, told.getY() + 0.5, told.getZ() + 0.5);
			case CHUNK:
				return middleOfChunk(waypoint, camera.place.yCoord);
			default:
				return null;
		}
	}

	private static Vec3 middleOfChunk(final Waypoint waypoint, final double y) {
		return new Vec3((waypoint.x() << 4) + 8.5, MathHelper.floor_double(y) + 0.5, (waypoint.z() << 4) + 8.5);
	}

	private static int blocksBetween(final BlockPos first, final BlockPos second) {
		return Math.abs(first.getX() - second.getX()) + Math.abs(first.getY() - second.getY()) + Math.abs(first.getZ() - second.getZ());
	}

	private static double distance(final Waypoint waypoint, final Entity viewer) {
		switch (waypoint.kind()) {
			case BLOCK:
				return viewer.getDistance(waypoint.x() + 0.5, waypoint.y() + 0.5, waypoint.z() + 0.5);
			case CHUNK:
				Vec3 middle = middleOfChunk(waypoint, viewer.posY);
				return viewer.getDistance(middle.xCoord, middle.yCoord, middle.zCoord);
			default:
				return Double.POSITIVE_INFINITY;
		}
	}

	/** A color that only depends on the player, as bright as all others ({@code ARGB.setBrightness}). */
	private static int ownColor(final UUID id) {
		int color = id.hashCode();
		float[] parts = Color.RGBtoHSB(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, null);
		return Color.HSBtoRGB(parts[0], parts[1], BRIGHTNESS) & 0xFFFFFF;
	}

	/** What the player looks through. */
	private static final class Camera {
		private static final double NEAR_PLANE = 0.05;

		private final float partialTicks;
		private final Vec3 place;
		private final float yaw;
		private final float pitch;
		/** Half the height of the picture one block away. */
		private final double halfHeight;

		private Camera(final Minecraft minecraft, final Entity viewer, final float partialTicks) {
			this.partialTicks = partialTicks;
			boolean looksBack = minecraft.gameSettings.thirdPersonView == 2;
			float viewerYaw = viewer.prevRotationYaw + (viewer.rotationYaw - viewer.prevRotationYaw) * partialTicks;
			float viewerPitch = viewer.prevRotationPitch + (viewer.rotationPitch - viewer.prevRotationPitch) * partialTicks;
			this.yaw = looksBack ? viewerYaw + 180.0F : viewerYaw;
			this.pitch = looksBack ? -viewerPitch : viewerPitch;
			double yawRadians = Math.toRadians(this.yaw);
			double pitchRadians = Math.toRadians(this.pitch);
			// The game remembers where the picture starts, which is a bit in front of the camera.
			this.place = ActiveRenderInfo.projectViewFromEntity(viewer, partialTicks).addVector(
					NEAR_PLANE * Math.sin(yawRadians) * Math.cos(pitchRadians), NEAR_PLANE * Math.sin(pitchRadians),
					-NEAR_PLANE * Math.cos(yawRadians) * Math.cos(pitchRadians));
			float fov = ((FovInvoker) minecraft.entityRenderer).version$getFov(partialTicks, true);
			this.halfHeight = Math.tan(Math.toRadians(fov) / 2.0);
		}

		/** In degrees. */
		private double yawTo(final Vec3 target, final float direction) {
			return Math.toDegrees(target == null ? direction
					: Math.atan2(this.place.xCoord - target.xCoord, target.zCoord - this.place.zCoord));
		}

		/**
		 * Where {@code target} is on the screen: -1 is the bottom, and 1 is the top. The newer game takes what is behind the
		 * camera, but would be on a screen there, for the opposite.
		 */
		private double heightOf(final Vec3 target) {
			Vec3 way = target.subtract(this.place);
			double yawRadians = Math.toRadians(this.yaw);
			double pitchRadians = Math.toRadians(this.pitch);
			double along = way.zCoord * Math.cos(yawRadians) - way.xCoord * Math.sin(yawRadians);
			double depth = along * Math.cos(pitchRadians) - way.yCoord * Math.sin(pitchRadians);
			double height = way.yCoord * Math.cos(pitchRadians) + along * Math.sin(pitchRadians);
			double part = height / (Math.abs(depth) * this.halfHeight);
			return depth > 0.0 || Math.abs(part) > 1.0 ? part : -Math.signum(part) * Double.MAX_VALUE;
		}

		private double heightOfHorizon() {
			if (Math.abs(this.pitch) >= 90.0F) {
				return this.pitch > 0.0F ? Double.POSITIVE_INFINITY : Double.NEGATIVE_INFINITY;
			}
			return Math.tan(Math.toRadians(this.pitch)) / this.halfHeight;
		}
	}
}
