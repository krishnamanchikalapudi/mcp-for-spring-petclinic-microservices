package com.dayone.mcpserver.support;

import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.launcher.TestExecutionListener;
import org.junit.platform.launcher.TestIdentifier;
import org.junit.platform.launcher.TestPlan;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Prints a concise scenario execution summary at the end of every JUnit
 * Platform run (including {@code mvn clean install} and {@code mvn test}).
 */
public class TestSummaryListener implements TestExecutionListener {

	private final AtomicInteger totalExecuted = new AtomicInteger();
	private final AtomicInteger successCount = new AtomicInteger();
	private final AtomicInteger failCount = new AtomicInteger();
	private final AtomicInteger skippedCount = new AtomicInteger();

	@Override
	public void testPlanExecutionStarted(TestPlan testPlan) {
		totalExecuted.set(0);
		successCount.set(0);
		failCount.set(0);
		skippedCount.set(0);
	}

	@Override
	public void executionSkipped(TestIdentifier testIdentifier, String reason) {
		if (testIdentifier.isTest()) {
			skippedCount.incrementAndGet();
		}
	}

	@Override
	public void executionFinished(TestIdentifier testIdentifier, TestExecutionResult result) {
		if (!testIdentifier.isTest()) {
			return;
		}
		totalExecuted.incrementAndGet();
		switch (result.getStatus()) {
			case SUCCESSFUL -> successCount.incrementAndGet();
			case FAILED -> failCount.incrementAndGet();
			case ABORTED -> skippedCount.incrementAndGet();
		}
	}

	@Override
	public void testPlanExecutionFinished(TestPlan testPlan) {
		System.out.printf("""

				==================================================
				 TEST REPORT SUMMARY
				--------------------------------------------------
				 Total Scenarios Executed : %d
				 Success Count            : %d
				 Fail Count               : %d
				 Skipped Count            : %d
				==================================================
				""", totalExecuted.get(), successCount.get(), failCount.get(), skippedCount.get());
		System.out.flush();
	}
}
