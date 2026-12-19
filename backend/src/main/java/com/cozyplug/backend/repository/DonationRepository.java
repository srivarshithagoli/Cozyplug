package com.cozyplug.backend.repository;

import com.cozyplug.backend.config.ApplicationProperties;
import com.cozyplug.backend.entity.Donation;
import com.cozyplug.backend.entity.DonationCategory;
import com.cozyplug.backend.entity.DonationStatus;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.DeleteItemRequest;
import software.amazon.awssdk.services.dynamodb.model.DeleteItemResponse;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.ScanRequest;
import software.amazon.awssdk.services.dynamodb.model.ScanResponse;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * DynamoDB repository for {@link Donation} items using AWS SDK v2 {@link DynamoDbClient}.
 */
@Repository
public class DonationRepository {

    private static final String TABLE_SUFFIX = "-donations";

    private static final String ATTR_ID = "id";
    private static final String ATTR_DONOR_ID = "donorId";
    private static final String ATTR_TITLE = "title";
    private static final String ATTR_DESCRIPTION = "description";
    private static final String ATTR_CATEGORY = "category";
    private static final String ATTR_QUANTITY = "quantity";
    private static final String ATTR_LOCATION = "location";
    private static final String ATTR_STATUS = "status";
    private static final String ATTR_CREATED_AT = "createdAt";
    private static final String ATTR_UPDATED_AT = "updatedAt";

    private final DynamoDbClient dynamoDbClient;
    private final String tableName;

    public DonationRepository(DynamoDbClient dynamoDbClient, ApplicationProperties applicationProperties) {
        this.dynamoDbClient = dynamoDbClient;
        this.tableName = applicationProperties.aws().dynamodb().tablePrefix() + TABLE_SUFFIX;
    }

    /**
     * Inserts or replaces a donation item in DynamoDB.
     */
    public Donation save(Donation donation) {
        Objects.requireNonNull(donation, "donation must not be null");
        requireId(donation.getId());

        PutItemRequest request = PutItemRequest.builder()
                .tableName(tableName)
                .item(toItem(donation))
                .build();

        dynamoDbClient.putItem(request);
        return donation;
    }

    /**
     * Retrieves a donation by its partition key, returning {@link Optional#empty()} if not found.
     */
    public Optional<Donation> findById(String id) {
        requireId(id);

        GetItemRequest request = GetItemRequest.builder()
                .tableName(tableName)
                .key(keyOf(id))
                .build();

        GetItemResponse response = dynamoDbClient.getItem(request);
        if (!response.hasItem() || response.item().isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(fromItem(response.item()));
    }

    /**
     * Returns all donations in the table, following DynamoDB pagination tokens if present.
     */
    public List<Donation> findAll() {
        List<Donation> donations = new ArrayList<>();
        Map<String, AttributeValue> lastEvaluatedKey = null;

        do {
            ScanRequest.Builder requestBuilder = ScanRequest.builder()
                    .tableName(tableName);

            if (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty()) {
                requestBuilder.exclusiveStartKey(lastEvaluatedKey);
            }

            ScanResponse response = dynamoDbClient.scan(requestBuilder.build());
            for (Map<String, AttributeValue> item : response.items()) {
                donations.add(fromItem(item));
            }
            lastEvaluatedKey = response.hasLastEvaluatedKey() ? response.lastEvaluatedKey() : null;
        } while (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty());

        return donations;
    }

    /**
     * Deletes a donation by its partition key.
     *
     * @return {@code true} if an item existed and was deleted, {@code false} if no record matched
     */
    public boolean deleteById(String id) {
        requireId(id);

        DeleteItemRequest request = DeleteItemRequest.builder()
                .tableName(tableName)
                .key(keyOf(id))
                .returnValues(ReturnValue.ALL_OLD)
                .build();

        DeleteItemResponse response = dynamoDbClient.deleteItem(request);
        return response.hasAttributes() && !response.attributes().isEmpty();
    }

    private Map<String, AttributeValue> keyOf(String id) {
        return Map.of(ATTR_ID, AttributeValue.fromS(id));
    }

    private Map<String, AttributeValue> toItem(Donation donation) {
        Map<String, AttributeValue> item = new HashMap<>();

        putString(item, ATTR_ID, donation.getId());
        putString(item, ATTR_DONOR_ID, donation.getDonorId());
        putString(item, ATTR_TITLE, donation.getTitle());
        putString(item, ATTR_DESCRIPTION, donation.getDescription());
        putString(item, ATTR_CATEGORY, donation.getCategory() != null ? donation.getCategory().name() : null);
        if (donation.getQuantity() != null) {
            item.put(ATTR_QUANTITY, AttributeValue.fromN(String.valueOf(donation.getQuantity())));
        }
        putString(item, ATTR_LOCATION, donation.getLocation());
        putString(item, ATTR_STATUS, donation.getStatus() != null ? donation.getStatus().name() : null);
        putString(item, ATTR_CREATED_AT, donation.getCreatedAt() != null ? donation.getCreatedAt().toString() : null);
        putString(item, ATTR_UPDATED_AT, donation.getUpdatedAt() != null ? donation.getUpdatedAt().toString() : null);

        return item;
    }

    private Donation fromItem(Map<String, AttributeValue> item) {
        return new Donation(
                getString(item, ATTR_ID),
                getString(item, ATTR_DONOR_ID),
                getString(item, ATTR_TITLE),
                getString(item, ATTR_DESCRIPTION),
                parseEnum(getString(item, ATTR_CATEGORY), DonationCategory.class),
                getInteger(item, ATTR_QUANTITY),
                getString(item, ATTR_LOCATION),
                parseEnum(getString(item, ATTR_STATUS), DonationStatus.class),
                parseInstant(getString(item, ATTR_CREATED_AT)),
                parseInstant(getString(item, ATTR_UPDATED_AT))
        );
    }

    private void putString(Map<String, AttributeValue> item, String attributeName, String value) {
        if (value != null) {
            item.put(attributeName, AttributeValue.fromS(value));
        }
    }

    private String getString(Map<String, AttributeValue> item, String attributeName) {
        AttributeValue value = item.get(attributeName);
        if (value == null || Boolean.TRUE.equals(value.nul())) {
            return null;
        }
        return value.s();
    }

    private Integer getInteger(Map<String, AttributeValue> item, String attributeName) {
        AttributeValue value = item.get(attributeName);
        if (value == null || Boolean.TRUE.equals(value.nul()) || value.n() == null) {
            return null;
        }
        return Integer.valueOf(value.n());
    }

    private <E extends Enum<E>> E parseEnum(String value, Class<E> enumType) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Enum.valueOf(enumType, value);
    }

    private Instant parseInstant(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Instant.parse(value);
    }

    private void requireId(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Donation id must not be null or blank.");
        }
    }
}
