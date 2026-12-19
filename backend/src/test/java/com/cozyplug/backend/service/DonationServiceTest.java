
package com.cozyplug.backend.service;

import com.cozyplug.backend.entity.Donation;
import com.cozyplug.backend.entity.DonationCategory;
import com.cozyplug.backend.entity.DonationStatus;
import com.cozyplug.backend.exception.BadRequestException;
import com.cozyplug.backend.exception.ResourceNotFoundException;
import com.cozyplug.backend.repository.DonationRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class DonationServiceTest {

    private DonationRepository repository;
    private DonationService service;

    private static final Instant NOW =
            Instant.parse("2026-12-19T05:00:00Z");

    @BeforeEach
    void setUp() {
        repository = mock(DonationRepository.class);

        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

        service = new DonationService(repository, clock);
    }

    private Donation sampleDonation() {
        return new Donation(
                null,
                "donor-1",
                "Winter Blankets",
                "Warm blankets for people in need",
                DonationCategory.WINTER_ESSENTIALS,
                5,
                "Hyderabad",
                null,
                null,
                null
        );
    }

    @Test
    void createDonationSetsDefaultsAndSaves() {
        Donation donation = sampleDonation();

        when(repository.save(any(Donation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Donation result = service.createDonation(donation);

        assertThat(result.getId()).isNotBlank();
        assertThat(result.getStatus()).isEqualTo(DonationStatus.AVAILABLE);
        assertThat(result.getCreatedAt()).isEqualTo(NOW);
        assertThat(result.getUpdatedAt()).isEqualTo(NOW);

        verify(repository).save(donation);
    }

    @Test
    void createDonationRejectsNullDonation() {
        assertThatThrownBy(() -> service.createDonation(null))
                .isInstanceOf(BadRequestException.class);

        verifyNoInteractions(repository);
    }

    @Test
    void createDonationRejectsInvalidQuantity() {
        Donation donation = sampleDonation();
        donation.setQuantity(0);

        assertThatThrownBy(() -> service.createDonation(donation))
                .isInstanceOf(BadRequestException.class);

        verifyNoInteractions(repository);
    }

    @Test
    void createDonationRejectsMissingTitle() {
        Donation donation = sampleDonation();
        donation.setTitle(" ");

        assertThatThrownBy(() -> service.createDonation(donation))
                .isInstanceOf(BadRequestException.class);

        verifyNoInteractions(repository);
    }

    @Test
    void getDonationByIdReturnsDonationWhenFound() {
        Donation donation = sampleDonation();
        donation.setId("don-1");

        when(repository.findById("don-1"))
                .thenReturn(Optional.of(donation));

        Donation result = service.getDonationById("don-1");

        assertThat(result).isEqualTo(donation);
        verify(repository).findById("don-1");
    }

    @Test
    void getDonationByIdThrowsWhenMissing() {
        when(repository.findById("missing"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getDonationById("missing"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getAllDonationsReturnsAllRecords() {
        List<Donation> donations = List.of(sampleDonation());

        when(repository.findAll()).thenReturn(donations);

        assertThat(service.getAllDonations()).isEqualTo(donations);

        verify(repository).findAll();
    }

    @Test
    void deleteDonationDeletesExistingRecord() {
        when(repository.deleteById("don-1")).thenReturn(true);

        service.deleteDonation("don-1");

        verify(repository).deleteById("don-1");
    }

    @Test
    void deleteDonationThrowsWhenRecordMissing() {
        when(repository.deleteById("missing")).thenReturn(false);

        assertThatThrownBy(() -> service.deleteDonation("missing"))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
