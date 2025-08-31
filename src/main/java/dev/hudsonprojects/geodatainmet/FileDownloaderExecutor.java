package dev.hudsonprojects.geodatainmet;

import java.io.File;
import java.util.Objects;
import java.util.concurrent.BlockingDeque;
import java.util.concurrent.LinkedBlockingDeque;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

public class FileDownloaderExecutor {

	private final int numThreads;
	private final int firstYear;
	private final int lastYear;
	private final BlockingDeque<File> fileBuffer;
	private final ExecutionState executionState;
	private final File path;

	private final BlockingDeque<Integer> yearQueue = new LinkedBlockingDeque<>();

	private FileDownloaderExecutor(Builder builder) {
		firstYear = builder.firstYear;
		lastYear = builder.lastYear;
		fileBuffer = Objects.requireNonNull(builder.fileBuffer);
		executionState = Objects.requireNonNull(builder.executionState);
		path = Objects.requireNonNull(builder.path);
		numThreads = Math.max(1, builder.numThreads);
	}

	public void startDownload() {
		var fileDownloader = FileDownloader.builder().setFileBuffer(fileBuffer).setPath(path).build();
		yearQueue.clear();
		IntStream.rangeClosed(firstYear, lastYear).forEach(yearQueue::add);
		for (int i = 0; i < numThreads; i++) {
			executionState.run();
			new Thread(() -> consumeYearQueue(fileDownloader)).start();
		}

	}

	private void consumeYearQueue(FileDownloader fileDownloader) {
		try {
			while (!yearQueue.isEmpty()) {
				Integer year = yearQueue.poll();
				if (year != null) {
					fileDownloader.downloadFile(year);
				}
			}
		} finally {
			executionState.stop();
		}
	}

	public static final Builder builder() {
		return new Builder();
	}

	public static class Builder {

		private int firstYear;
		private int lastYear;
		private BlockingDeque<File> fileBuffer;
		private ExecutionState executionState;
		private File path;

		private int numThreads;

		private Builder() {

		}

		public Builder setFirstYear(int firstYear) {
			this.firstYear = firstYear;
			return this;
		}

		public Builder setLastYear(int lastYear) {
			this.lastYear = lastYear;
			return this;
		}

		public Builder setFileBuffer(BlockingDeque<File> fileBuffer) {
			this.fileBuffer = fileBuffer;
			return this;
		}

		public Builder setExecutionState(ExecutionState executionState) {
			this.executionState = executionState;
			return this;
		}

		public Builder setPath(File path) {
			this.path = path;
			return this;
		}

		public Builder setNumThreads(int numThreads) {
			this.numThreads = numThreads;
			return this;
		}

		public FileDownloaderExecutor build() {
			return new FileDownloaderExecutor(this);
		}

	}

}
