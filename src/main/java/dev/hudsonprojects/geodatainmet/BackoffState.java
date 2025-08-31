package dev.hudsonprojects.geodatainmet;

public class BackoffState {
	
	private final long initialWaitTime;
	private final long maxWaitTime;
	private long waitTime;
	
	
	public BackoffState(long maxWaitTime, long initialWaitTime) {
		this.initialWaitTime = initialWaitTime;
		this.maxWaitTime = maxWaitTime;
		resetWaitTime();
	}
	
	public long getWaitTime() {
		return waitTime;
	}
	
	public void resetWaitTime() {
		waitTime = initialWaitTime;
	}
	
	public long increaseWaitTimeByFactor(double factor) {
		this.waitTime = (long) Math.min(maxWaitTime, waitTime * factor);
		return this.waitTime;
	}

}
