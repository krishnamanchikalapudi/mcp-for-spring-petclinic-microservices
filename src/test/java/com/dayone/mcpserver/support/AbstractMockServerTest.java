package com.dayone.mcpserver.support;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;

/**
 * Base class providing a lifecycle-managed {@link MockPetclinicServer} for unit
 * tests.
 */
public abstract class AbstractMockServerTest {

	protected static MockPetclinicServer server;

	@BeforeAll
	static void startMockServer() {
		server = new MockPetclinicServer();
	}

	@AfterAll
	static void stopMockServer() {
		if (server != null) {
			server.close();
			server = null;
		}
	}
}
