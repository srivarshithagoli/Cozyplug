package com.cozyplug.backend.repository;

import com.cozyplug.backend.config.ApplicationProperties;
import com.cozyplug.backend.entity.Donation;
import com.cozyplug.backend.entity.DonationCategory;
import com.cozyplug.backend.entity.DonationStatus;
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

class DonationRepositoryTest {

    private static final String TABLE_NAME = "cozyplug-dev-donations";
    private static final Instant CREATED_AT = Instant.parse("2026-12-19T05:00:00Z");
    private static final Instant UPDATED_AT = Instant.parse("2026-12-19T05:15:00Z");

    private DynamoDbClient dynamoDbClient;
    private DonationRepository repository;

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
        repository = new DonationRepository(dynamoDbClient, properties);
    }

    @Test
    void saveMapsAllFieldsToDynamoDbAttributes() {
        Donation donation = sampleDonation("don-1");
        when(dynamoDbClient.putItem(any(PutItemRequest.class)))
                .thenReturn(PutItemResponse.builder().build());

        Donation saved = repository.save(donation);

        assertThat(saved).isEqualTo(donation);
        ArgumentCaptor<PutItemRequest> captor = ArgumentCaptor.forClass(PutItemRequest.class);
        verify(dynamoDbClient).putItem(captor.capture());

        PutItemRequest request = captor.getValue();
        assertThat(request.tableName()).isEqualTo(TABLE_NAME);
        assertThat(request.item())
                .containsEntry("id", AttributeValue.fromS("don-1"))
                .containsEntry("donorId", AttributeValue.fromS("donor-42"))
                .containsEntry("title", AttributeValue.fromS("Woolen Blankets"))
                .containsEntry("description", AttributeValue.fromS("Gently used blankets"))
                .containsEntry("category", AttributeValue.fromS("WINTER_ESSENTIALS"))
                .containsEntry("quantity", AttributeValue.fromN("5"))
                .containsEntry("location", AttributeValue.fromS("Bengaluru"))
                .containsEntry("status", AttributeValue.fromS("AVAILABLE"))
                .containsEntry("createdAt", AttributeValue.fromS(CREATED_AT.toString()))
                .containsEntry("updatedAt", AttributeValue.fromS(UPDATED_AT.toString()));
    }

    @Test
    void saveRejectsNullDonationOrBlankId() {
        assertThatThrownBy(() -> repository.save(null))
                .isInstanceOf(NullPointerException.class);

        Donation withoutId = sampleDonation("   ");
        assertThatThrownBy(() -> repository.save(withoutId))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void findByIdReturnsMappedDonationWhenPresent() {
        when(dynamoDbClient.getItem(any(GetItemRequest.class)))
                .thenReturn(GetItemResponse.builder().item(sampleItem("don-1")).build());

        Optional<Donation> result = repository.findById("don-1");

        assertThat(result).contains(sampleDonation("don-1"));
        ArgumentCaptor<GetItemRequest> captor = ArgumentCaptor.forClass(GetItemRequest.class);
        verify(dynamoDbClient).getItem(captor.capture());
        assertThat(captor.getValue().tableName()).isEqualTo(TABLE_NAME);
        assertThat(captor.getValue().key()).containsEntry("id", AttributeValue.fromS("don-1"));
    }

    @Test
    void findByIdReturnsEmptyWhenRecordMissing() {
        when(dynamoDbClient.getItem(any(GetItemRequest.class)))
                .thenReturn(GetItemResponse.builder().build());

        assertThat(repository.findById("missing")).isEmpty();
    }

    @Test
    void findAllFollowsPaginationTokens() {
        Map<String, AttributeValue> lastKey = Map.of("id", AttributeValue.fromS("don-1"));
        when(dynamoDbClient.scan(any(ScanRequest.class)))
                .thenReturn(ScanResponse.builder()
                        .items(sampleItem("don-1"))
                        .lastEvaluatedKey(lastKey)
                        .build())
                .thenReturn(ScanResponse.builder()
                        .items(sampleItem("don-2"))
                        .build());

        List<Donation> results = repository.findAll();

        assertThat(results).containsExactly(sampleDonation("don-1"), sampleDonation("don-2"));
        ArgumentCaptor<ScanRequest> captor = ArgumentCaptor.forClass(ScanRequest.class);
        verify(dynamoDbClient, times(2)).scan(captor.capture());
        assertThat(captor.getAllValues().get(0).tableName()).isEqualTo(TABLE_NAME);
        assertThat(captor.getAllValues().get(1).exclusiveStartKey()).isEqualTo(lastKey);
    }

    @Test
    void deleteByIdReturnsTrueWhenItemExisted() {
        when(dynamoDbClient.deleteItem(any(DeleteItemRequest.class)))
                .thenReturn(DeleteItemResponse.builder().attributes(sampleItem("don-1")).build());

        assertThat(repository.deleteById("don-1")).isTrue();
        ArgumentCaptor<DeleteItemRequest> captor = ArgumentCaptor.forClass(DeleteItemRequest.class);
        verify(dynamoDbClient).deleteItem(captor.capture());
        assertThat(captor.getValue().tableName()).isEqualTo(TABLE_NAME);
        assertThat(captor.getValue().returnValues()).isEqualTo(ReturnValue.ALL_OLD);
    }

    @Test
    void deleteByIdReturnsFalseWhenRecordMissing() {
        when(dynamoDbClient.deleteItem(any(DeleteItemRequest.class)))
                .thenReturn(DeleteItemResponse.builder().build());

        assertThat(repository.deleteById("missing")).isFalse();
    }

    private Donation sampleDonation(String id) {
        return new Donation(
                id,
                "donor-42",
                "Woolen Blankets",
                "Gently used blankets",
                DonationCategory.WINTER_ESSENTIALS,
                5,
                "Bengaluru",
                DonationStatus.AVAILABLE,
                CREATED_AT,
                UPDATED_AT
        );
    }

    private Map<String, AttributeValue> sampleItem(String id) {
        return Map.of(
                "id", AttributeValue.fromS(id),
                "donorId", AttributeValue.fromS("donor-42"),
                "title", AttributeValue.fromS("Woolen Blankets"),
                "description", AttributeValue.fromS("Gently used blankets"),
                "category", AttributeValue.fromS("WINTER_ESSENTIALS"),
                "quantity", AttributeValue.fromN("5"),
                "location", AttributeValue.fromS("Bengaluru"),
                "status", AttributeValue.fromS("AVAILABLE"),
                "createdAt", AttributeValue.fromS(CREATED_AT.toString()),
                "updatedAt", AttributeValue.fromS(UPDATED_AT.toString())
        );
    }
}
