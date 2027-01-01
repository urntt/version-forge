package com.urntt.version.client.assets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.urntt.version.feature.Features;
import java.io.IOException;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class SongNamesTest {
	private static final String[] OLDER = {"game/calm1", "game/calm2", "game/calm3", "game/hal1", "game/hal2", "game/hal3", "game/hal4", "game/nuance1",
			"game/nuance2", "game/piano1", "game/piano2", "game/piano3", "game/creative/creative1", "game/creative/creative2", "game/creative/creative3",
			"game/creative/creative4", "game/creative/creative5", "game/creative/creative6", "game/nether/nether1", "game/nether/nether2",
			"game/nether/nether3", "game/nether/nether4", "menu/menu1", "menu/menu2", "menu/menu3", "menu/menu4", "game/end/end", "game/end/credits"};

	/** The newer release has the same songs under other names. The credits are not among the songs that the mod gets. */
	@Test
	void olderSongsHaveNewerNames() throws IOException {
		Set<String> newer = NewerFiles.load().later().get(Features.MUSIC.id()).stream().map(NewerFile::path).collect(Collectors.toSet());
		for (String song : OLDER) {
			String key = SongNames.key("sounds/music/" + song + ".ogg");
			assertTrue(key.startsWith("music.") && !key.equals("music." + song.replace('/', '.')), song + " should have a newer name, was " + key);
			String path = "sounds/" + key.replace('.', '/') + ".ogg";
			assertTrue(newer.contains(path) || song.equals("game/end/credits"), song + " should be one of the newer songs, but there is no " + path);
		}
	}

	@Test
	void newerSongsKeepTheirNames() {
		assertEquals("music.game.sweden", SongNames.key("sounds/music/game/sweden.ogg"));
		assertEquals("music.game.nether.crimson_forest.chrysopoeia", SongNames.key("sounds/music/game/nether/crimson_forest/chrysopoeia.ogg"));
	}
}
