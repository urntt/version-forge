package com.urntt.version.client.assets;

import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.CompletableFuture;

/** Chooses the newer release's songs and gets each one when it is its turn, as all of them together are large. */
public final class NewerSongs {
	private final NewerAssets assets;
	private final Random random = new Random();

	NewerSongs(final NewerAssets assets) {
		this.assets = assets;
	}

	/**
	 * Chooses one of the songs of {@code event} as the newer release does. If it cannot be had, it is another one that is
	 * there already, or none if there is no other either.
	 *
	 * @param event the newer release's name for a kind of music, for example {@code music.menu}
	 */
	public CompletableFuture<Optional<Song>> next(final String event) {
		return this.assets.later(() -> {
			List<Song> left = this.assets.files().songs(event);
			Song chosen = this.choose(left);
			if (this.assets.fetch(chosen.file())) {
				return Optional.of(chosen);
			}
			while (left.remove(chosen) && !left.isEmpty()) {
				chosen = this.choose(left);
				if (this.assets.find(chosen.file())) {
					return Optional.of(chosen);
				}
			}
			return Optional.empty();
		});
	}

	private Song choose(final List<Song> songs) {
		int index = this.random.nextInt(songs.stream().mapToInt(Song::weight).sum());
		for (Song song : songs) {
			index -= song.weight();
			if (index < 0) {
				return song;
			}
		}
		throw new IllegalStateException("The weights do not add up");
	}
}
