package com.cozyplug.backend;

import com.cozyplug.backend.config.ApplicationProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class BackendApplicationTests {

	@Autowired
	private ApplicationProperties applicationProperties;

	@Test
	void contextLoads() {
		assertThat(applicationProperties.name()).isEqualTo("cozyplug-backend");
		assertThat(applicationProperties.aws().region()).isNotBlank();
		assertThat(applicationProperties.aws().dynamodb().tablePrefix()).isNotBlank();
	}

}
