package com.cozyplug.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClientBuilder;

import java.time.Clock;
import java.net.URI;

/**
 * Configures the AWS SDK v2 {@link DynamoDbClient} bean.
 *
 * <p>The {@code dev} profile strictly requires DynamoDB Local ({@code app.aws.dynamodb.endpoint})
 * and dummy local credentials, and never falls back to {@link DefaultCredentialsProvider}.
 * Other non-production profiles use DynamoDB Local when an endpoint is configured. Production
 * strictly uses the default AWS credential chain and rejects local endpoint or static credential
 * overrides.
 */
@Configuration
public class DynamoDbConfig {

    private final ApplicationProperties applicationProperties;
    private final Environment environment;

    public DynamoDbConfig(ApplicationProperties applicationProperties, Environment environment) {
        this.applicationProperties = applicationProperties;
        this.environment = environment;
    }

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean(destroyMethod = "close")
    @Profile("!prod")
    public DynamoDbClient localDynamoDbClient() {
        ApplicationProperties.AwsProperties aws = applicationProperties.aws();
        ApplicationProperties.DynamoDbProperties dynamoDb = aws.dynamodb();
        boolean isDevProfile = environment.acceptsProfiles(Profiles.of("dev"));

        if (isDevProfile && !isPresent(dynamoDb.endpoint())) {
            throw new IllegalStateException(
                    "app.aws.dynamodb.endpoint must be configured when the 'dev' profile is active.");
        }

        DynamoDbClientBuilder builder = DynamoDbClient.builder()
                .region(Region.of(aws.region()));

        if (isDevProfile || isPresent(dynamoDb.endpoint())) {
            if (!isPresent(dynamoDb.accessKey()) || !isPresent(dynamoDb.secretKey())) {
                throw new IllegalStateException(
                        "Local DynamoDB access-key and secret-key must be configured when endpoint is set.");
            }
            builder.endpointOverride(URI.create(dynamoDb.endpoint().trim()))
                    .credentialsProvider(StaticCredentialsProvider.create(
                            AwsBasicCredentials.create(
                                    dynamoDb.accessKey().trim(),
                                    dynamoDb.secretKey().trim())));
        } else {
            builder.credentialsProvider(DefaultCredentialsProvider.builder().build());
        }

        return builder.build();
    }

    @Bean(destroyMethod = "close")
    @Profile("prod")
    public DynamoDbClient prodDynamoDbClient() {
        ApplicationProperties.AwsProperties aws = applicationProperties.aws();
        ApplicationProperties.DynamoDbProperties dynamoDb = aws.dynamodb();

        if (isPresent(dynamoDb.endpoint())) {
            throw new IllegalStateException(
                    "Local DynamoDB endpoint override is not allowed when the 'prod' profile is active.");
        }
        if (isPresent(dynamoDb.accessKey()) || isPresent(dynamoDb.secretKey())) {
            throw new IllegalStateException(
                    "Static DynamoDB credentials are not allowed when the 'prod' profile is active.");
        }

        return DynamoDbClient.builder()
                .region(Region.of(aws.region()))
                .credentialsProvider(DefaultCredentialsProvider.builder().build())
                .build();
    }

    private static boolean isPresent(String value) {
        return value != null && !value.isBlank();
    }
}
