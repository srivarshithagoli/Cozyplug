package com.cozyplug.backend.repository;

import com.cozyplug.backend.config.ApplicationProperties;
import com.cozyplug.backend.entity.InventoryCategory;
import com.cozyplug.backend.entity.RequestStatus;
import com.cozyplug.backend.entity.ShelterRequest;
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * DynamoDB repository for {@link ShelterRequest} items using AWS SDK v2 {@link DynamoDbClient}.
 */
@Repository
public class ShelterRequestRepository {

    private static final String TABLE_SUFFIX = "-shelter-requests";

    private static final String ATTR_ID = "id";
    private static final String ATTR_REFERENCE = "reference";
    private static final String ATTR_SHELTER = "shelter";
    private static final String ATTR_CONTACT_NAME = "contactName";
    private static final String ATTR_CONTACT_ROLE = "contactRole";
    private static final String ATTR_NEED = "need";
    private static final String ATTR_CATEGORY = "category";
    private static final String ATTR_QUANTITY = "quantity";
    private static final String ATTR_STATUS = "status";
    private static final String ATTR_DISTANCE_KM = "distanceKm";
    private static final String ATTR_REQUESTED_AT = "requestedAt";
    private static final String ATTR_NEEDED_BY = "neededBy";
    private static final String ATTR_NOTES = "notes";

    private final DynamoDbClient dynamoDbClient;
    private final String tableName;

    public ShelterRequestRepository(
            DynamoDbClient dynamoDbClient,
            ApplicationProperties applicationProperties) {
        this.dynamoDbClient = dynamoDbClient;
        this.tableName = applicationProperties.aws().dynamodb().tablePrefix() + TABLE_SUFFIX;
    }

    /**
     * Inserts or replaces a shelter request item in DynamoDB.
     */
    public ShelterRequest save(ShelterRequest request) {
        Objects.requireNonNull(request, "shelter request must not be null");
        requireId(request.getId());

        dynamoDbClient.putItem(PutItemRequest.builder()
                .tableName(tableName)
                .item(toItem(request))
                .build());

        return request;
    }

    /**
     * Retrieves a shelter request by its partition key, returning {@link Optional#empty()} if not found.
     */
    public Optional<ShelterRequest> findById(String id) {
        requireId(id);

        GetItemResponse response = dynamoDbClient.getItem(GetItemRequest.builder()
                .tableName(tableName)
                .key(keyOf(id))
                .build());

        if (!response.hasItem() || response.item().isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(fromItem(response.item()));
    }

    /**
     * Returns all shelter requests in the table, following DynamoDB pagination tokens if present.
     */
    public List<ShelterRequest> findAll() {
        List<ShelterRequest> requests = new ArrayList<>();
        Map<String, AttributeValue> lastEvaluatedKey = null;

        do {
            ScanRequest.Builder builder = ScanRequest.builder().tableName(tableName);

            if (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty()) {
                builder.exclusiveStartKey(lastEvaluatedKey);
            }

            ScanResponse response = dynamoDbClient.scan(builder.build());
            for (Map<String, AttributeValue> item : response.items()) {
                requests.add(fromItem(item));
            }
            lastEvaluatedKey = response.hasLastEvaluatedKey() ? response.lastEvaluatedKey() : null;
        } while (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty());

        return requests;
    }

    /**
     * Deletes a shelter request by its partition key.
     *
     * @return {@code true} if an item existed and was deleted, {@code false} if no record matched
     */
    public boolean deleteById(String id) {
        requireId(id);

        DeleteItemResponse response = dynamoDbClient.deleteItem(DeleteItemRequest.builder()
                .tableName(tableName)
                .key(keyOf(id))
                .returnValues(ReturnValue.ALL_OLD)
                .build());

        return response.hasAttributes() && !response.attributes().isEmpty();
    }

    private Map<String, AttributeValue> keyOf(String id) {
        return Map.of(ATTR_ID, AttributeValue.fromS(id));
    }

    private Map<String, AttributeValue> toItem(ShelterRequest request) {
        Map<String, AttributeValue> item = new HashMap<>();

        putString(item, ATTR_ID, request.getId());
        putString(item, ATTR_REFERENCE, request.getReference());
        putString(item, ATTR_SHELTER, request.getShelter());
        putString(item, ATTR_CONTACT_NAME, request.getContactName());
        putString(item, ATTR_CONTACT_ROLE, request.getContactRole());
        putString(item, ATTR_NEED, request.getNeed());
        putString(item, ATTR_CATEGORY, request.getCategory() != null ? request.getCategory().name() : null);
        putNumber(item, ATTR_QUANTITY, request.getQuantity());
        putString(item, ATTR_STATUS, request.getStatus() != null ? request.getStatus().name() : null);
        putNumber(item, ATTR_DISTANCE_KM, request.getDistanceKm());
        putString(item, ATTR_REQUESTED_AT, request.getRequestedAt());
        putString(item, ATTR_NEEDED_BY, request.getNeededBy());
        putString(item, ATTR_NOTES, request.getNotes());

        return item;
    }

    private ShelterRequest fromItem(Map<String, AttributeValue> item) {
        return new ShelterRequest(
                getString(item, ATTR_ID),
                getString(item, ATTR_REFERENCE),
                getString(item, ATTR_SHELTER),
                getString(item, ATTR_CONTACT_NAME),
                getString(item, ATTR_CONTACT_ROLE),
                getString(item, ATTR_NEED),
                parseEnum(getString(item, ATTR_CATEGORY), InventoryCategory.class),
                getInteger(item, ATTR_QUANTITY),
                parseEnum(getString(item, ATTR_STATUS), RequestStatus.class),
                getDouble(item, ATTR_DISTANCE_KM),
                getString(item, ATTR_REQUESTED_AT),
                getString(item, ATTR_NEEDED_BY),
                getString(item, ATTR_NOTES)
        );
    }

    private void putString(Map<String, AttributeValue> item, String attributeName, String value) {
        if (value != null) {
            item.put(attributeName, AttributeValue.fromS(value));
        }
    }

    private void putNumber(Map<String, AttributeValue> item, String attributeName, Number value) {
        if (value != null) {
            item.put(attributeName, AttributeValue.fromN(value.toString()));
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

    private Double getDouble(Map<String, AttributeValue> item, String attributeName) {
        AttributeValue value = item.get(attributeName);
        if (value == null || Boolean.TRUE.equals(value.nul()) || value.n() == null) {
            return null;
        }
        return Double.valueOf(value.n());
    }

    private <E extends Enum<E>> E parseEnum(String value, Class<E> enumType) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Enum.valueOf(enumType, value);
    }

    private void requireId(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Shelter request id must not be null or blank.");
        }
    }
}
