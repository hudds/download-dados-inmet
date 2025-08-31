package dev.hudsonprojects.geodatainmet;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class EmptyLineRangeTracker{

	private final Map<String, Map<String, Map<Integer, Integer>>> emptyLineMap = new ConcurrentHashMap<>();
	private int lastEmptyLine;
	private int beginEmptyLines;
	private String currentZipFile = "";
	private String currentEntry = "";
	

	public void updateEmptyLinesLog(int lineNumber) {
		if (lineNumber - lastEmptyLine > 1) {
			putBeginEndEmptyLines();
			beginEmptyLines = lineNumber;
		}
		lastEmptyLine = lineNumber;
	}
	
	public EmptyLineRangeTracker resetBeginCurrentEmptyLine() {
		lastEmptyLine = 0;
		beginEmptyLines = 0;
		return this;
	}
	
	public EmptyLineRangeTracker setCurrentEntry(String currentEntry) {
		this.currentEntry = currentEntry;
		return this;
	}
	
	public EmptyLineRangeTracker setCurrentZipFile(String currentZipFile) {
		this.currentZipFile = currentZipFile;
		return this;
	}
	
	public void putUntrackedEmptyLines() {
		if (lastEmptyLine > beginEmptyLines) {
			putBeginEndEmptyLines();
		}
	}
	

	public void putBeginEndEmptyLines() {
		emptyLineMap.computeIfAbsent(currentZipFile, _ -> new HashMap<>())
				.computeIfAbsent(currentEntry, _ -> new HashMap<>()).put(beginEmptyLines + 1, lastEmptyLine + 1);
	}
	
	public Map<Integer, Integer> getEmptyLineRanges(){
		return Optional.ofNullable(emptyLineMap.get(currentZipFile)).map(map -> map.get(currentEntry)).orElse(new HashMap<Integer, Integer>());
	}
	
	public String getCurrentZipFile() {
		return currentZipFile;
	}
	
	public String getCurrentEntry() {
		return currentEntry;
	}
}
