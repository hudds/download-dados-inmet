package dev.hudsonprojects.geodatainmet;
import java.util.logging.Logger;

public class EmptyLineRangeLogger {
	private static final Logger LOGGER = Logger.getLogger(EmptyLineRangeLogger.class.getCanonicalName());

	private final EmptyLineRangeTracker tracker;

	public EmptyLineRangeLogger(EmptyLineRangeTracker tracker) {
		this.tracker = tracker;
	}

	public void logEmptyLines() {
		tracker.putUntrackedEmptyLines();
		tracker.getEmptyLineRanges().forEach((begin, end) -> {
			LOGGER.warning("Empty lines on file: " + tracker.getCurrentZipFile() + "/" + tracker.getCurrentEntry()
					+ " Line range: " + begin + ", " + end);
		});

	}
	
}
