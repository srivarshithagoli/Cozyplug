package com.cozyplug.backend.repository;

import com.cozyplug.backend.config.ApplicationProperties;
import com.cozyplug.backend.entity.CollectionPoint;
import com.cozyplug.backend.entity.CollectionPointStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.DeleteItemRequest;
import software.amazon.awssdk.services.dynamodb.model.DeleteItemResponse;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemResponse;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.ScanRequest;
import software.amazon.awssdk.services.dynamodb.model.ScanResponse;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CollectionPointRepositoryTest {

    private static final String TABLE_NAME = "cozyplug-dev-collection-points";

    private DynamoDbClient dynamoDbClient;
    private CollectionPointRepository repository;

    @BeforeEach
    void setUp() {
        dynamoDbClient = mock(DynamoDbClient.class);
        ApplicationProperties properties = new ApplicationProperties(
                "cozyplug-backend",
                "0.1.0-SNAPSHOT",
                "dev",
                new ApplicationProperties.CorsProperties(List.of("http://localhost:5173")),
                new ApplicationProperties.AwsProperties(
                        "ap-south-1",
                        new ApplicationProperties.DynamoDbProperties("http://localhost:8000", "cozyplug-dev", "local", "local")
                )
        );
        repository = new CollectionPointRepository(dynamoDbClient, properties);
    }

    @Test
    void saveStoresAcceptedItemsAsDynamoDbList() {
        CollectionPoint point = samplePoint("cp-1");
        when(dynamoDbClient.putItem(any(PutItemRequest.class)))
                .thenReturn(PutItemResponse.builder().build());

        repository.save(point);

        ArgumentCaptor<PutItemRequest> captor = ArgumentCaptor.forClass(PutItemRequest.class);
        verify(dynamoDbClient).putItem(captor.capture());

        PutItemRequest request = captor.getValue();
        assertThat(request.tableName()).isEqualTo(TABLE_NAME);

        AttributeValue acceptedItems = request.item().get("acceptedItems");
        assertThat(acceptedItems).isNotNull();
        assertThat(acceptedItems.hasL()).isTrue();
        assertThat(acceptedItems.hasSs()).isFalse();
        assertThat(acceptedItems.l()).extracting(AttributeValue::s)
                .containsExactly("Coats", "Blankets");

        assertThat(request.item())
                .containsEntry("id", AttributeValue.fromS("cp-1"))
                .containsEntry("name", AttributeValue.fromS("Northside Hub"))
                .containsEntry("status", AttributeValue.fromS("OPEN"))
                .containsEntry("capacityPercent", AttributeValue.fromN("65"))
                .containsEntry("volunteers", AttributeValue.fromN("8"));
    }

    @Test
    void saveRejectsNullPointOrBlankId() {
        assertThatThrownBy(() -> repository.save(null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> repository.save(samplePoint("  ")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void findByIdReturnsMappedPointWhenPresent() {
        when(dynamoDbClient.getItem(any(GetItemRequest.class)))
                .thenReturn(GetItemResponse.builder().item(sampleItem("cp-1")).build());

        Optional<CollectionPoint> result = repository.findById("cp-1");

        assertThat(result).isPresent();
        CollectionPoint point = result.get();
        assertThat(point.getId()).isEqualTo("cp-1");
        assertThat(point.getName()).isEqualTo("Northside Hub");
        assertThat(point.getStatus()).isEqualTo(CollectionPointStatus.OPEN);
        assertThat(point.getCapacityPercent()).isEqualTo(65);
        assertThat(point.getAcceptedItems()).containsExactly("Coats", "Blankets");
        assertThat(point.getVolunteers()).isEqualTo(8);
    }

    @Test
    void findByIdReturnsEmptyWhenMissing() {
        when(dynamoDbClient.getItem(any(GetItemRequest.class)))
                .thenReturn(GetItemResponse.builder().build());

        assertThat(repository.findById("missing")).isEmpty();
    }

    @Test
    void findAllFollowsPaginationTokens() {
        Map<String, AttributeValue> lastKey = Map.of("id", AttributeValue.fromS("cp-1"));
        when(dynamoDbClient.scan(any(ScanRequest.class)))
                .thenReturn(ScanResponse.builder()
                        .items(List.of(sampleItem("cp-1")))
                        .lastEvaluatedKey(lastKey)
                        .build())
                .thenReturn(ScanResponse.builder()
                        .items(List.of(sampleItem("cp-2")))
                        .build());

        List<CollectionPoint> results = repository.findAll();

        assertThat(results).extracting(CollectionPoint::getId).containsExactly("cp-1", "cp-2");
        ArgumentCaptor<ScanRequest> captor = ArgumentCaptor.forClass(ScanRequest.class);
        verify(dynamoDbClient, times(2)).scan(captor.capture());
        assertThat(captor.getAllValues().get(0).tableName()).isEqualTo(TABLE_NAME);
        assertThat(captor.getAllValues().get(1).exclusiveStartKey()).isEqualTo(lastKey);
    }

    @Test
    void deleteByIdReturnsTrueWhenDeletedAndFalseWhenMissing() {
        when(dynamoDbClient.deleteItem(any(DeleteItemRequest.class)))
                .thenReturn(DeleteItemResponse.builder().attributes(sampleItem("cp-1")).build())
                .thenReturn(DeleteItemResponse.builder().build());

        assertThat(repository.deleteById("cp-1")).isTrue();
        assertThat(repository.deleteById("missing")).isFalse();

        ArgumentCaptor<DeleteItemRequest> captor = ArgumentCaptor.forClass(DeleteItemRequest.class);
        verify(dynamoDbClient, times(2)).deleteItem(captor.capture());
        assertThat(captor.getAllValues().get(0).returnValues()).isEqualTo(ReturnValue.ALL_OLD);
    }

    private CollectionPoint samplePoint(String id) {
        return new CollectionPoint(
                id,
                "Northside Hub",
                "Indiranagar",
                "12 Main Road",
                CollectionPointStatus.OPEN,
                "9 AM - 6 PM",
                65,
                List.of("Coats", "Blankets"),
                "Asha",
                8,
                "Today, 2 PM"
        );
    }

    private Map<String, AttributeValue> sampleItem(String id) {
        Map<String, AttributeValue> item = new HashMap<>();
        item.put("id", AttributeValue.fromS(id));
        item.put("name", AttributeValue.fromS("Northside Hub"));
        item.put("neighborhood", AttributeValue.fromS("Indiranagar"));
        item.put("address", AttributeValue.fromS("12 Main Road"));
        item.put("status", AttributeValue.fromS("OPEN"));
        item.put("hours", AttributeValue.fromS("9 AM - 6 PM"));
        item.put("capacityPercent", AttributeValue.fromN("65"));
        item.put("acceptedItems", AttributeValue.builder()
                .l(AttributeValue.fromS("Coats"), AttributeValue.fromS("Blankets"))
                .build());
        item.put("lead", AttributeValue.fromS("Asha"));
        item.put("volunteers", AttributeValue.fromN("8"));
        item.put("lastIntake", AttributeValue.fromS("Today, 2 PM"));
        return item;
    }
}
