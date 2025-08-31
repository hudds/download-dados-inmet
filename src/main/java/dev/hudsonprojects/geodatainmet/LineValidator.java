package dev.hudsonprojects.geodatainmet;

import java.util.logging.Level;
import java.util.logging.Logger;

public class LineValidator {
	
	private static final Logger LOGGER = Logger.getLogger(LineReader.class.getCanonicalName());
	
	
	public boolean isLineValid(int lineNumber, String line, EmptyLineRangeTracker emptyLineRangeTracker) {
		var cols = line.split(";", -1);
		if (cols.length != 27) {
			LOGGER.log(Level.SEVERE, "Invalid line: " + lineNumber);
			return false;
		}
		if (isDataEmpty(cols)) {
			updateEmptyLinesIfNotNull(lineNumber, emptyLineRangeTracker);
			return false;
		}
		return true;
	}

	private void updateEmptyLinesIfNotNull(int lineNumber, EmptyLineRangeTracker emptyLineRangeTracker) {
		if(emptyLineRangeTracker != null) {
			emptyLineRangeTracker.updateEmptyLinesLog(lineNumber);
		}
	}

	private boolean isDataEmpty(String[] cols) {
		for (int i = 9; i < cols.length; i++) {
			var col = cols[i];
			if (!col.isBlank() && !col.equals("-9999") && !col.equals("NaN")) {
				return false;
			}
			i++;
		}
		return true;
	}

}
