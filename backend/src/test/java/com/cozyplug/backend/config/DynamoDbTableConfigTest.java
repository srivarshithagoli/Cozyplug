package com.cozyplug.backend.config;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.BillingMode;
import software.amazon.awssdk.services.dynamodb.model.CreateTableRequest;
import software.amazon.awssdk.services.dynamodb.model.CreateTableResponse;
import software.amazon.awssdk.services.dynamodb.model.DescribeTableRequest;
import software.amazon.awssdk.services.dynamodb.model.DescribeTableResponse;
import software.amazon.awssdk.services.dynamodb.model.KeyType;
import software.amazon.awssdk.services.dynamodb.model.ResourceInUseException;
import software.amazon.awssdk.services.dynamodb.model.ResourceNotFoundException;
import software.amazon.awssdk.services.dynamodb.model.ScalarAttributeType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DynamoDbTableConfigTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(TestSupportConfig.class, DynamoDbTableConfig.class)
            .withPropertyValues(
                    "app.name=cozyplug-backend",
                    "app.version=0.1.0-SNAPSHOT",
                    "app.environment=dev",
                    "app.cors.allowed-origins=http://localhost:5173",
                    "app.aws.region=ap-south-1",
                    "app.aws.dynamodb.table-prefix=cozyplug-dev"
            );

    @Test
    void devProfileCreatesDonationsTableWhenMissing() {
        contextRunner
                .withPropertyValues("spring.profiles.active=dev")
                .run(context -> {
                    assertThat(context).hasSingleBean(ApplicationRunner.class);
                    DynamoDbClient client = context.getBean(DynamoDbClient.class);
                    when(client.describeTable(any(DescribeTableRequest.class)))
                            .thenThrow(ResourceNotFoundException.builder().message("not found").build());
                    when(client.createTable(any(CreateTableRequest.class)))
                            .thenReturn(CreateTableResponse.builder().build());

                    context.getBean(ApplicationRunner.class).run(null);

                    ArgumentCaptor<CreateTableRequest> captor = ArgumentCaptor.forClass(CreateTableRequest.class);
                    verify(client).createTable(captor.capture());

                    CreateTableRequest request = captor.getValue();
                    assertThat(request.tableName()).isEqualTo("cozyplug-dev-donations");
                    assertThat(request.billingMode()).isEqualTo(BillingMode.PAY_PER_REQUEST);
                    assertThat(request.attributeDefinitions()).hasSize(1);
                    assertThat(request.attributeDefinitions().get(0).attributeName()).isEqualTo("id");
                    assertThat(request.attributeDefinitions().get(0).attributeType()).isEqualTo(ScalarAttributeType.S);
                    assertThat(request.keySchema()).hasSize(1);
                    assertThat(request.keySchema().get(0).attributeName()).isEqualTo("id");
                    assertThat(request.keySchema().get(0).keyType()).isEqualTo(KeyType.HASH);
                });
    }

    @Test
    void devProfileSkipsCreationWhenTableAlreadyExists() {
        contextRunner
                .withPropertyValues("spring.profiles.active=dev")
                .run(context -> {
                    DynamoDbClient client = context.getBean(DynamoDbClient.class);
                    when(client.describeTable(any(DescribeTableRequest.class)))
                            .thenReturn(DescribeTableResponse.builder().build());

                    context.getBean(ApplicationRunner.class).run(null);

                    verify(client, never()).createTable(any(CreateTableRequest.class));
                });
    }

    @Test
    void devProfileIgnoresResourceInUseDuringCreate() {
        contextRunner
                .withPropertyValues("spring.profiles.active=dev")
                .run(context -> {
                    DynamoDbClient client = context.getBean(DynamoDbClient.class);
                    when(client.describeTable(any(DescribeTableRequest.class)))
                            .thenThrow(ResourceNotFoundException.builder().message("not found").build());
                    when(client.createTable(any(CreateTableRequest.class)))
                            .thenThrow(ResourceInUseException.builder().message("already exists").build());

                    context.getBean(ApplicationRunner.class).run(null);

                    verify(client).createTable(any(CreateTableRequest.class));
                });
    }

    @Test
    void prodProfileDoesNotRegisterTableInitializer() {
        contextRunner
                .withPropertyValues("spring.profiles.active=prod")
                .run(context -> assertThat(context).doesNotHaveBean(DynamoDbTableConfig.class));
    }

    @Configuration
    @EnableConfigurationProperties(ApplicationProperties.class)
    static class TestSupportConfig {

        @Bean
        DynamoDbClient dynamoDbClient() {
            return mock(DynamoDbClient.class);
        }
    }
}
