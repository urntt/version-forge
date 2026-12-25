package com.urntt.version.advancement;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.urntt.version.VersionMod;
import com.urntt.version.network.AdvancementsPayload;
import com.urntt.version.network.VersionNetworking;
import com.urntt.version.text.ServerTexts;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** The advancements of a player who is on the server. */
public final class PlayerAdvancements {
	private static final Logger LOGGER = LogManager.getLogger(VersionMod.MOD_ID);
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private final Path file;
	private final Progress progress;
	private AdvancementTree tree;
	/** What the client knows. */
	private Set<Advancement> visible = new HashSet<>();
	private final Set<Advancement> changed = new HashSet<>();
	private boolean isWhole = true;
	private boolean isNews = true;
	/** What has happened to the player and is measured from its beginning. */
	final Journeys journeys = new Journeys();

	PlayerAdvancements(final Path file, final AdvancementTree tree) {
		this.file = file;
		this.progress = read(file);
		this.reload(tree);
	}

	private static Progress read(final Path file) {
		if (Files.exists(file)) {
			try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
				return Progress.read(new JsonParser().parse(reader));
			} catch (IOException | JsonParseException | IllegalStateException e) {
				LOGGER.error("Could not read the advancements in {}", file, e);
			}
		}
		return new Progress();
	}

	void save() {
		try {
			Files.createDirectories(this.file.getParent());
			Files.write(this.file, GSON.toJson(this.progress.write()).getBytes(StandardCharsets.UTF_8));
		} catch (IOException e) {
			LOGGER.error("Could not save the advancements in {}", this.file, e);
		}
	}

	/** Goes on with other advancements. */
	void reload(final AdvancementTree newTree) {
		this.tree = newTree;
		this.progress.follow(newTree);
		this.visible = new HashSet<>();
		this.changed.clear();
		this.isWhole = true;
	}

	public boolean isDone(final Advancement advancement) {
		return this.progress.isDone(advancement);
	}

	public boolean isDone(final Advancement advancement, final String criterion) {
		return this.progress.isMet(advancement, criterion);
	}

	/** Lets what has happened to {@code player} count wherever it is asked for. */
	<T> void count(final EntityPlayerMP player, final Trigger<T> trigger, final T what) {
		List<AdvancementTree.Watch<T>> met = new ArrayList<>();
		for (AdvancementTree.Watch<T> watch : this.tree.watching(trigger)) {
			if (!this.progress.isDone(watch.advancement) && !this.progress.isMet(watch.advancement, watch.name)
					&& watch.criterion.isMet(player, what)) {
				met.add(watch);
			}
		}
		// Rewards may trigger others.
		met.forEach(watch -> this.grant(player, watch.advancement, watch.name));
	}

	boolean isWaiting(final Trigger<?> trigger) {
		return this.tree.watching(trigger).stream()
				.anyMatch(watch -> !this.progress.isDone(watch.advancement) && !this.progress.isMet(watch.advancement, watch.name));
	}

	/** Answers with whether that changed something. */
	public boolean grant(final EntityPlayerMP player, final Advancement advancement, final String criterion) {
		boolean wasDone = this.progress.isDone(advancement);
		if (!this.progress.grant(advancement, criterion)) {
			return false;
		}
		this.changed.add(advancement);
		if (!wasDone && this.progress.isDone(advancement)) {
			player.addExperience(advancement.experience());
			Display display = advancement.display();
			if (display != null && display.isAnnounced && player.mcServer.isAnnouncingPlayerAchievements()) {
				MinecraftServer server = player.mcServer;
				server.getConfigurationManager().sendChatMsg(ServerTexts.forEveryone(server, "chat.type.advancement." + display.frame.id(),
						player.getDisplayName(), advancement.name()));
			}
		}
		return true;
	}

	/** Answers with whether that changed something. */
	public boolean revoke(final Advancement advancement, final String criterion) {
		boolean isChanged = this.progress.revoke(advancement, criterion);
		if (isChanged) {
			this.changed.add(advancement);
		}
		return isChanged;
	}

	/** Grants or revokes everything that is missing or there. Answers with whether that changed something. */
	public boolean change(final EntityPlayerMP player, final Advancement advancement, final boolean isGranted) {
		boolean isChanged = false;
		for (String criterion : advancement.criterionNames()) {
			isChanged |= isGranted ? this.grant(player, advancement, criterion) : this.revoke(advancement, criterion);
		}
		return isChanged;
	}

	/** Tells no news about what changes until the end of this tick. */
	public void beQuiet() {
		this.isNews = false;
	}

	/** Tells the client what has changed. */
	void send(final EntityPlayerMP player) {
		if (!this.isWhole && this.changed.isEmpty()) {
			return;
		}
		Set<Advancement> now = Visibility.of(this.tree, this.progress);
		List<Shown> shown = new ArrayList<>();
		for (Advancement advancement : this.tree.all()) {
			if (now.contains(advancement) && (this.changed.contains(advancement) || !this.visible.contains(advancement))) {
				shown.add(Shown.of(advancement, this.progress));
			}
		}
		List<ResourceLocation> gone = new ArrayList<>();
		this.visible.stream().filter(advancement -> !now.contains(advancement)).forEach(advancement -> gone.add(advancement.id()));
		VersionNetworking.sendAdvancements(player, new AdvancementsPayload(true, this.isWhole, shown, gone, this.isNews && !this.isWhole));
		this.visible = now;
		this.changed.clear();
		this.isWhole = false;
		this.isNews = true;
	}
}
