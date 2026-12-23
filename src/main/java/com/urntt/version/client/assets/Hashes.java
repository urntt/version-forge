package com.urntt.version.client.assets;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

final class Hashes {
	private Hashes() {
	}

	/** The SHA-1 of {@code content} in lowercase hexadecimal digits, as Mojang's files give it. */
	static String sha1(final byte[] content) {
		byte[] hash;
		try {
			hash = MessageDigest.getInstance("SHA-1").digest(content);
		} catch (NoSuchAlgorithmException e) {
			// Every Java platform has it.
			throw new IllegalStateException(e);
		}
		StringBuilder digits = new StringBuilder(2 * hash.length);
		for (byte part : hash) {
			digits.append(Character.forDigit(part >> 4 & 0xF, 16)).append(Character.forDigit(part & 0xF, 16));
		}
		return digits.toString();
	}
}
