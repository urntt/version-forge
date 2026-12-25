package com.urntt.version.client.assets;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;
import org.apache.commons.io.IOUtils;

/**
 * Downloads single files of the newer Minecraft release from where its launcher downloads them. Of the client's jar,
 * which has more than 40 MB, only the bytes around the wanted entries are asked for.
 */
final class MojangServer {
	private static final int CONNECT_TIMEOUT_MILLIS = 15_000;
	private static final int READ_TIMEOUT_MILLIS = 30_000;
	/** How many bytes between two entries of the jar are worth downloading to save another request. */
	private static final int SMALL_GAP = 2048;

	private final String clientUrl;
	private final String objectsUrl;
	private final Proxy proxy;

	/** @param proxy the proxy the launcher started the game with, or {@link Proxy#NO_PROXY} for the system's settings */
	MojangServer(final String clientUrl, final String objectsUrl, final Proxy proxy) {
		this.clientUrl = clientUrl;
		this.objectsUrl = objectsUrl;
		this.proxy = proxy;
	}

	/** The {@code files} in lists of those that one request each can get: entries of the jar that are next to each other. */
	static List<List<NewerFile>> group(final Collection<NewerFile> files) {
		List<List<NewerFile>> groups = new ArrayList<>();
		List<NewerFile> entries = new ArrayList<>();
		for (NewerFile file : files) {
			if (file.isInJar()) {
				entries.add(file);
			} else {
				groups.add(Collections.singletonList(file));
			}
		}
		entries.sort(Comparator.comparingInt(NewerFile::offset));
		int end = 0;
		for (NewerFile entry : entries) {
			if (end == 0 || entry.offset() - end > SMALL_GAP) {
				groups.add(new ArrayList<>());
			}
			groups.get(groups.size() - 1).add(entry);
			end = entry.offset() + entry.compressed();
		}
		return groups;
	}

	/**
	 * Downloads {@code files}, one of the lists that {@link #group} makes.
	 *
	 * @throws IOException if the server does not answer with exactly these files
	 */
	Map<NewerFile, byte[]> download(final List<NewerFile> files) throws IOException {
		NewerFile first = files.get(0);
		NewerFile last = files.get(files.size() - 1);
		Map<NewerFile, byte[]> contents = new LinkedHashMap<>();
		if (first.isInJar()) {
			int length = last.offset() + last.compressed() - first.offset();
			String range = "bytes=" + first.offset() + "-" + (first.offset() + length - 1);
			byte[] part = this.request(this.clientUrl, range, HttpURLConnection.HTTP_PARTIAL, length);
			for (NewerFile file : files) {
				contents.put(file, inflate(file, part, file.offset() - first.offset()));
			}
		} else {
			contents.put(first, this.request(this.objectsUrl + "/" + first.object(), null, HttpURLConnection.HTTP_OK, first.size()));
		}
		for (Map.Entry<NewerFile, byte[]> file : contents.entrySet()) {
			if (!file.getKey().matches(file.getValue())) {
				throw new IOException("The server's " + file.getKey() + " is not the expected file");
			}
		}
		return contents;
	}

	private static byte[] inflate(final NewerFile file, final byte[] part, final int start) throws IOException {
		// Entries of a jar have no zlib header.
		Inflater inflater = new Inflater(true);
		try {
			inflater.setInput(part, start, file.compressed());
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
