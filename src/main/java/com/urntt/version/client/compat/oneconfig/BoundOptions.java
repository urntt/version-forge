package com.urntt.version.client.compat.oneconfig;

import cc.polyfrost.oneconfig.gui.elements.config.ConfigCheckbox;
import cc.polyfrost.oneconfig.gui.elements.config.ConfigDropdown;
import cc.polyfrost.oneconfig.gui.elements.config.ConfigSlider;
import cc.polyfrost.oneconfig.gui.elements.config.ConfigSwitch;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * OneConfig's widgets, bound to a getter and a setter instead of a field, so that they can be created for each feature
 * of the registry. OneConfig's widgets read their value with {@code get()} on every frame and write it with
 * {@code set(Object)}, so overriding those two methods is enough.
 */
final class BoundOptions {
	/** OneConfig's size for an option that takes half a row. */
	static final int HALF = 1;

	private BoundOptions() {
	}

	/** Where an option is shown, and what it is called there. */
	static final class Place {
		private final String name;
		private final String description;
		private final String category;
		private final String subcategory;

		Place(final String name, final String description, final String category, final String subcategory) {
			this.name = name;
			this.description = description;
			this.category = category;
			this.subcategory = subcategory;
		}
	}

	static final class Switch extends ConfigSwitch {
		private final Supplier<Boolean> getter;
		private final Consumer<Boolean> setter;

		Switch(final Place place, final Supplier<Boolean> getter, final Consumer<Boolean> setter) {
			super(null, null, place.name, place.description, place.category, place.subcategory, HALF);
			this.getter = getter;
			this.setter = setter;
		}

		@Override
		public Object get() {
			return this.getter.get();
		}

		@Override
		protected void set(final Object value) {
			this.setter.accept((Boolean) value);
		}
	}

	static final class Checkbox extends ConfigCheckbox {
		private final Supplier<Boolean> getter;
		private final Consumer<Boolean> setter;

		Checkbox(final Place place, final Supplier<Boolean> getter, final Consumer<Boolean> setter) {
			super(null, null, place.name, place.description, place.category, place.subcategory, HALF);
			this.getter = getter;
			this.setter = setter;
		}

		@Override
		public Object get() {
			return this.getter.get();
		}

		@Override
		protected void set(final Object value) {
			this.setter.accept((Boolean) value);
		}
	}

	/** A whole number, in a row of its own. */
	static final class Slider extends ConfigSlider {
		private final Supplier<Integer> getter;
		private final Consumer<Integer> setter;

		Slider(final Place place, final int minimum, final int maximum, final Supplier<Integer> getter, final Consumer<Integer> setter) {
			super(null, null, place.name, place.description, place.category, place.subcategory, minimum, maximum, 0);
			this.getter = getter;
			this.setter = setter;
		}

		@Override
		public Object get() {
			return this.getter.get();
		}

		@Override
		protected void set(final Object value) {
			this.setter.accept(((Number) value).intValue());
		}
	}

	/** A choice from a list, which OneConfig handles as an index. */
	static final class Dropdown<T> extends ConfigDropdown {
		private final List<T> values;
		private final Supplier<T> getter;
		private final Consumer<T> setter;

		/** @param labels what the list calls each of the {@code values} */
		Dropdown(final Place place, final List<T> values, final String[] labels, final Supplier<T> getter,
				final Consumer<T> setter) {
			super(null, null, place.name, place.description, place.category, place.subcategory, HALF, labels);
			this.values = values;
			this.getter = getter;
			this.setter = setter;
		}

		@Override
		public Object get() {
			return this.values.indexOf(this.getter.get());
		}

		@Override
		protected void set(final Object value) {
			this.setter.accept(this.values.get((Integer) value));
		}
	}
}
