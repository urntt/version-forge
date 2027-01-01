package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.client.assets.NewerAssetsAccess;

/** Downloads the newer release's textures and sounds that are missing. */
final class NewerAssetsDownload {
	private static final int ATTEMPTS = 3;

	private NewerAssetsDownload() {
	}

	static void run(final ClientGameTestContext context) {
		for (int attempt = 1; !context.computeOnClient(client -> NewerAssetsAccess.missing()).isEmpty(); attempt++) {
			check(attempt <= ATTEMPTS, "the download should work, see the log for the reason");
			long start = System.nanoTime();
			context.runOnClient(client -> NewerAssetsAccess.startDownload());
			// Mojang's server can be slow, so it may take as long as more files keep coming.
			while (!context.computeOnClient(client -> NewerAssetsAccess.isDownloadOver())) {
				int got = context.computeOnClient(client -> NewerAssetsAccess.downloaded());
				context.waitFor("more than " + got + " files of the download",
						client -> NewerAssetsAccess.isDownloadOver() || NewerAssetsAccess.downloaded() > got);
			}
			LOGGER.info("Downloading the newer textures and sounds took {} ms", (System.nanoTime() - start) / 1_000_000);
		}
	}
}
