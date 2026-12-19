package com.cozyplug.backend.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeDefinition;
import software.amazon.awssdk.services.dynamodb.model.BillingMode;
import software.amazon.awssdk.services.dynamodb.model.CreateTableRequest;
import software.amazon.awssdk.services.dynamodb.model.DescribeTableRequest;
import software.amazon.awssdk.services.dynamodb.model.KeySchemaElement;
import software.amazon.awssdk.services.dynamodb.model.KeyType;
import software.amazon.awssdk.services.dynamodb.model.ResourceInUseException;
import software.amazon.awssdk.services.dynamodb.model.ResourceNotFoundException;
import software.amazon.awssdk.services.dynamodb.model.ScalarAttributeType;

/**
 * Ensures the local {@code cozyplug-dev-donations} DynamoDB table exists on startup
 * when the {@code dev} profile is active.
 */
@Configuration
@Profile("dev")
public class DynamoDbTableConfig {

    private static final Logger log = LoggerFactory.getLogger(DynamoDbTableConfig.class);
    static final String DONATIONS_TABLE_SUFFIX = "-donations";
    static final String PARTITION_KEY_NAME = "id";

    private final DynamoDbClient dynamoDbClient;
    private final ApplicationProperties applicationProperties;

    public DynamoDbTableConfig(DynamoDbClient dynamoDbClient, ApplicationProperties applicationProperties) {
        this.dynamoDbClient = dynamoDbClient;
        this.applicationProperties = applicationProperties;
    }

    @Bean
    public ApplicationRunner initializeDonationsTable() {
        return args -> ensureDonationsTableExists();
    }

    void ensureDonationsTableExists() {
        System.out.println(">>> Donations table initializer executed!");
        String tableName = applicationProperties.aws().dynamodb().tablePrefix() + DONATIONS_TABLE_SUFFIX;

        if (tableExists(tableName)) {
            log.info("DynamoDB table '{}' already exists; skipping creation.", tableName);
            return;
        }

        createDonationsTable(tableName);
    }

    private boolean tableExists(String tableName) {
        try {
            dynamoDbClient.describeTable(DescribeTableRequest.builder()
                    .tableName(tableName)
                    .build());
            return true;
        } catch (ResourceNotFoundException ex) {
            return false;
        }
    }

    private void createDonationsTable(String tableName) {
        CreateTableRequest request = CreateTableRequest.builder()
                .tableName(tableName)
                .attributeDefinitions(AttributeDefinition.builder()
                        .attributeName(PARTITION_KEY_NAME)
                        .attributeType(ScalarAttributeType.S)
                        .build())
                .keySchema(KeySchemaElement.builder()
                        .attributeName(PARTITION_KEY_NAME)
                        .keyType(KeyType.HASH)
                        .build())
                .billingMode(BillingMode.PAY_PER_REQUEST)
                .build();

        try {
            dynamoDbClient.createTable(request);
            log.info("Created DynamoDB table '{}'.", tableName);
        } catch (ResourceInUseException ex) {
            log.info("DynamoDB table '{}' already exists; skipping creation.", tableName);
        }
    }
}
