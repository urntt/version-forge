package com.urntt.version.client;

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

	public static final Scene NONE = new Scene(Kind.NONE, null);
	public static final Scene SINGLEPLAYER = new Scene(Kind.SINGLEPLAYER, null);

	private final Kind kind;
	private final String address;

	private Scene(final Kind kind, final String address) {
		this.kind = kind;
		this.address = address;
	}

	/**
	 * Returns a remote server scene.
	 *
	 * @param address the address the player connected to, or {@code null} if it is unknown
	 */
	public static Scene multiplayer(final String address) {
		return new Scene(Kind.MULTIPLAYER, address);
	}

	public Kind kind() {
		return this.kind;
	}

	/** The address of a {@link Kind#MULTIPLAYER} scene, or {@code null} if it is unknown or not multiplayer. */
	public String address() {
		return this.address;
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
		return this.kind == scene.kind && Objects.equals(this.address, scene.address);
	}

	@Override
	public int hashCode() {
		return Objects.hash(this.kind, this.address);
	}

	@Override
	public String toString() {
		return this.kind == Kind.MULTIPLAYER ? "Multiplayer[" + this.address + "]" : this.kind.name();
	}
}
