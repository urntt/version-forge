package com.urntt.version.client.assets;

import java.awt.image.BufferedImage;

/** A texture that is put together from parts of others. */
final class Collage {
	/** How a part is turned before it is put into the picture. */
	enum Turn {
		NONE {
			@Override
			int from(final BufferedImage source, final Area part, final int x, final int y) {
				return source.getRGB(part.x + x, part.y + y);
			}
		},
		/** The upper edge becomes the lower one, while left and right stay. */
		UPSIDE_DOWN {
			@Override
			int from(final BufferedImage source, final Area part, final int x, final int y) {
				return source.getRGB(part.x + x, part.y + part.height - 1 - y);
			}
		},
		HALF {
			@Override
			int from(final BufferedImage source, final Area part, final int x, final int y) {
				return source.getRGB(part.x + part.width - 1 - x, part.y + part.height - 1 - y);
			}
		},
		/** The upper edge becomes the right one, and the left one the upper one. Only for squares. */
		QUARTER {
			@Override
			int from(final BufferedImage source, final Area part, final int x, final int y) {
				return source.getRGB(part.x + y, part.y + part.height - 1 - x);
			}
		},
		/** The upper edge becomes the right one, and the left one the lower one. Only for squares. */
		QUARTER_MIRRORED {
			@Override
			int from(final BufferedImage source, final Area part, final int x, final int y) {
				return source.getRGB(part.x + part.width - 1 - y, part.y + part.height - 1 - x);
			}
		};

		/** The color that comes to the place {@code x}, {@code y} of the turned part. */
		abstract int from(BufferedImage source, Area part, int x, int y);
	}

	/** A part of a texture, in pixels. */
	static final class Area {
		final int x;
		final int y;
		final int width;
		final int height;

		Area(final int x, final int y, final int width, final int height) {
			this.x = x;
			this.y = y;
			this.width = width;
			this.height = height;
		}

		static Area of(final BufferedImage whole) {
			return new Area(0, 0, whole.getWidth(), whole.getHeight());
		}
	}

	private final BufferedImage picture;

	Collage(final int width, final int height) {
		this.picture = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
	}

	/** Puts {@code part} of {@code source} with its turned upper left corner to {@code x}, {@code y}, over what is there. */
	Collage put(final BufferedImage source, final Area part, final int x, final int y, final Turn turn) {
		for (int row = 0; row < part.height; row++) {
			for (int column = 0; column < part.width; column++) {
				int color = turn.from(source, part, column, row);
				if (color >>> 24 != 0) {
					this.picture.setRGB(x + column, y + row, color);
				}
			}
		}
		return this;
	}

	/** Puts {@code part} of {@code source} where {@code place} is. Both have the same size. */
	Collage put(final BufferedImage source, final Area part, final Area place, final Turn turn) {
		return this.put(source, part, place.x, place.y, turn);
	}

	/** Puts all of {@code source} to {@code x}, {@code y}. */
	Collage put(final BufferedImage source, final int x, final int y) {
		return this.put(source, Area.of(source), x, y, Turn.NONE);
	}

	BufferedImage picture() {
		return this.picture;
	}
}
