package dev.hudsonprojects.geodatainmet;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Objects;
import java.util.concurrent.BlockingDeque;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

public class FileLineWriter {

	private static final Logger LOGGER = Logger.getLogger(FileLineWriter.class.getCanonicalName());
	
	private final ExecutionState executionState;
	private final File targetFile;
	private final long initialWaitTime;
	private final long maxWaitTime;
	private final String header;
	private final BlockingDeque<String> sourceBuffer;
	
	private FileLineWriter(Builder builder) {
		this.executionState = Objects.requireNonNull(builder.executionState);
		this.targetFile = Objects.requireNonNull(builder.targetFile);
		this.initialWaitTime = Math.max(0, builder.initialWaitTime);
		this.maxWaitTime = Math.max(0, builder.maxWaitTime);
		this.header = Objects.requireNonNull(builder.header);
		this.sourceBuffer = Objects.requireNonNull(builder.sourceBuffer);
	}
	
	
	public void writeLines() {
		boolean first = true;
		var backoffState = new BackoffState(maxWaitTime, initialWaitTime);
		try (var fileWriter = new FileWriter(targetFile, true);
				var bufferedWriter = new BufferedWriter(fileWriter);
				var writer = new PrintWriter(bufferedWriter)) {
			while ((executionState.isRunning() || !sourceBuffer.isEmpty()) && !executionState.isError()) {
				String line = sourceBuffer.poll(backoffState.getWaitTime(), TimeUnit.MILLISECONDS);
				if (line == null) {
					LOGGER.info("Waiting for lines from buffer...");
					backoffState.increaseWaitTimeByFactor(1.5);
					continue;
				}
				backoffState.resetWaitTime();
				if (first) {
					writer.append(header);
					writer.append(System.lineSeparator());
					first = false;
				}

				writer.append(line);
				writer.append(System.lineSeparator());

			}
		} catch (InterruptedException e) {
			LOGGER.log(Level.SEVERE, "Line Buffer Reader thread was interrupted");
			executionState.emitError();
			Thread.currentThread().interrupt();
		} catch (IOException e) {
			LOGGER.log(Level.SEVERE, "Failed to write on file " + targetFile.getAbsolutePath(), e);
		}
	}
	
	
	
	public static Builder builder() {
		return new Builder();
	}
	
	public static class Builder{
		private BlockingDeque<String> sourceBuffer;
		
		private String header;
		private File targetFile;
		private ExecutionState executionState;
		private long initialWaitTime = 100;
		private long maxWaitTime = 1000;
		
		private Builder() {}
		
		public Builder setSourceBuffer(BlockingDeque<String> sourceBuffer) {
			this.sourceBuffer = sourceBuffer;
			return this;
		}
		public Builder setHeader(String header) {
			this.header = header;
			return this;
		}
		public Builder setTargetFile(File targetFile) {
			this.targetFile = targetFile;
			return this;
		}
		public Builder setExecutionState(ExecutionState executionState) {
			this.executionState = executionState;
			return this;
		}
		public Builder setInitialWaitTime(long initialWaitTime) {
			this.initialWaitTime = initialWaitTime;
			return this;
		}
		public Builder setMaxWaitTime(long maxWaitTime) {
			this.maxWaitTime = maxWaitTime;
			return this;
		}
		
		
		public FileLineWriter build() {
			return new FileLineWriter(this);
		}
		
		
	}
}
