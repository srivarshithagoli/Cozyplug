package com.cozyplug.backend.service;

import com.cozyplug.backend.entity.InventoryCategory;
import com.cozyplug.backend.entity.RequestStatus;
import com.cozyplug.backend.entity.ShelterRequest;
import com.cozyplug.backend.exception.BadRequestException;
import com.cozyplug.backend.exception.ResourceNotFoundException;
import com.cozyplug.backend.repository.ShelterRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ShelterRequestServiceTest {

    private static final Instant FIXED_INSTANT = Instant.parse("2026-12-20T06:30:00Z");

    private ShelterRequestRepository repository;
    private ShelterRequestService service;

    @BeforeEach
    void setUp() {
        repository = mock(ShelterRequestRepository.class);
        service = new ShelterRequestService(repository, Clock.fixed(FIXED_INSTANT, ZoneOffset.UTC));
    }

    @Test
    void createGeneratesUuidAndDefaultsStatusAndRequestedAt() {
        ShelterRequest input = sampleRequest(null);
        input.setStatus(null);
        input.setRequestedAt(null);
        when(repository.save(any(ShelterRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        ShelterRequest created = service.create(input);

        assertThat(created.getId()).isNotBlank();
        assertThat(created.getStatus()).isEqualTo(RequestStatus.OPEN);
        assertThat(created.getRequestedAt()).isEqualTo(FIXED_INSTANT.toString());
        verify(repository).save(input);
    }

    @Test
    void createRejectsInvalidQuantity() {
        ShelterRequest input = sampleRequest("req-1");
        input.setQuantity(0);

        assertThatThrownBy(() -> service.create(input))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("greater than 0");
    }

    @Test
    void getByIdThrowsNotFoundWhenMissing() {
        when(repository.findById("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById("missing"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("missing");
    }

    @Test
    void updatePreservesPathIdAndExistingRequestedAt() {
        ShelterRequest existing = sampleRequest("req-1");
        when(repository.findById("req-1")).thenReturn(Optional.of(existing));
        when(repository.save(any(ShelterRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        ShelterRequest payload = sampleRequest("other-id");
        payload.setNeed("Thermal coats");
        payload.setRequestedAt(null);

        ShelterRequest updated = service.update("req-1", payload);

        assertThat(updated.getId()).isEqualTo("req-1");
        assertThat(updated.getNeed()).isEqualTo("Thermal coats");
        assertThat(updated.getRequestedAt()).isEqualTo(existing.getRequestedAt());
    }

    @Test
    void updateStatusUpdatesOnlyStatus() {
        ShelterRequest existing = sampleRequest("req-1");
        when(repository.findById("req-1")).thenReturn(Optional.of(existing));
        when(repository.save(any(ShelterRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        ShelterRequest updated = service.updateStatus("req-1", RequestStatus.IN_TRANSIT);

        assertThat(updated.getStatus()).isEqualTo(RequestStatus.IN_TRANSIT);
        assertThat(updated.getNeed()).isEqualTo("Adult winter coats");
    }

    @Test
    void updateStatusThrowsNotFoundWhenMissing() {
        when(repository.findById("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateStatus("missing", RequestStatus.FULFILLED))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteThrowsNotFoundWhenMissing() {
        when(repository.deleteById("missing")).thenReturn(false);

        assertThatThrownBy(() -> service.delete("missing"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getAllDelegatesToRepository() {
        List<ShelterRequest> expected = List.of(sampleRequest("req-1"));
        when(repository.findAll()).thenReturn(expected);

        assertThat(service.getAll()).isEqualTo(expected);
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
}
