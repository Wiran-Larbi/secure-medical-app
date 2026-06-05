package com.microservices.app;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AppApplicationTests {

	@Test
	void applicationClassExists() {
		assertThat(AppApplication.class).isNotNull();
	}

}
