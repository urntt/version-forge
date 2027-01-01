package com.urntt.version.client.assets;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/** A server on this machine with a tiny release of its own: two sounds of one event and a texture in the client's jar. */
final class FakeMojang implements AutoCloseable {
	static final String VERSION = "26.4.1";
	static final String EVENT = "entity.player.attack.crit";
	static final byte[] FIRST_SOUND = bytes("the first sound");
	static final byte[] SECOND_SOUND = bytes("the second sound, which is longer");
	static final byte[] TEXTURE = bytes("a texture, a texture, a texture, a texture");
	static final byte[] NEAR_TEXTURE = bytes("the texture right behind it");
	static final byte[] FAR_TEXTURE = bytes("a texture further away");
	/** The songs of the menu, of which the second plays three times as often, and the music of creative mode, with one more. */
	static final byte[] FIRST_SONG = bytes("the first song");
	static final byte[] SECOND_SONG = bytes("the second song");
	static final byte[] CREATIVE_SONG = bytes("the song of creative mode");
	static final byte[] GERMAN = bytes("{\"block.minecraft.stone\": \"Stein\"}");
	/** Textures that no feature uses, one close to the one that Air Bubbles use and one not. */
	static final String NEAR = "gui/sprites/hud/air_empty_too";
	static final String FAR = "gui/sprites/hud/zombie";
	private static final String TEXTURE_NAME = "gui/sprites/hud/air_empty";
	private static final int DISTANCE = 3000;

	final byte[] jar = jar();
	/** The paths and ranges that were asked for, in order. */
	final List<String> requests = Collections.synchronizedList(new ArrayList<>());
	/** Lets the server answer like a broken one: with this status, or with content of the right length but wrong bytes. */
	volatile int status;
	volatile boolean damaged;
	private final HttpServer server;

	FakeMojang() throws IOException {
		this.server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		this.server.createContext("/", this::answer);
		this.server.start();
	}

	private String url(final String path) {
		return "http://127.0.0.1:" + this.server.getAddress().getPort() + "/" + path;
	}

	MojangServer client() {
		return new MojangServer(this.url("client.jar"), this.url("objects"), Proxy.NO_PROXY);
	}

	/** The lists that the mod's jar would have for this release: Attack Sounds use the event, Air Bubbles the texture, and Names German. */
	NewerFiles files() {
		JsonObject sounds = new JsonObject();
		JsonArray event = new JsonArray();
		event.add(new JsonPrimitive("entity/player/attack/crit1"));
		JsonObject second = new JsonObject();
		second.addProperty("name", "entity/player/attack/crit2");
		second.addProperty("volume", 0.7);
		event.add(second);
		sounds.add(EVENT, event);

		JsonObject files = new JsonObject();
		files.add("sounds/entity/player/attack/crit1.ogg", file(FIRST_SOUND));
		files.add("sounds/entity/player/attack/crit2.ogg", file(SECOND_SOUND));
		JsonObject texture = file(TEXTURE);
		int[] place = this.placeInJar(TEXTURE_NAME);
		texture.addProperty("offset", place[0]);
		texture.addProperty("compressed", place[1]);
		files.add("textures/" + TEXTURE_NAME + ".png", texture);

		JsonObject later = new JsonObject();
		later.add("sounds/music/menu1.ogg", file(FIRST_SONG));
		later.add("sounds/music/menu2.ogg", file(SECOND_SONG));
		later.add("sounds/music/creative1.ogg", file(CREATIVE_SONG));
		later.add("lang/de_de.json", file(GERMAN));

		JsonObject source = new JsonObject();
		source.addProperty("minecraft", VERSION);
		source.addProperty("client", this.url("client.jar"));
		source.addProperty("objects", this.url("objects"));
		source.add("sounds", sounds);
		source.add("files", files);
		source.add("songs", new JsonParser().parse("{\"music.menu\": [{\"name\": \"music/menu1\", \"stream\": true}, {\"name\": \"music/menu2\", "
				+ "\"stream\": true, \"volume\": 0.4, \"weight\": 3}], \"music.creative\": [{\"name\": \"music.menu\", \"type\": \"event\"}, "
				+ "{\"name\": \"music/creative1\", \"stream\": true}]}"));
		source.add("later", later);

		JsonObject features = new JsonObject();
		features.add("attack_sounds", names("sounds", EVENT));
		features.add("air_bubbles", names("textures", TEXTURE_NAME));
		features.add("music", names("music", "music.creative"));
		features.add("names", names("languages", "de_de"));
		return new NewerFiles(features, source);
	}

	/** One of the textures in the jar. */
	NewerFile texture(final String name, final byte[] content) {
		int[] place = this.placeInJar(name);
		return new NewerFile("textures/" + name + ".png", Hashes.sha1(content), content.length, place[0], place[1]);
	}

	private static JsonObject names(final String kind, final String name) {
		JsonArray names = new JsonArray();
		names.add(new JsonPrimitive(name));
		JsonObject feature = new JsonObject();
		feature.add(kind, names);
		return feature;
	}

	private static JsonObject file(final byte[] content) {
		JsonObject file = new JsonObject();
		file.addProperty("sha1", Hashes.sha1(content));
		file.addProperty("size", content.length);
		return file;
	}

	private static byte[] jar() {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
			zip.putNextEntry(new ZipEntry("something/else.txt"));
			zip.write(bytes("not wanted"));
			zip.putNextEntry(new ZipEntry("assets/minecraft/textures/" + TEXTURE_NAME + ".png"));
			zip.write(TEXTURE);
			zip.putNextEntry(new ZipEntry("assets/minecraft/textures/" + NEAR + ".png"));
			zip.write(NEAR_TEXTURE);
			zip.putNextEntry(new ZipEntry("something/large.bin"));
			byte[] large = new byte[DISTANCE];
			new Random(0).nextBytes(large);
			zip.write(large);
			zip.putNextEntry(new ZipEntry("assets/minecraft/textures/" + FAR + ".png"));
			zip.write(FAR_TEXTURE);
		} catch (IOException e) {
			throw new AssertionError(e);
		}
		return bytes.toByteArray();
	}

	/** Finds the texture's compressed bytes in the jar as {@code updateNewerAssets} does: behind the entry's header. */
	private int[] placeInJar(final String texture) {
		String name = "assets/minecraft/textures/" + texture + ".png";
		String text = new String(this.jar, StandardCharsets.ISO_8859_1);
		int start = text.indexOf(name) + name.length();
		int compressed;
		try {
			Path copy = Files.createTempFile("client", ".jar");
			try {
				Files.write(copy, this.jar);
				try (ZipFile zip = new ZipFile(copy.toFile())) {
					compressed = (int) zip.getEntry(name).getCompressedSize();
				}
			} finally {
				Files.delete(copy);
			}
		} catch (IOException e) {
			throw new AssertionError(e);
		}
		return new int[] {start, compressed};
	}

	private void answer(final HttpExchange exchange) throws IOException {
		String range = exchange.getRequestHeaders().getFirst("Range");
		this.requests.add(exchange.getRequestURI().getPath() + (range == null ? "" : " " + range));
		byte[] content = this.content(exchange.getRequestURI().getPath());
		int answer = content == null ? 404 : 200;
		if (content != null && range != null && this.status == 0) {
			String[] ends = range.substring("bytes=".length()).split("-");
			content = Arrays.copyOfRange(content, Integer.parseInt(ends[0]), Integer.parseInt(ends[1]) + 1);
			answer = 206;
		}
		if (this.status != 0) {
			answer = this.status;
		}
		if (content != null && this.damaged) {
			content = content.clone();
			content[1] ^= 1;
		}
		exchange.sendResponseHeaders(answer, content == null ? -1 : content.length);
		if (content != null) {
			exchange.getResponseBody().write(content);
		}
		exchange.close();
	}

	private byte[] content(final String path) {
		if (path.equals("/client.jar")) {
			return this.jar;
		}
		for (byte[] sound : Arrays.asList(FIRST_SOUND, SECOND_SOUND, FIRST_SONG, SECOND_SONG, CREATIVE_SONG, GERMAN)) {
			String hash = Hashes.sha1(sound);
			if (path.equals("/objects/" + hash.substring(0, 2) + "/" + hash)) {
				return sound;
			}
		}
		return null;
	}

	private static byte[] bytes(final String text) {
		return text.getBytes(StandardCharsets.UTF_8);
	}

	@Override
	public void close() {
		this.server.stop(0);
	}
}
