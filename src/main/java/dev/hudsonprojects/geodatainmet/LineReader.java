package dev.hudsonprojects.geodatainmet;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.Enumeration;
import java.util.Objects;
import java.util.Scanner;
import java.util.concurrent.BlockingDeque;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public class LineReader {

	private static final Logger LOGGER = Logger.getLogger(LineReader.class.getCanonicalName());
	private static final int METADATA_LINES = 8;
	private final EmptyLineRangeTracker emptyLineRangeTracker = new EmptyLineRangeTracker();
	private final EmptyLineRangeLogger emptyLineRangeLogger = new EmptyLineRangeLogger(emptyLineRangeTracker);

	private final ExecutionState executionState;
	private final BlockingDeque<File> sourceFileBuffer;
	private final BlockingDeque<String> outputLineBuffer;
	private final long initialWaitTime;
	private final long maxWaitTime;
	private final LineValidator lineValidator = new LineValidator();

	private LineReader(Builder builder) {
		
		executionState = Objects.requireNonNull(builder.executionState);
		sourceFileBuffer = Objects.requireNonNull(builder.sourceFileBuffer);
		outputLineBuffer = Objects.requireNonNull(builder.outputLineBuffer); 
		initialWaitTime = Math.max(builder.initialWaitTime, 0);
		maxWaitTime = Math.max(builder.maxWaitTime, 0);
	}

	public void readLines() {
		var backoffState = new BackoffState(maxWaitTime, initialWaitTime);
		while ((executionState.isRunning() || !sourceFileBuffer.isEmpty()) && !executionState.isError()) {
			try {
				File file = sourceFileBuffer.poll(backoffState.getWaitTime(), TimeUnit.MILLISECONDS);
				if (file != null) {
					emptyLineRangeTracker.setCurrentZipFile(file.getName());
					processZipFile(file);
					backoffState.resetWaitTime();
				} else {
					LOGGER.info("Waiting files from buffer...");
					backoffState.increaseWaitTimeByFactor(1.5);
				}
			} catch (InterruptedException e) {
				LOGGER.log(Level.SEVERE, "File Buffer Reader thread was interrupted");
				Thread.currentThread().interrupt();
				executionState.emitError();
			}
		}
	}

	private void processZipFile(File zipFilePath) {
		try (ZipFile zipFile = new ZipFile(zipFilePath)) {
			Enumeration<? extends ZipEntry> entries = zipFile.entries();
			while (entries.hasMoreElements() && !executionState.isError()) {
				ZipEntry entry = entries.nextElement();
				emptyLineRangeTracker.setCurrentEntry(entry.getName());
				emptyLineRangeTracker.resetBeginCurrentEmptyLine();
				processZipEntry(zipFile, entry);
				emptyLineRangeLogger.logEmptyLines();
			}
		} catch (IOException e) {
			LOGGER.log(Level.SEVERE, "Failed to process file: " + zipFilePath, e);
		}
	}

	private void processZipEntry(ZipFile zipFile, ZipEntry entry) throws IOException {
		if (!entry.isDirectory()) {
			LOGGER.info("Processing entry: " + entry.getName());

			try (InputStream inputStream = zipFile.getInputStream(entry); Scanner scanner = new Scanner(inputStream)) {
				readLines(scanner);
			}
		} else {
			LOGGER.info("Entry: " + entry.getName() + " is a directory. Skipping...");
		}
	}

	private void readLines(Scanner scanner) {
		int lineNumber = 0;
		StringBuilder lineBuilder = new StringBuilder();
		while (scanner.hasNextLine() && !executionState.isError()) {
			String line = scanner.nextLine();
			processLine(lineNumber, lineBuilder, line);
			lineNumber++;
		}
	}

	private void processLine(int lineNumber, StringBuilder lineBuilder, String line) {
		if (lineNumber < METADATA_LINES) {
			if (lineNumber < 7) {
				lineBuilder.append(line.split("\\:\\;")[1]).append(";");
			}
		} else {
			line = lineBuilder + line;
			validateAndAddLineToBuffer(lineNumber, line);
		}
	}

	private void validateAndAddLineToBuffer(int lineNumber, String line) {
		if (lineValidator.isLineValid(lineNumber, line, emptyLineRangeTracker)) {
			outputLineBuffer.push(line);
		}
	}

	public static Builder builder() {
		return new Builder();
	}

	public static class Builder {
		private int maxWaitTime = 1000;
		private int initialWaitTime = 100;
		private ExecutionState executionState;
		private BlockingDeque<File> sourceFileBuffer;
		private BlockingDeque<String> outputLineBuffer;
		
		private Builder() {}

		public Builder setExecutionState(ExecutionState executionState) {
			this.executionState = executionState;
			return this;
		}

		public Builder setSourceFileBuffer(BlockingDeque<File> sourceFileBuffer) {
			this.sourceFileBuffer = sourceFileBuffer;
			return this;
		}

		public Builder setOutputLineBuffer(BlockingDeque<String> outputLineBuffer) {
			this.outputLineBuffer = outputLineBuffer;
			return this;
		}
		
		

		public Builder setMaxWaitTime(int maxWaitTime) {
			this.maxWaitTime = maxWaitTime;
			return this;
		}

		public Builder setInitialWaitTime(int initialWaitTime) {
			this.initialWaitTime = initialWaitTime;
			return this;
		}

		public LineReader build() {
			return new LineReader(this);
		}

	}

}
