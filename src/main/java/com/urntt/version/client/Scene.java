package com.urntt.version.client;

import com.urntt.version.feature.Choices;
import java.util.Objects;

/**
 * Where the player currently is, as far as the multiplayer rules are concerned.
 */
public final class Scene {
	public enum Kind {
		/** Not in a world, for example on the title screen. */
		NONE,
		/** A world hosted by this client, including one opened to LAN. */
		SINGLEPLAYER,
		/** A remote server: a dedicated server, another player's LAN world, or a Realm. */
		MULTIPLAYER
	}

	public static final Scene NONE = new Scene(Kind.NONE, null, null);
	public static final Scene SINGLEPLAYER = new Scene(Kind.SINGLEPLAYER, null, null);

	private final Kind kind;
	private final String address;
	private final Choices expected;

	private Scene(final Kind kind, final String address, final Choices expected) {
		this.kind = kind;
		this.address = address;
		this.expected = expected;
	}

	/**
	 * Returns a remote server scene.
	 *
	 * @param address the address the player connected to, or {@code null} if it is unknown
	 */
	public static Scene multiplayer(final String address) {
		return new Scene(Kind.MULTIPLAYER, address, null);
	}

	/**
	 * Returns the scene of a remote server that takes this client for one of another version, because a mod translates
	 * between them.
	 *
	 * @param address  the address the player connected to, or {@code null} if it is unknown
	 * @param protocol the protocol version the server speaks
	 */
	public static Scene translated(final String address, final int protocol) {
		return new Scene(Kind.MULTIPLAYER, address, Choices.expectedAt(protocol));
	}

	public Kind kind() {
		return this.kind;
	}

	/** The address of a {@link Kind#MULTIPLAYER} scene, or {@code null} if it is unknown or not multiplayer. */
	public String address() {
		return this.address;
	}

	/** What the server expects of a client of its own version, or {@code null} if it knows that this client runs 1.8.9. */
	public Choices expected() {
		return this.expected;
	}

	@Override
	public boolean equals(final Object other) {
		if (this == other) {
			return true;
		}
		if (!(other instanceof Scene)) {
			return false;
		}
		Scene scene = (Scene) other;
		return this.kind == scene.kind && Objects.equals(this.address, scene.address) && Objects.equals(this.expected, scene.expected);
	}

	@Override
	public int hashCode() {
		return Objects.hash(this.kind, this.address, this.expected);
	}

	@Override
	public String toString() {
		return this.kind == Kind.MULTIPLAYER ? "Multiplayer[" + this.address + "]" : this.kind.name();
	}
}
