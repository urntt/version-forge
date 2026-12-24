package com.urntt.version.advancement;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.urntt.version.data.Fields;
import com.urntt.version.text.ServerTexts;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.event.HoverEvent;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;

/** An advancement as a data pack describes it, with what comes after it. */
public final class Advancement {
	private final ResourceLocation id;
	private final ResourceLocation parentId;
	/** Null if nobody sees it. */
	private final Display display;
	private final Map<String, Criterion<?>> criteria;
	/** One of each has to be met. */
	private final List<Set<String>> requirements;
	private final int experience;

	/** Null for a root. The tree sets it. */
	private Advancement parent;
	private final List<Advancement> children = new ArrayList<>();
	private float x;
	private float y;

	Advancement(final ResourceLocation id, final ResourceLocation parentId, final Display display,
			final Map<String, Criterion<?>> criteria, final List<Set<String>> requirements, final int experience) {
		this.id = id;
		this.parentId = parentId;
		this.display = display;
		this.criteria = criteria;
		this.requirements = requirements;
		this.experience = experience;
	}

	/** @throws JsonParseException if it is malformed or asks for something that 1.8.9 does not have */
	static Advancement parse(final ResourceLocation id, final JsonElement json) {
		Fields fields = Fields.of(json);
		String parent = fields.text("parent", null);
		Display display = fields.has("display") ? Display.parse(Fields.of(fields.take("display"))) : null;
		Map<String, Criterion<?>> criteria = new LinkedHashMap<>();
		Fields named = Fields.raw(fields.need("criteria"));
		for (String name : named.names()) {
			criteria.put(name, Trigger.parse(named.take(name)));
		}
		if (criteria.isEmpty()) {
			throw new JsonParseException("There are no criteria");
		}
		List<Set<String>> requirements = requirements(fields.take("requirements"), criteria.keySet());
		int experience = experience(fields.take("rewards"));
		fields.take("sends_telemetry_event");
		fields.end();
		return new Advancement(id, parent == null ? null : new ResourceLocation(parent), display, criteria, requirements, experience);
	}

	/** Without requirements, every criterion has to be met. */
	private static List<Set<String>> requirements(final JsonElement json, final Set<String> criteria) {
		List<Set<String>> requirements = new ArrayList<>();
		Set<String> needed = new LinkedHashSet<>();
		for (JsonElement names : Fields.list(json)) {
			Set<String> anyOf = new LinkedHashSet<>();
			names.getAsJsonArray().forEach(name -> anyOf.add(name.getAsString()));
			requirements.add(anyOf);
			needed.addAll(anyOf);
		}
		if (requirements.isEmpty()) {
			criteria.forEach(name -> requirements.add(Collections.singleton(name)));
		} else if (!needed.equals(criteria)) {
			throw new JsonParseException("The requirements are not about the same criteria");
		}
		return requirements;
	}

	/** 1.8.9 has no recipes to unlock, so that part of a reward changes nothing. */
	private static int experience(final JsonElement json) {
		if (json == null) {
			return 0;
		}
		Fields rewards = Fields.of(json);
		int experience = rewards.number("experience", 0);
		rewards.take("recipes");
		rewards.end();
		return experience;
	}

	public ResourceLocation id() {
		return this.id;
	}

	ResourceLocation parentId() {
		return this.parentId;
	}

	/** Null if nobody sees it. */
	public Display display() {
		return this.display;
	}

	Map<String, Criterion<?>> criteria() {
		return this.criteria;
	}

	public Collection<String> criterionNames() {
		return Collections.unmodifiableCollection(this.criteria.keySet());
	}

	int experience() {
		return this.experience;
	}

	int requirementCount() {
		return this.requirements.size();
	}

	int metCount(final Predicate<String> isMet) {
		return (int) this.requirements.stream().filter(anyOf -> anyOf.stream().anyMatch(isMet)).count();
	}

	void setParent(final Advancement parent) {
		this.parent = parent;
		parent.children.add(this);
	}

	/** Null for a root. */
	public Advancement parent() {
		return this.parent;
	}

	public List<Advancement> children() {
		return this.children;
	}

	/** What a player sees behind it. Those that nobody sees are left out, and what is behind them takes their place. */
	List<Advancement> shownBehind() {
		List<Advancement> shown = new ArrayList<>();
		for (Advancement child : this.children) {
			if (child.display != null) {
				shown.add(child);
			} else {
				shown.addAll(child.shownBehind());
			}
		}
		return shown;
	}

	void setPlace(final float x, final float y) {
		this.x = x;
		this.y = y;
	}

	/** How many steps it is behind its root. */
	float x() {
		return this.x;
	}

	/** How many places it is below the first. */
	float y() {
		return this.y;
	}

	/** Its title for a message, which explains it when the mouse is over it. Those that nobody sees have only an id. */
	public IChatComponent name() {
		if (this.display == null) {
			return new ChatComponentText(this.id.toString());
		}
		IChatComponent hover = this.display.title.createCopy();
		hover.getChatStyle().setColor(this.display.frame.color());
		hover.appendText("\n").appendSibling(this.display.description.createCopy());
		IChatComponent title = this.display.title.createCopy();
		title.getChatStyle().setChatHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, hover));
		IChatComponent name = ServerTexts.inBrackets(title);
		name.getChatStyle().setColor(this.display.frame.color()).setChatHoverEvent(title.getChatStyle().getChatHoverEvent());
		return name;
	}
}
