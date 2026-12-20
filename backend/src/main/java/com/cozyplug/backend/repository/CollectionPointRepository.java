package com.cozyplug.backend.repository;

import com.cozyplug.backend.config.ApplicationProperties;
import com.cozyplug.backend.entity.CollectionPoint;
import com.cozyplug.backend.entity.CollectionPointStatus;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.DeleteItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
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
 * DynamoDB repository for {@link CollectionPoint} items using AWS SDK v2 {@link DynamoDbClient}.
 */
@Repository
public class CollectionPointRepository {

    private static final String TABLE_SUFFIX = "-collection-points";

    private static final String ATTR_ID = "id";
    private static final String ATTR_NAME = "name";
    private static final String ATTR_NEIGHBORHOOD = "neighborhood";
    private static final String ATTR_ADDRESS = "address";
    private static final String ATTR_STATUS = "status";
    private static final String ATTR_HOURS = "hours";
    private static final String ATTR_CAPACITY_PERCENT = "capacityPercent";
    private static final String ATTR_ACCEPTED_ITEMS = "acceptedItems";
    private static final String ATTR_LEAD = "lead";
    private static final String ATTR_VOLUNTEERS = "volunteers";
    private static final String ATTR_LAST_INTAKE = "lastIntake";

    private final DynamoDbClient dynamoDbClient;
    private final String tableName;

    public CollectionPointRepository(
            DynamoDbClient dynamoDbClient,
            ApplicationProperties applicationProperties) {
        this.dynamoDbClient = dynamoDbClient;
        this.tableName = applicationProperties.aws().dynamodb().tablePrefix() + TABLE_SUFFIX;
    }

    public CollectionPoint save(CollectionPoint point) {
        Objects.requireNonNull(point, "collection point must not be null");
        requireId(point.getId());

        Map<String, AttributeValue> item = new HashMap<>();

        putString(item, ATTR_ID, point.getId());
        putString(item, ATTR_NAME, point.getName());
        putString(item, ATTR_NEIGHBORHOOD, point.getNeighborhood());
        putString(item, ATTR_ADDRESS, point.getAddress());
        putString(item, ATTR_STATUS, point.getStatus() != null ? point.getStatus().name() : null);
        putString(item, ATTR_HOURS, point.getHours());
        putNumber(item, ATTR_CAPACITY_PERCENT, point.getCapacityPercent());
        putString(item, ATTR_LEAD, point.getLead());
        putNumber(item, ATTR_VOLUNTEERS, point.getVolunteers());
        putString(item, ATTR_LAST_INTAKE, point.getLastIntake());

        if (point.getAcceptedItems() != null) {
            List<AttributeValue> listValues = point.getAcceptedItems().stream()
                    .filter(Objects::nonNull)
                    .map(AttributeValue::fromS)
                    .toList();
            item.put(ATTR_ACCEPTED_ITEMS, AttributeValue.builder().l(listValues).build());
        }

        dynamoDbClient.putItem(PutItemRequest.builder()
                .tableName(tableName)
                .item(item)
                .build());

        return point;
    }

    public Optional<CollectionPoint> findById(String id) {
        requireId(id);

        var response = dynamoDbClient.getItem(GetItemRequest.builder()
                .tableName(tableName)
                .key(Map.of(ATTR_ID, AttributeValue.fromS(id)))
                .build());

        if (!response.hasItem() || response.item().isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(fromItem(response.item()));
    }

    public List<CollectionPoint> findAll() {
        List<CollectionPoint> points = new ArrayList<>();
        Map<String, AttributeValue> lastKey = null;

        do {
            ScanRequest.Builder builder = ScanRequest.builder().tableName(tableName);

            if (lastKey != null && !lastKey.isEmpty()) {
                builder.exclusiveStartKey(lastKey);
            }

            ScanResponse response = dynamoDbClient.scan(builder.build());
            response.items().forEach(item -> points.add(fromItem(item)));

            lastKey = response.hasLastEvaluatedKey()
                    ? response.lastEvaluatedKey()
                    : null;
        } while (lastKey != null && !lastKey.isEmpty());

        return points;
    }

    public boolean deleteById(String id) {
        requireId(id);

        var response = dynamoDbClient.deleteItem(DeleteItemRequest.builder()
                .tableName(tableName)
                .key(Map.of(ATTR_ID, AttributeValue.fromS(id)))
                .returnValues(ReturnValue.ALL_OLD)
                .build());

        return response.hasAttributes() && !response.attributes().isEmpty();
    }

    private CollectionPoint fromItem(Map<String, AttributeValue> item) {
        AttributeValue acceptedItems = item.get(ATTR_ACCEPTED_ITEMS);
        List<String> items = (acceptedItems == null || Boolean.TRUE.equals(acceptedItems.nul()) || !acceptedItems.hasL())
                ? List.of()
                : acceptedItems.l().stream()
                        .filter(value -> value != null && !Boolean.TRUE.equals(value.nul()) && value.s() != null)
                        .map(AttributeValue::s)
                        .toList();

        return new CollectionPoint(
                getString(item, ATTR_ID),
                getString(item, ATTR_NAME),
                getString(item, ATTR_NEIGHBORHOOD),
                getString(item, ATTR_ADDRESS),
                parseStatus(getString(item, ATTR_STATUS)),
                getString(item, ATTR_HOURS),
                getInteger(item, ATTR_CAPACITY_PERCENT),
                items,
                getString(item, ATTR_LEAD),
                getInteger(item, ATTR_VOLUNTEERS),
                getString(item, ATTR_LAST_INTAKE));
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

    private CollectionPointStatus parseStatus(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return CollectionPointStatus.valueOf(value);
    }

    private void requireId(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Collection point id must not be null or blank.");
        }
    }
}
