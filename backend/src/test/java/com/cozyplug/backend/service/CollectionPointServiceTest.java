package com.cozyplug.backend.service;

import com.cozyplug.backend.entity.CollectionPoint;
import com.cozyplug.backend.entity.CollectionPointStatus;
import com.cozyplug.backend.exception.BadRequestException;
import com.cozyplug.backend.exception.ResourceNotFoundException;
import com.cozyplug.backend.repository.CollectionPointRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CollectionPointServiceTest {

    private CollectionPointRepository repository;
    private CollectionPointService service;

    @BeforeEach
    void setUp() {
        repository = mock(CollectionPointRepository.class);
        service = new CollectionPointService(repository);
    }

    @Test
    void createGeneratesIdWhenMissing() {
        CollectionPoint input = samplePoint(null);
        when(repository.save(any(CollectionPoint.class))).thenAnswer(inv -> inv.getArgument(0));

        CollectionPoint created = service.create(input);

        assertThat(created.getId()).isNotBlank();
        verify(repository).save(input);
    }

    @Test
    void createPreservesProvidedIdTrimmed() {
        CollectionPoint input = samplePoint("  cp-1  ");
        when(repository.save(any(CollectionPoint.class))).thenAnswer(inv -> inv.getArgument(0));

        CollectionPoint created = service.create(input);

        assertThat(created.getId()).isEqualTo("cp-1");
    }

    @Test
    void getByIdThrowsNotFoundWhenMissing() {
        when(repository.findById("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById("missing"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("missing");
    }

    @Test
    void getByIdRejectsBlankId() {
        assertThatThrownBy(() -> service.getById("   "))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void updatePreservesPathId() {
        when(repository.findById("cp-1")).thenReturn(Optional.of(samplePoint("cp-1")));
        when(repository.save(any(CollectionPoint.class))).thenAnswer(inv -> inv.getArgument(0));

        CollectionPoint updatePayload = samplePoint("different-id");
        updatePayload.setName("Updated Hub");

        CollectionPoint updated = service.update("cp-1", updatePayload);

        assertThat(updated.getId()).isEqualTo("cp-1");
        assertThat(updated.getName()).isEqualTo("Updated Hub");
        verify(repository).save(updatePayload);
    }

    @Test
    void updateThrowsNotFoundWhenMissing() {
        when(repository.findById("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update("missing", samplePoint("x")))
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
        List<CollectionPoint> expected = List.of(samplePoint("cp-1"));
        when(repository.findAll()).thenReturn(expected);

        assertThat(service.getAll()).isEqualTo(expected);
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
}
