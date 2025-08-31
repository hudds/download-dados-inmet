package dev.hudsonprojects.geodatainmet;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Objects;
import java.util.concurrent.BlockingDeque;
import java.util.logging.Level;
import java.util.logging.Logger;

public class FileDownloader {

	private static final String URL_FORMAT = "https://portal.inmet.gov.br/uploads/dadoshistoricos/%d.zip";
	private static final Logger LOGGER = Logger.getLogger(FileDownloader.class.getCanonicalName());

	private final BlockingDeque<File> fileBuffer;
	private final File path;

	private FileDownloader(Builder builder) {
		fileBuffer = Objects.requireNonNull(builder.fileBuffer);
		path = Objects.requireNonNull(builder.path);
	}

	public void downloadFile(int year) {

		var fileUrl = String.format(URL_FORMAT, year);
		var file = new File(path, year + ".zip");
		LOGGER.info("Downloading file from " + fileUrl);
		try (BufferedInputStream in = new BufferedInputStream(new URI(fileUrl).toURL().openStream());
				FileOutputStream fileOutputStream = new FileOutputStream(file)) {
			byte dataBuffer[] = new byte[4096];
			int bytesRead;
			while ((bytesRead = in.read(dataBuffer, 0, 1024)) != -1) {
				fileOutputStream.write(dataBuffer, 0, bytesRead);
			}
		} catch (IOException | URISyntaxException e) {
			LOGGER.log(Level.SEVERE, "Failed to download from " + fileUrl, e);
		}
		if (!file.exists()) {
			LOGGER.log(Level.WARNING, "File " + file.getAbsolutePath() + " not found. Skipping...");
			return;
		}
		fileBuffer.add(file);

	}

	public static final Builder builder() {
		return new Builder();
	}

	public static class Builder {

		private BlockingDeque<File> fileBuffer;
		private File path;

		private Builder() {

		}

		public Builder setFileBuffer(BlockingDeque<File> fileBuffer) {
			this.fileBuffer = fileBuffer;
			return this;
		}


		public Builder setPath(File path) {
			this.path = path;
			return this;
		}

		public FileDownloader build() {
			return new FileDownloader(this);
		}

	}
}
