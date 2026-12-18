package com.cozyplug.backend.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;

class DynamoDbConfigTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(PropertiesTestConfig.class, DynamoDbConfig.class)
            .withPropertyValues(
                    "app.name=cozyplug-backend",
                    "app.version=0.1.0-SNAPSHOT",
                    "app.environment=test",
                    "app.cors.allowed-origins=http://localhost:5173",
                    "app.aws.region=ap-south-1",
                    "app.aws.dynamodb.table-prefix=cozyplug-test"
            );

    @Test
    void devProfileUsesLocalEndpointAndDummyCredentials() {
        contextRunner
                .withPropertyValues(
                        "spring.profiles.active=dev",
                        "app.aws.dynamodb.endpoint=http://localhost:8000",
                        "app.aws.dynamodb.access-key=local",
                        "app.aws.dynamodb.secret-key=local"
                )
                .run(context -> {
                    assertThat(context).hasSingleBean(DynamoDbClient.class);
                    DynamoDbClient client = context.getBean(DynamoDbClient.class);
                    var config = client.serviceClientConfiguration();

                    assertThat(config.region()).isEqualTo(Region.AP_SOUTH_1);
                    assertThat(config.endpointOverride()).contains(URI.create("http://localhost:8000"));
                    assertThat(config.credentialsProvider()).isInstanceOf(StaticCredentialsProvider.class);

                    var credentials = config.credentialsProvider().resolveIdentity().join();
                    assertThat(credentials.accessKeyId()).isEqualTo("local");
                    assertThat(credentials.secretAccessKey()).isEqualTo("local");
                });
    }

    @Test
    void regionIsConfigurable() {
        contextRunner
                .withPropertyValues(
                        "spring.profiles.active=dev",
                        "app.aws.region=eu-west-1",
                        "app.aws.dynamodb.endpoint=http://localhost:8000",
                        "app.aws.dynamodb.access-key=local",
                        "app.aws.dynamodb.secret-key=local"
                )
                .run(context -> {
                    assertThat(context).hasSingleBean(DynamoDbClient.class);
                    DynamoDbClient client = context.getBean(DynamoDbClient.class);
                    assertThat(client.serviceClientConfiguration().region()).isEqualTo(Region.EU_WEST_1);
                });
    }

    @Test
    void devProfileFailsFastWhenEndpointIsMissing() {
        contextRunner
                .withPropertyValues(
                        "spring.profiles.active=dev",
                        "app.aws.dynamodb.access-key=local",
                        "app.aws.dynamodb.secret-key=local"
                )
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .hasRootCauseInstanceOf(IllegalStateException.class)
                            .hasRootCauseMessage(
                                    "app.aws.dynamodb.endpoint must be configured when the 'dev' profile is active.");
                });
    }

    @Test
    void devProfileFailsFastWhenEndpointSetWithoutCredentials() {
        contextRunner
                .withPropertyValues(
                        "spring.profiles.active=dev",
                        "app.aws.dynamodb.endpoint=http://localhost:8000"
                )
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .hasRootCauseInstanceOf(IllegalStateException.class)
                            .hasRootCauseMessage(
                                    "Local DynamoDB access-key and secret-key must be configured when endpoint is set.");
                });
    }

    @Test
    void prodProfileUsesDefaultCredentialsWithoutEndpointOverride() {
        contextRunner
                .withPropertyValues("spring.profiles.active=prod")
                .run(context -> {
                    assertThat(context).hasSingleBean(DynamoDbClient.class);
                    DynamoDbClient client = context.getBean(DynamoDbClient.class);
                    var config = client.serviceClientConfiguration();

                    assertThat(config.region()).isEqualTo(Region.AP_SOUTH_1);
                    assertThat(config.endpointOverride()).isEmpty();
                    assertThat(config.credentialsProvider()).isInstanceOf(DefaultCredentialsProvider.class);
                });
    }

    @Test
    void prodProfileRejectsLocalEndpointOverride() {
        contextRunner
                .withPropertyValues(
                        "spring.profiles.active=prod",
                        "app.aws.dynamodb.endpoint=http://localhost:8000"
                )
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .hasRootCauseInstanceOf(IllegalStateException.class)
                            .hasRootCauseMessage(
                                    "Local DynamoDB endpoint override is not allowed when the 'prod' profile is active.");
                });
    }

    @Test
    void prodProfileRejectsStaticCredentials() {
        contextRunner
                .withPropertyValues(
                        "spring.profiles.active=prod",
                        "app.aws.dynamodb.access-key=local",
                        "app.aws.dynamodb.secret-key=local"
                )
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .hasRootCauseInstanceOf(IllegalStateException.class)
                            .hasRootCauseMessage(
                                    "Static DynamoDB credentials are not allowed when the 'prod' profile is active.");
                });
    }

    @Configuration
    @EnableConfigurationProperties(ApplicationProperties.class)
    static class PropertiesTestConfig {
    }
}
