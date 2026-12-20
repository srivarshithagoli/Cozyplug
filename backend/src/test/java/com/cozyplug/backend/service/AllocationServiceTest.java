package com.cozyplug.backend.service;

import com.cozyplug.backend.dto.AllocationRequest;
import com.cozyplug.backend.entity.Allocation;
import com.cozyplug.backend.entity.AllocationStatus;
import com.cozyplug.backend.entity.Donation;
import com.cozyplug.backend.entity.DonationCategory;
import com.cozyplug.backend.entity.DonationStatus;
import com.cozyplug.backend.entity.InventoryCategory;
import com.cozyplug.backend.entity.RequestStatus;
import com.cozyplug.backend.entity.ShelterRequest;
import com.cozyplug.backend.exception.BadRequestException;
import com.cozyplug.backend.exception.ConflictException;
import com.cozyplug.backend.repository.AllocationRepository;
import com.cozyplug.backend.repository.DonationRepository;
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

class AllocationServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-20T06:30:00Z");

    private AllocationRepository allocationRepository;
    private DonationRepository donationRepository;
    private ShelterRequestRepository shelterRequestRepository;
    private AllocationService service;

    @BeforeEach
    void setUp() {
        allocationRepository = mock(AllocationRepository.class);
        donationRepository = mock(DonationRepository.class);
        shelterRequestRepository = mock(ShelterRequestRepository.class);
        service = new AllocationService(
                allocationRepository,
                donationRepository,
                shelterRequestRepository,
                new AllocationMatcher(),
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    @Test
    void createAllocationReservesFullDonationWhenExhausted() {
        Donation donation = donation("don-1", 10, DonationStatus.AVAILABLE);
        ShelterRequest request = shelterRequest("req-1", 10, RequestStatus.CRITICAL);
        when(donationRepository.findById("don-1")).thenReturn(Optional.of(donation));
        when(shelterRequestRepository.findById("req-1")).thenReturn(Optional.of(request));
        when(allocationRepository.findAll()).thenReturn(List.of());
        when(allocationRepository.save(any(Allocation.class))).thenAnswer(inv -> inv.getArgument(0));

        Allocation created = service.createAllocation(new AllocationRequest("don-1", "req-1", null));

        assertThat(created.getQuantity()).isEqualTo(10);
        assertThat(created.getStatus()).isEqualTo(AllocationStatus.ASSIGNED);
        assertThat(donation.getQuantity()).isZero();
        assertThat(donation.getStatus()).isEqualTo(DonationStatus.RESERVED);
        verify(donationRepository).save(donation);
    }

    @Test
    void createAllocationPreventsDuplicateAssignment() {
        Donation donation = donation("don-1", 10, DonationStatus.AVAILABLE);
        ShelterRequest request = shelterRequest("req-1", 20, RequestStatus.HIGH);
        Allocation existing = new Allocation("a-1", "don-1", "req-1", 5, 90, AllocationStatus.ASSIGNED,
                "Coats", "WINTER_ESSENTIALS", "Hyderabad", "North Hall", "REQ-1", "Coats", NOW, NOW);

        when(donationRepository.findById("don-1")).thenReturn(Optional.of(donation));
        when(shelterRequestRepository.findById("req-1")).thenReturn(Optional.of(request));
        when(allocationRepository.findAll()).thenReturn(List.of(existing));

        assertThatThrownBy(() -> service.createAllocation(new AllocationRequest("don-1", "req-1", 5)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already assigned");
    }

    @Test
    void createAllocationRejectsUnavailableDonationAndOverAllocation() {
        Donation reserved = donation("don-1", 5, DonationStatus.RESERVED);
        ShelterRequest request = shelterRequest("req-1", 10, RequestStatus.OPEN);
        when(donationRepository.findById("don-1")).thenReturn(Optional.of(reserved));
        when(shelterRequestRepository.findById("req-1")).thenReturn(Optional.of(request));

        assertThatThrownBy(() -> service.createAllocation(new AllocationRequest("don-1", "req-1", 2)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("not available");

        Donation available = donation("don-2", 5, DonationStatus.AVAILABLE);
        when(donationRepository.findById("don-2")).thenReturn(Optional.of(available));
        when(allocationRepository.findAll()).thenReturn(List.of());

        assertThatThrownBy(() -> service.createAllocation(new AllocationRequest("don-2", "req-1", 6)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("only 5 available");
    }

    @Test
    void confirmAllocationMarksDonationDonatedAndRequestFulfilled() {
        Allocation allocation = new Allocation("a-1", "don-1", "req-1", 10, 95, AllocationStatus.ASSIGNED,
                "Coats", "WINTER_ESSENTIALS", "Hyderabad", "North Hall", "REQ-1", "Coats", NOW, NOW);
        Donation donation = donation("don-1", 0, DonationStatus.RESERVED);
        ShelterRequest request = shelterRequest("req-1", 10, RequestStatus.CRITICAL);

        when(allocationRepository.findById("a-1")).thenReturn(Optional.of(allocation));
        when(donationRepository.findById("don-1")).thenReturn(Optional.of(donation));
        when(shelterRequestRepository.findById("req-1")).thenReturn(Optional.of(request));
        when(allocationRepository.findAll()).thenReturn(List.of(allocation));

        Allocation confirmed = service.confirmAllocation("a-1");

        assertThat(confirmed.getStatus()).isEqualTo(AllocationStatus.CONFIRMED);
        assertThat(donation.getStatus()).isEqualTo(DonationStatus.DONATED);
        assertThat(request.getStatus()).isEqualTo(RequestStatus.FULFILLED);
    }

    @Test
    void deleteAllocationRestoresDonationQuantityAndStatus() {
        Allocation allocation = new Allocation("a-1", "don-1", "req-1", 10, 95, AllocationStatus.ASSIGNED,
                "Coats", "WINTER_ESSENTIALS", "Hyderabad", "North Hall", "REQ-1", "Coats", NOW, NOW);
        Donation donation = donation("don-1", 0, DonationStatus.RESERVED);

        when(allocationRepository.findById("a-1")).thenReturn(Optional.of(allocation));
        when(allocationRepository.deleteById("a-1")).thenReturn(true);
        when(donationRepository.findById("don-1")).thenReturn(Optional.of(donation));

        service.deleteAllocation("a-1");

        assertThat(donation.getQuantity()).isEqualTo(10);
        assertThat(donation.getStatus()).isEqualTo(DonationStatus.AVAILABLE);
        verify(donationRepository).save(donation);
        verify(allocationRepository).deleteById("a-1");
    }

    @Test
    void deleteConfirmedAllocationThrowsConflict() {
        Allocation confirmed = new Allocation("a-1", "don-1", "req-1", 10, 95, AllocationStatus.CONFIRMED,
                "Coats", "WINTER_ESSENTIALS", "Hyderabad", "North Hall", "REQ-1", "Coats", NOW, NOW);
        when(allocationRepository.findById("a-1")).thenReturn(Optional.of(confirmed));

        assertThatThrownBy(() -> service.deleteAllocation("a-1"))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Confirmed allocations cannot be removed");
    }

    @Test
    void createAllocationRollsBackDonationWhenAllocationSaveFails() {
        Donation donation = donation("don-1", 10, DonationStatus.AVAILABLE);
        ShelterRequest request = shelterRequest("req-1", 10, RequestStatus.CRITICAL);
        when(donationRepository.findById("don-1")).thenReturn(Optional.of(donation));
        when(shelterRequestRepository.findById("req-1")).thenReturn(Optional.of(request));
        when(allocationRepository.findAll()).thenReturn(List.of());
        when(allocationRepository.save(any(Allocation.class)))
                .thenThrow(new RuntimeException("DynamoDB write failed"));

        assertThatThrownBy(() -> service.createAllocation(new AllocationRequest("don-1", "req-1", 10)))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("DynamoDB write failed");

        assertThat(donation.getQuantity()).isEqualTo(10);
        assertThat(donation.getStatus()).isEqualTo(DonationStatus.AVAILABLE);
        verify(donationRepository, org.mockito.Mockito.times(2)).save(donation);
    }

    @Test
    void createAllocationRejectsOverAllocationAgainstRemainingRequestQuantity() {
        Donation donation = donation("don-2", 8, DonationStatus.AVAILABLE);
        ShelterRequest request = shelterRequest("req-1", 10, RequestStatus.HIGH);
        Allocation existing = new Allocation("a-1", "don-1", "req-1", 6, 90, AllocationStatus.ASSIGNED,
                "Coats", "WINTER_ESSENTIALS", "Hyderabad", "North Hall", "REQ-1", "Coats", NOW, NOW);

        when(donationRepository.findById("don-2")).thenReturn(Optional.of(donation));
        when(shelterRequestRepository.findById("req-1")).thenReturn(Optional.of(request));
        when(allocationRepository.findAll()).thenReturn(List.of(existing));

        assertThatThrownBy(() -> service.createAllocation(new AllocationRequest("don-2", "req-1", 5)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("only 4 still needed");
    }

    @Test
    void partialConfirmationMarksRequestInTransitUntilFullyConfirmed() {
        Allocation partial = new Allocation("a-1", "don-1", "req-1", 6, 90, AllocationStatus.ASSIGNED,
                "Coats", "WINTER_ESSENTIALS", "Hyderabad", "North Hall", "REQ-1", "Coats", NOW, NOW);
        Donation donation = donation("don-1", 4, DonationStatus.AVAILABLE);
        ShelterRequest request = shelterRequest("req-1", 10, RequestStatus.CRITICAL);

        when(allocationRepository.findById("a-1")).thenReturn(Optional.of(partial));
        when(allocationRepository.findAll()).thenReturn(List.of(partial));
        when(donationRepository.findById("don-1")).thenReturn(Optional.of(donation));
        when(shelterRequestRepository.findById("req-1")).thenReturn(Optional.of(request));

        service.confirmAllocation("a-1");

        assertThat(partial.getStatus()).isEqualTo(AllocationStatus.CONFIRMED);
        assertThat(donation.getStatus()).isEqualTo(DonationStatus.AVAILABLE);
        assertThat(request.getStatus()).isEqualTo(RequestStatus.IN_TRANSIT);
    }

    @Test
    void getWorkspaceExcludesCompletelyOrphanedAllocations() {
        Donation donation = donation("don-1", 5, DonationStatus.AVAILABLE);
        ShelterRequest request = shelterRequest("req-1", 10, RequestStatus.HIGH);
        Allocation valid = new Allocation("a-valid", "don-1", "req-1", 5, 92, AllocationStatus.ASSIGNED,
                "Coats", "WINTER_ESSENTIALS", "Hyderabad", "North Hall", "REQ-1", "Coats", NOW, NOW);
        Allocation orphaned = new Allocation("a-orphan", "missing-don", "missing-req", 10, 100, AllocationStatus.CONFIRMED,
                "Verify Coats", "WINTER_ESSENTIALS", "Hyderabad", "Verify Hall", "REQ-VERIFY", "Coats", NOW, NOW);

        when(donationRepository.findAll()).thenReturn(List.of(donation));
        when(shelterRequestRepository.findAll()).thenReturn(List.of(request));
        when(allocationRepository.findAll()).thenReturn(List.of(valid, orphaned));

        var workspace = service.getWorkspace();

        assertThat(workspace.allocations()).extracting(Allocation::getId).containsExactly("a-valid");
    }

    @Test
    void deleteAllocationHandlesMissingDonationAndRestoresOnFailure() {
        Allocation allocation = new Allocation("a-1", "don-1", "req-1", 6, 90, AllocationStatus.ASSIGNED,
                "Coats", "WINTER_ESSENTIALS", "Hyderabad", "North Hall", "REQ-1", "Coats", NOW, NOW);
        when(allocationRepository.findById("a-1")).thenReturn(Optional.of(allocation));
        when(allocationRepository.deleteById("a-1")).thenReturn(true);
        when(donationRepository.findById("don-1")).thenReturn(Optional.empty());

        service.deleteAllocation("a-1");

        verify(allocationRepository).deleteById("a-1");
    }

    @Test
    void deleteAllocationReSavesAllocationWhenDonationRestoreFails() {
        Allocation allocation = new Allocation("a-1", "don-1", "req-1", 6, 90, AllocationStatus.ASSIGNED,
                "Coats", "WINTER_ESSENTIALS", "Hyderabad", "North Hall", "REQ-1", "Coats", NOW, NOW);
        Donation donation = donation("don-1", 0, DonationStatus.RESERVED);
        when(allocationRepository.findById("a-1")).thenReturn(Optional.of(allocation));
        when(allocationRepository.deleteById("a-1")).thenReturn(true);
        when(donationRepository.findById("don-1")).thenReturn(Optional.of(donation));
        when(donationRepository.save(donation)).thenThrow(new RuntimeException("Restore failed"));

        assertThatThrownBy(() -> service.deleteAllocation("a-1"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Restore failed");

        verify(allocationRepository).save(allocation);
    }

    private Donation donation(String id, int qty, DonationStatus status) {
        return new Donation(id, "donor-1", "Winter Coats", "Warm coats", DonationCategory.WINTER_ESSENTIALS, qty, "Hyderabad", status, NOW, NOW);
    }

    private ShelterRequest shelterRequest(String id, int qty, RequestStatus status) {
        return new ShelterRequest(id, "REQ-1", "North Hall", "Elena", "Lead", "Coats", InventoryCategory.COATS, qty, status, 2.0, NOW.toString(), null, null);
    }
}
