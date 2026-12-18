package com.cozyplug.backend;

import com.cozyplug.backend.config.ApplicationProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class BackendApplicationTests {

	@Autowired
	private ApplicationProperties applicationProperties;

	@Autowired
	private DynamoDbClient dynamoDbClient;

	@Test
	void contextLoads() {
		assertThat(applicationProperties.name()).isEqualTo("cozyplug-backend");
		assertThat(applicationProperties.aws().region()).isEqualTo("ap-south-1");
		assertThat(applicationProperties.aws().dynamodb().tablePrefix()).isEqualTo("cozyplug-dev");
		assertThat(dynamoDbClient.serviceClientConfiguration().region()).isEqualTo(Region.AP_SOUTH_1);
		assertThat(dynamoDbClient.serviceClientConfiguration().endpointOverride())
				.contains(URI.create("http://localhost:8000"));
	}

}
