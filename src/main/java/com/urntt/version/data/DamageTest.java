package com.urntt.version.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.entity.Entity;
import net.minecraft.util.DamageSource;

/** What a data pack says about damage and where it comes from ({@code DamagePredicate}, {@code DamageSourcePredicate}). */
public final class DamageTest {
	/** Newer versions' groups of damage that 1.8.9 tells apart. */
	private static final Map<String, Predicate<DamageSource>> GROUPS = new HashMap<>();

	static {
		GROUPS.put("is_projectile", DamageSource::isProjectile);
		GROUPS.put("is_explosion", DamageSource::isExplosion);
		GROUPS.put("is_fire", DamageSource::isFireDamage);
		GROUPS.put("is_fall", source -> source == DamageSource.fall);
		GROUPS.put("is_drowning", source -> source == DamageSource.drown);
		GROUPS.put("is_lightning", source -> source == DamageSource.lightningBolt);
		GROUPS.put("bypasses_armor", DamageSource::isUnblockable);
		GROUPS.put("bypasses_invulnerability", DamageSource::canHarmInCreative);
	}

	private final Range amount;
	private final Boolean isBlocked;
	private final SourceTest source;

	private DamageTest(final Range amount, final Boolean isBlocked, final SourceTest source) {
		this.amount = amount;
		this.isBlocked = isBlocked;
		this.source = source;
	}

	/** Asks about damage before armor that {@code viewer} takes or deals. */
	public boolean test(final Entity viewer, final DamageSource damage, final float amount, final boolean isBlocked) {
		return this.amount.contains(amount) && (this.isBlocked == null || this.isBlocked == isBlocked) && this.source.test(viewer, damage);
	}

	public static DamageTest parse(final JsonElement json) {
		if (json == null) {
			return new DamageTest(Range.ANY, null, (viewer, damage) -> true);
		}
		Fields fields = Fields.of(json);
		Range dealt = Range.parse(fields.take("dealt"));
		Range taken = Range.parse(fields.take("taken"));
		Boolean isBlocked = fields.has("blocked") ? (Boolean) fields.flag("blocked", false) : null;
		EntityTest entity = EntityTest.parse(fields.take("source_entity"));
		boolean needsEntity = fields.has("source_entity");
		SourceTest type = parseSource(fields.take("type"));
		fields.end();
		return new DamageTest(new Range(Math.max(dealt.min(), taken.min()), Math.min(dealt.max(), taken.max())), isBlocked,
				(viewer, damage) -> type.test(viewer, damage)
						&& (!needsEntity || entity.test(viewer.worldObj, viewer.getPositionVector(), damage.getEntity())));
	}

	/** @throws JsonParseException if there is a group that 1.8.9 cannot tell */
	public static SourceTest parseSource(final JsonElement json) {
		if (json == null) {
			return (viewer, damage) -> true;
		}
		Fields fields = Fields.of(json);
		List<SourceTest> all = new ArrayList<>();
		for (JsonElement tag : fields.list("tags")) {
			Fields group = Fields.of(tag);
			String name = group.need("id").getAsString();
			boolean isExpected = group.flag("expected", true);
			group.end();
			Predicate<DamageSource> test = GROUPS.get(Fields.plain(name.startsWith("#") ? name.substring(1) : name));
			if (test == null) {
				throw new JsonParseException("1.8.9 has no group of damage " + name);
			}
			all.add((viewer, damage) -> test.test(damage) == isExpected);
		}
		if (fields.has("direct_entity")) {
			EntityTest direct = EntityTest.parse(fields.take("direct_entity"));
			all.add((viewer, damage) -> direct.test(viewer.worldObj, viewer.getPositionVector(), damage.getSourceOfDamage()));
		}
		if (fields.has("source_entity")) {
			EntityTest source = EntityTest.parse(fields.take("source_entity"));
			all.add((viewer, damage) -> source.test(viewer.worldObj, viewer.getPositionVector(), damage.getEntity()));
		}
		if (fields.has("is_direct")) {
			boolean isDirect = fields.flag("is_direct", false);
			all.add((viewer, damage) -> damage.getSourceOfDamage() == damage.getEntity() == isDirect);
		}
		fields.end();
		return (viewer, damage) -> all.stream().allMatch(test -> test.test(viewer, damage));
	}

	/** Asks about where damage comes from. */
	@FunctionalInterface
	public interface SourceTest {
		boolean test(Entity viewer, DamageSource damage);
	}
}
