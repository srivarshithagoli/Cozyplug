package com.cozyplug.backend.repository;

import com.cozyplug.backend.config.ApplicationProperties;
import com.cozyplug.backend.entity.Allocation;
import com.cozyplug.backend.entity.AllocationStatus;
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

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AllocationRepositoryTest {

    private static final String TABLE_NAME = "cozyplug-dev-allocations";
    private static final Instant NOW = Instant.parse("2026-12-20T06:30:00Z");

    private DynamoDbClient dynamoDbClient;
    private AllocationRepository repository;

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
        repository = new AllocationRepository(dynamoDbClient, properties);
    }

    @Test
    void saveAndFindByIdMapAllAttributes() {
        Allocation allocation = sample("alloc-1");
        when(dynamoDbClient.putItem(any(PutItemRequest.class)))
                .thenReturn(PutItemResponse.builder().build());
        when(dynamoDbClient.getItem(any(GetItemRequest.class)))
                .thenReturn(GetItemResponse.builder().item(sampleItem("alloc-1")).build());

        repository.save(allocation);

        ArgumentCaptor<PutItemRequest> captor = ArgumentCaptor.forClass(PutItemRequest.class);
        verify(dynamoDbClient).putItem(captor.capture());
        assertThat(captor.getValue().tableName()).isEqualTo(TABLE_NAME);
        assertThat(captor.getValue().item())
                .containsEntry("id", AttributeValue.fromS("alloc-1"))
                .containsEntry("quantity", AttributeValue.fromN("10"))
                .containsEntry("matchScore", AttributeValue.fromN("92"))
                .containsEntry("status", AttributeValue.fromS("ASSIGNED"));

        assertThat(repository.findById("alloc-1")).contains(allocation);
    }

    @Test
    void findAllFollowsPaginationAndDeleteChecksReturnValues() {
        Map<String, AttributeValue> lastKey = Map.of("id", AttributeValue.fromS("alloc-1"));
        when(dynamoDbClient.scan(any(ScanRequest.class)))
                .thenReturn(ScanResponse.builder().items(List.of(sampleItem("alloc-1"))).lastEvaluatedKey(lastKey).build())
                .thenReturn(ScanResponse.builder().items(List.of(sampleItem("alloc-2"))).build());
        when(dynamoDbClient.deleteItem(any(DeleteItemRequest.class)))
                .thenReturn(DeleteItemResponse.builder().attributes(sampleItem("alloc-1")).build())
                .thenReturn(DeleteItemResponse.builder().build());

        assertThat(repository.findAll()).extracting(Allocation::getId).containsExactly("alloc-1", "alloc-2");
        verify(dynamoDbClient, times(2)).scan(any(ScanRequest.class));

        assertThat(repository.deleteById("alloc-1")).isTrue();
        assertThat(repository.deleteById("missing")).isFalse();

        ArgumentCaptor<DeleteItemRequest> deleteCaptor = ArgumentCaptor.forClass(DeleteItemRequest.class);
        verify(dynamoDbClient, times(2)).deleteItem(deleteCaptor.capture());
        assertThat(deleteCaptor.getAllValues().get(0).returnValues()).isEqualTo(ReturnValue.ALL_OLD);
    }

    private Allocation sample(String id) {
        return new Allocation(id, "don-1", "req-1", 10, 92, AllocationStatus.ASSIGNED,
                "Winter Coats", "WINTER_ESSENTIALS", "Hyderabad", "North Hall", "REQ-2041", "Adult winter coats", NOW, NOW);
    }

    private Map<String, AttributeValue> sampleItem(String id) {
        Map<String, AttributeValue> item = new HashMap<>();
        item.put("id", AttributeValue.fromS(id));
        item.put("donationId", AttributeValue.fromS("don-1"));
        item.put("shelterRequestId", AttributeValue.fromS("req-1"));
        item.put("quantity", AttributeValue.fromN("10"));
        item.put("matchScore", AttributeValue.fromN("92"));
        item.put("status", AttributeValue.fromS("ASSIGNED"));
        item.put("donationTitle", AttributeValue.fromS("Winter Coats"));
        item.put("donationCategory", AttributeValue.fromS("WINTER_ESSENTIALS"));
        item.put("donationLocation", AttributeValue.fromS("Hyderabad"));
        item.put("shelterName", AttributeValue.fromS("North Hall"));
        item.put("shelterReference", AttributeValue.fromS("REQ-2041"));
        item.put("requestNeed", AttributeValue.fromS("Adult winter coats"));
        item.put("createdAt", AttributeValue.fromS(NOW.toString()));
        item.put("updatedAt", AttributeValue.fromS(NOW.toString()));
        return item;
    }
}
