package com.urntt.version.client.advancement;

import com.urntt.version.advancement.Shown;
import com.urntt.version.feature.Features;
import com.urntt.version.network.AdvancementsPayload;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.minecraft.util.ResourceLocation;

/** {@link Features#ADVANCEMENTS}: what the server has told about the player's advancements. */
public final class ClientAdvancements {
	private final Consumer<Shown> news;
	private final Map<ResourceLocation, Shown> all = new LinkedHashMap<>();
	private boolean isOn;
	/** Changes with every message. */
	private int version;
	/** The tree that the player last looked at, or null. */
	private ResourceLocation selected;

	/** @param news is told of each advancement that the player gets */
	public ClientAdvancements(final Consumer<Shown> news) {
		this.news = news;
	}

	public void onTold(final AdvancementsPayload told) {
		if (told.isWhole()) {
			this.all.clear();
		}
		this.isOn = told.isOn();
		told.gone().forEach(this.all::remove);
		for (Shown shown : told.shown()) {
			this.all.put(shown.id, shown);
			if (told.isNews() && shown.isDone() && shown.display.hasToast) {
				this.news.accept(shown);
			}
		}
		this.version++;
	}

	public void reset() {
		this.all.clear();
		this.isOn = false;
		this.selected = null;
		this.version++;
	}

	/** Whether the server has advancements. */
	public boolean isOn() {
		return this.isOn;
	}

	int version() {
		return this.version;
	}

	/** The first of each tree. Those without a background have no tab. */
	List<Shown> roots() {
		return this.all.values().stream().filter(shown -> shown.parentId == null && !shown.display.background.isEmpty()).collect(Collectors.toList());
	}

	/** Those of a tree from the root on. */
	List<Shown> tree(final Shown root) {
		List<Shown> tree = new ArrayList<>();
		tree.add(root);
		for (int index = 0; index < tree.size(); index++) {
			ResourceLocation id = tree.get(index).id;
			this.all.values().stream().filter(shown -> id.equals(shown.parentId)).forEach(tree::add);
		}
		return tree;
	}

	ResourceLocation selected() {
		return this.selected;
	}

	void select(final ResourceLocation root) {
		this.selected = root;
	}
}
