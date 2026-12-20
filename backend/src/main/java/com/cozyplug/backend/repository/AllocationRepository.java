package com.cozyplug.backend.repository;

import com.cozyplug.backend.config.ApplicationProperties;
import com.cozyplug.backend.entity.Allocation;
import com.cozyplug.backend.entity.AllocationStatus;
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
 * DynamoDB repository for {@link Allocation} records using AWS SDK v2 {@link DynamoDbClient}.
 */
@Repository
public class AllocationRepository {

    private static final String TABLE_SUFFIX = "-allocations";

    private static final String ATTR_ID = "id";
    private static final String ATTR_DONATION_ID = "donationId";
    private static final String ATTR_SHELTER_REQUEST_ID = "shelterRequestId";
    private static final String ATTR_QUANTITY = "quantity";
    private static final String ATTR_MATCH_SCORE = "matchScore";
    private static final String ATTR_STATUS = "status";
    private static final String ATTR_DONATION_TITLE = "donationTitle";
    private static final String ATTR_DONATION_CATEGORY = "donationCategory";
    private static final String ATTR_DONATION_LOCATION = "donationLocation";
    private static final String ATTR_SHELTER_NAME = "shelterName";
    private static final String ATTR_SHELTER_REFERENCE = "shelterReference";
    private static final String ATTR_REQUEST_NEED = "requestNeed";
    private static final String ATTR_CREATED_AT = "createdAt";
    private static final String ATTR_UPDATED_AT = "updatedAt";

    private final DynamoDbClient dynamoDbClient;
    private final String tableName;

    public AllocationRepository(DynamoDbClient dynamoDbClient, ApplicationProperties applicationProperties) {
        this.dynamoDbClient = dynamoDbClient;
        this.tableName = applicationProperties.aws().dynamodb().tablePrefix() + TABLE_SUFFIX;
    }

    public Allocation save(Allocation allocation) {
        Objects.requireNonNull(allocation, "allocation must not be null");
        requireId(allocation.getId());

        dynamoDbClient.putItem(PutItemRequest.builder()
                .tableName(tableName)
                .item(toItem(allocation))
                .build());

        return allocation;
    }

    public Optional<Allocation> findById(String id) {
        requireId(id);

        GetItemResponse response = dynamoDbClient.getItem(GetItemRequest.builder()
                .tableName(tableName)
                .key(Map.of(ATTR_ID, AttributeValue.fromS(id)))
                .build());

        if (!response.hasItem() || response.item().isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(fromItem(response.item()));
    }

    public List<Allocation> findAll() {
        List<Allocation> allocations = new ArrayList<>();
        Map<String, AttributeValue> lastEvaluatedKey = null;

        do {
            ScanRequest.Builder builder = ScanRequest.builder().tableName(tableName);

            if (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty()) {
                builder.exclusiveStartKey(lastEvaluatedKey);
            }

            ScanResponse response = dynamoDbClient.scan(builder.build());
            for (Map<String, AttributeValue> item : response.items()) {
                allocations.add(fromItem(item));
            }
            lastEvaluatedKey = response.hasLastEvaluatedKey() ? response.lastEvaluatedKey() : null;
        } while (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty());

        return allocations;
    }

    public boolean deleteById(String id) {
        requireId(id);

        DeleteItemResponse response = dynamoDbClient.deleteItem(DeleteItemRequest.builder()
                .tableName(tableName)
                .key(Map.of(ATTR_ID, AttributeValue.fromS(id)))
                .returnValues(ReturnValue.ALL_OLD)
                .build());

        return response.hasAttributes() && !response.attributes().isEmpty();
    }

    private Map<String, AttributeValue> toItem(Allocation allocation) {
        Map<String, AttributeValue> item = new HashMap<>();

        putString(item, ATTR_ID, allocation.getId());
        putString(item, ATTR_DONATION_ID, allocation.getDonationId());
        putString(item, ATTR_SHELTER_REQUEST_ID, allocation.getShelterRequestId());
        putNumber(item, ATTR_QUANTITY, allocation.getQuantity());
        putNumber(item, ATTR_MATCH_SCORE, allocation.getMatchScore());
        putString(item, ATTR_STATUS, allocation.getStatus() != null ? allocation.getStatus().name() : null);
        putString(item, ATTR_DONATION_TITLE, allocation.getDonationTitle());
        putString(item, ATTR_DONATION_CATEGORY, allocation.getDonationCategory());
        putString(item, ATTR_DONATION_LOCATION, allocation.getDonationLocation());
        putString(item, ATTR_SHELTER_NAME, allocation.getShelterName());
        putString(item, ATTR_SHELTER_REFERENCE, allocation.getShelterReference());
        putString(item, ATTR_REQUEST_NEED, allocation.getRequestNeed());
        putString(item, ATTR_CREATED_AT, allocation.getCreatedAt() != null ? allocation.getCreatedAt().toString() : null);
        putString(item, ATTR_UPDATED_AT, allocation.getUpdatedAt() != null ? allocation.getUpdatedAt().toString() : null);

        return item;
    }

    private Allocation fromItem(Map<String, AttributeValue> item) {
        return new Allocation(
                getString(item, ATTR_ID),
                getString(item, ATTR_DONATION_ID),
                getString(item, ATTR_SHELTER_REQUEST_ID),
                getInteger(item, ATTR_QUANTITY),
                getInteger(item, ATTR_MATCH_SCORE),
                parseStatus(getString(item, ATTR_STATUS)),
                getString(item, ATTR_DONATION_TITLE),
                getString(item, ATTR_DONATION_CATEGORY),
                getString(item, ATTR_DONATION_LOCATION),
                getString(item, ATTR_SHELTER_NAME),
                getString(item, ATTR_SHELTER_REFERENCE),
                getString(item, ATTR_REQUEST_NEED),
                parseInstant(getString(item, ATTR_CREATED_AT)),
                parseInstant(getString(item, ATTR_UPDATED_AT))
        );
    }

    private void putString(Map<String, AttributeValue> item, String key, String value) {
        if (value != null) {
            item.put(key, AttributeValue.fromS(value));
        }
    }

    private void putNumber(Map<String, AttributeValue> item, String key, Integer value) {
        if (value != null) {
            item.put(key, AttributeValue.fromN(value.toString()));
        }
    }

    private String getString(Map<String, AttributeValue> item, String key) {
        AttributeValue value = item.get(key);
        if (value == null || Boolean.TRUE.equals(value.nul())) {
            return null;
        }
        return value.s();
    }

    private Integer getInteger(Map<String, AttributeValue> item, String key) {
        AttributeValue value = item.get(key);
        if (value == null || Boolean.TRUE.equals(value.nul()) || value.n() == null) {
            return null;
        }
        return Integer.valueOf(value.n());
    }

    private AllocationStatus parseStatus(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return AllocationStatus.valueOf(value);
    }

    private Instant parseInstant(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Instant.parse(value);
    }

    private void requireId(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Allocation id must not be null or blank.");
        }
    }
}
