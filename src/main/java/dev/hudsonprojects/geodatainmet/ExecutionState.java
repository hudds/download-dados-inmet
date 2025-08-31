package dev.hudsonprojects.geodatainmet;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;

public class ExecutionState {
	
	private static final Logger LOGGER = Logger.getLogger(ExecutionState.class.getCanonicalName());
	
	private final AtomicInteger runningSemaphore = new AtomicInteger(0);
	private final AtomicBoolean error = new AtomicBoolean(false);
	
	
	private int incrementNonNegativeValue(int current, int increment) {
			return Math.max(0, current + increment);
	}
	
	public synchronized void run() {
		runningSemaphore.accumulateAndGet(1, this::incrementNonNegativeValue);
		error.set(false);
	}
	
	public synchronized void emitError() {
		runningSemaphore.set(0);
		error.set(true);
	}
	
	public void stop() {
		runningSemaphore.accumulateAndGet(-1, this::incrementNonNegativeValue);
		if(runningSemaphore.get() <= 0) {
			LOGGER.info("Stopping...");
		}
	}
	
	public boolean isRunning() {
		return runningSemaphore.get() > 0 && !isError();
	}
	
	public boolean isError() {
		return error.get();
	}
}
