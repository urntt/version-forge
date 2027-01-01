package com.urntt.version.client.assets;

/**
 * A sound, a texture, or a language of the newer Minecraft release that a feature uses: what its content has to be, and
 * where to find it. Textures and American English are entries of the client's jar; the others are objects of the asset
 * index, stored under their hash.
 */
public final class NewerFile {
	private final String path;
	private final String sha1;
	private final int size;
	private final int offset;
	private final int compressed;

	/**
	 * @param path the path below {@code assets/minecraft} in the newer release, and below {@code assets/version} here
	 * @param offset where the compressed content starts in the client's jar; 0 for an object of the asset index
	 * @param compressed how many bytes the compressed content has in the client's jar; 0 for an object of the asset index
	 */
	NewerFile(final String path, final String sha1, final int size, final int offset, final int compressed) {
		this.path = path;
		this.sha1 = sha1;
		this.size = size;
		this.offset = offset;
		this.compressed = compressed;
	}

	public String path() {
		return this.path;
	}

	/** Whether the file is an entry of the client's jar, and otherwise an object of the asset index. */
	boolean isInJar() {
		return this.compressed > 0;
	}

	/** The file's name in the client's jar. */
	String jarEntry() {
		return "assets/minecraft/" + this.path;
	}

	/** The file's place among the objects of the asset index, on Mojang's server as in the launcher's folder. */
	String object() {
		return this.sha1.substring(0, 2) + "/" + this.sha1;
	}

	int size() {
		return this.size;
	}

	int offset() {
		return this.offset;
	}

	int compressed() {
		return this.compressed;
	}

	/** Whether {@code content} is exactly this file. */
	boolean matches(final byte[] content) {
		return content.length == this.size && Hashes.sha1(content).equals(this.sha1);
	}

	@Override
	public String toString() {
		return this.path;
	}
}
