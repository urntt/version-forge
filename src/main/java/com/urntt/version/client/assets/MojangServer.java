package com.urntt.version.client.assets;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.URL;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;
import org.apache.commons.io.IOUtils;

/**
 * Downloads single files of the newer Minecraft release from where its launcher downloads them. Of the client's jar,
 * which has more than 40 MB, only the bytes of the wanted entry are asked for.
 */
final class MojangServer {
	private static final int CONNECT_TIMEOUT_MILLIS = 15_000;
	private static final int READ_TIMEOUT_MILLIS = 30_000;

	private final String clientUrl;
	private final String objectsUrl;
	private final Proxy proxy;

	/** @param proxy the proxy the launcher started the game with, or {@link Proxy#NO_PROXY} for the system's settings */
	MojangServer(final String clientUrl, final String objectsUrl, final Proxy proxy) {
		this.clientUrl = clientUrl;
		this.objectsUrl = objectsUrl;
		this.proxy = proxy;
	}

	/**
	 * Downloads {@code file}.
	 *
	 * @throws IOException if the server does not answer with exactly this file
	 */
	byte[] download(final NewerFile file) throws IOException {
		byte[] content = file.isInJar() ? this.downloadEntry(file)
				: this.request(this.objectsUrl + "/" + file.object(), null, HttpURLConnection.HTTP_OK, file.size());
		if (!file.matches(content)) {
			throw new IOException("The server's " + file + " is not the expected file");
		}
		return content;
	}

	private byte[] downloadEntry(final NewerFile file) throws IOException {
		String range = "bytes=" + file.offset() + "-" + (file.offset() + file.compressed() - 1);
		byte[] compressed = this.request(this.clientUrl, range, HttpURLConnection.HTTP_PARTIAL, file.compressed());
		// Entries of a jar have no zlib header.
		Inflater inflater = new Inflater(true);
		try {
			inflater.setInput(compressed);
			byte[] content = new byte[file.size()];
			int length = inflater.inflate(content);
			if (length != content.length) {
				throw new IOException("The server's " + file + " is too short");
			}
			return content;
		} catch (DataFormatException e) {
			throw new IOException("The server's " + file + " is damaged", e);
		} finally {
			inflater.end();
		}
	}

	private byte[] request(final String address, final String range, final int expectedStatus, final int length) throws IOException {
		URL url = new URL(address);
		HttpURLConnection connection = (HttpURLConnection) (this.proxy == Proxy.NO_PROXY ? url.openConnection()
				: url.openConnection(this.proxy));
		connection.setConnectTimeout(CONNECT_TIMEOUT_MILLIS);
		connection.setReadTimeout(READ_TIMEOUT_MILLIS);
		connection.setUseCaches(false);
		if (range != null) {
			connection.setRequestProperty("Range", range);
		}
		int status = connection.getResponseCode();
		if (status != expectedStatus) {
			connection.disconnect();
			throw new IOException("The server " + url.getHost() + " answered with the status " + status);
		}
		byte[] content = new byte[length];
		try (InputStream stream = connection.getInputStream()) {
			IOUtils.readFully(stream, content);
		}
		return content;
	}
}
