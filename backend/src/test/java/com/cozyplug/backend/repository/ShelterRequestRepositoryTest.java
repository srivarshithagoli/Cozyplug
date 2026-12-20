package com.cozyplug.backend.repository;

import com.cozyplug.backend.config.ApplicationProperties;
import com.cozyplug.backend.entity.InventoryCategory;
import com.cozyplug.backend.entity.RequestStatus;
import com.cozyplug.backend.entity.ShelterRequest;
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

class ShelterRequestRepositoryTest {

    private static final String TABLE_NAME = "cozyplug-dev-shelter-requests";

    private DynamoDbClient dynamoDbClient;
    private ShelterRequestRepository repository;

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
        repository = new ShelterRequestRepository(dynamoDbClient, properties);
    }

    @Test
    void saveMapsAllFieldsToDynamoDbAttributes() {
        ShelterRequest request = sampleRequest("req-1");
        when(dynamoDbClient.putItem(any(PutItemRequest.class)))
                .thenReturn(PutItemResponse.builder().build());

        ShelterRequest saved = repository.save(request);

        assertThat(saved).isEqualTo(request);
        ArgumentCaptor<PutItemRequest> captor = ArgumentCaptor.forClass(PutItemRequest.class);
        verify(dynamoDbClient).putItem(captor.capture());

        PutItemRequest putRequest = captor.getValue();
        assertThat(putRequest.tableName()).isEqualTo(TABLE_NAME);
        assertThat(putRequest.item())
                .containsEntry("id", AttributeValue.fromS("req-1"))
                .containsEntry("reference", AttributeValue.fromS("REQ-2041"))
                .containsEntry("shelter", AttributeValue.fromS("North Hall"))
                .containsEntry("contactName", AttributeValue.fromS("Elena Ramirez"))
                .containsEntry("contactRole", AttributeValue.fromS("Shift lead"))
                .containsEntry("need", AttributeValue.fromS("Adult winter coats"))
                .containsEntry("category", AttributeValue.fromS("COATS"))
                .containsEntry("quantity", AttributeValue.fromN("30"))
                .containsEntry("status", AttributeValue.fromS("CRITICAL"))
                .containsEntry("distanceKm", AttributeValue.fromN("2.4"))
                .containsEntry("requestedAt", AttributeValue.fromS("2026-12-18T06:15:00"))
                .containsEntry("neededBy", AttributeValue.fromS("2026-12-19T18:00:00"))
                .containsEntry("notes", AttributeValue.fromS("Sizes L-XXL preferred"));
    }

    @Test
    void saveRejectsNullOrBlankId() {
        assertThatThrownBy(() -> repository.save(null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> repository.save(sampleRequest("   ")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void findByIdReturnsMappedEntityWhenPresent() {
        when(dynamoDbClient.getItem(any(GetItemRequest.class)))
                .thenReturn(GetItemResponse.builder().item(sampleItem("req-1")).build());

        Optional<ShelterRequest> result = repository.findById("req-1");

        assertThat(result).contains(sampleRequest("req-1"));
    }

    @Test
    void findByIdReturnsEmptyWhenMissing() {
        when(dynamoDbClient.getItem(any(GetItemRequest.class)))
                .thenReturn(GetItemResponse.builder().build());

        assertThat(repository.findById("missing")).isEmpty();
    }

    @Test
    void findAllFollowsPaginationTokens() {
        Map<String, AttributeValue> lastKey = Map.of("id", AttributeValue.fromS("req-1"));
        when(dynamoDbClient.scan(any(ScanRequest.class)))
                .thenReturn(ScanResponse.builder()
                        .items(List.of(sampleItem("req-1")))
                        .lastEvaluatedKey(lastKey)
                        .build())
                .thenReturn(ScanResponse.builder()
                        .items(List.of(sampleItem("req-2")))
                        .build());

        List<ShelterRequest> results = repository.findAll();

        assertThat(results).containsExactly(sampleRequest("req-1"), sampleRequest("req-2"));
        ArgumentCaptor<ScanRequest> captor = ArgumentCaptor.forClass(ScanRequest.class);
        verify(dynamoDbClient, times(2)).scan(captor.capture());
        assertThat(captor.getAllValues().get(0).tableName()).isEqualTo(TABLE_NAME);
        assertThat(captor.getAllValues().get(1).exclusiveStartKey()).isEqualTo(lastKey);
    }

    @Test
    void deleteByIdReturnsTrueWhenDeletedAndFalseWhenMissing() {
        when(dynamoDbClient.deleteItem(any(DeleteItemRequest.class)))
                .thenReturn(DeleteItemResponse.builder().attributes(sampleItem("req-1")).build())
                .thenReturn(DeleteItemResponse.builder().build());

        assertThat(repository.deleteById("req-1")).isTrue();
        assertThat(repository.deleteById("missing")).isFalse();

        ArgumentCaptor<DeleteItemRequest> captor = ArgumentCaptor.forClass(DeleteItemRequest.class);
        verify(dynamoDbClient, times(2)).deleteItem(captor.capture());
        assertThat(captor.getAllValues().get(0).returnValues()).isEqualTo(ReturnValue.ALL_OLD);
    }

    private ShelterRequest sampleRequest(String id) {
        return new ShelterRequest(
                id,
                "REQ-2041",
                "North Hall",
                "Elena Ramirez",
                "Shift lead",
                "Adult winter coats",
                InventoryCategory.COATS,
                30,
                RequestStatus.CRITICAL,
                2.4,
                "2026-12-18T06:15:00",
                "2026-12-19T18:00:00",
                "Sizes L-XXL preferred"
        );
    }

    private Map<String, AttributeValue> sampleItem(String id) {
        Map<String, AttributeValue> item = new HashMap<>();
        item.put("id", AttributeValue.fromS(id));
        item.put("reference", AttributeValue.fromS("REQ-2041"));
        item.put("shelter", AttributeValue.fromS("North Hall"));
        item.put("contactName", AttributeValue.fromS("Elena Ramirez"));
        item.put("contactRole", AttributeValue.fromS("Shift lead"));
        item.put("need", AttributeValue.fromS("Adult winter coats"));
        item.put("category", AttributeValue.fromS("COATS"));
        item.put("quantity", AttributeValue.fromN("30"));
        item.put("status", AttributeValue.fromS("CRITICAL"));
        item.put("distanceKm", AttributeValue.fromN("2.4"));
        item.put("requestedAt", AttributeValue.fromS("2026-12-18T06:15:00"));
        item.put("neededBy", AttributeValue.fromS("2026-12-19T18:00:00"));
        item.put("notes", AttributeValue.fromS("Sizes L-XXL preferred"));
        return item;
    }
}
