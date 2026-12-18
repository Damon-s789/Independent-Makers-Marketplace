package edu.sst.independentmakersmarketplace.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.exception.BadRequestException;
import edu.sst.independentmakersmarketplace.exception.DuplicateEmailException;
import edu.sst.independentmakersmarketplace.exception.ResourceNotFoundException;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
class SellerProfileServiceTest {

    @Mock
    private SellerProfileRepository sellerProfileRepository;

    @InjectMocks
    private SellerProfileService sellerProfileService;

    @Test
    void createPersistsProfileAndReturnsDto() {
        SellerProfileCreateRequest request = new SellerProfileCreateRequest(
                "Clay Studio",
                "clay@example.test",
                "Makes ceramic kitchenware",
                Set.of("ceramics")
        );
        when(sellerProfileRepository.findByEmailIgnoreCase("clay@example.test"))
                .thenReturn(Optional.empty());
        when(sellerProfileRepository.save(any(SellerProfile.class)))
                .thenAnswer(invocation -> {
                    SellerProfile saved = invocation.getArgument(0);
                    saved.setId(1L);
                    return saved;
                });

        SellerProfileResponse response = sellerProfileService.create(request);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.shopName()).isEqualTo("Clay Studio");
        assertThat(response.email()).isEqualTo("clay@example.test");
        assertThat(response.shopDescription()).isEqualTo("Makes ceramic kitchenware");
        assertThat(response.makerCategories()).containsExactly("ceramics");
    }

    @Test
    void createRejectsDuplicateEmailIgnoreCase() {
        SellerProfile existing = buildSeller(1L, "Clay Studio", "clay@example.test", "Desc", Set.of("ceramics"));
        when(sellerProfileRepository.findByEmailIgnoreCase("CLAY@EXAMPLE.TEST"))
                .thenReturn(Optional.of(existing));

        SellerProfileCreateRequest request = new SellerProfileCreateRequest(
                "Another Studio",
                "CLAY@EXAMPLE.TEST",
                "Other desc",
                Set.of("pottery")
        );

        assertThatThrownBy(() -> sellerProfileService.create(request))
                .isInstanceOf(DuplicateEmailException.class);
    }

    @Test
    void findAllReturnsMappedDtos() {
        SellerProfile first = buildSeller(1L, "Clay Studio", "clay@example.test", "Desc 1", Set.of("ceramics"));
        SellerProfile second = buildSeller(2L, "Wood Craft", "wood@example.test", "Desc 2", Set.of("woodwork"));
        when(sellerProfileRepository.findAll(Sort.by(Sort.Direction.ASC, "id")))
                .thenReturn(List.of(first, second));

        List<SellerProfileResponse> results = sellerProfileService.findAll();

        assertThat(results).hasSize(2);
        assertThat(results.get(0).shopName()).isEqualTo("Clay Studio");
        assertThat(results.get(1).shopName()).isEqualTo("Wood Craft");
    }

    @Test
    void findByIdThrowsWhenMissing() {
        when(sellerProfileRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sellerProfileService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void replaceUpdatesCompleteStateAndPreservesId() {
        SellerProfile existing = buildSeller(1L, "Clay Studio", "clay@example.test", "Old desc", Set.of("ceramics"));
        when(sellerProfileRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(sellerProfileRepository.findByEmailIgnoreCase("studio@example.test")).thenReturn(Optional.empty());
        when(sellerProfileRepository.save(any(SellerProfile.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        SellerProfileReplaceRequest request = new SellerProfileReplaceRequest(
                "Studio Updated",
                "studio@example.test",
                "New desc",
                Set.of("stoneware", "pottery")
        );

        SellerProfileResponse response = sellerProfileService.replace(1L, request);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.shopName()).isEqualTo("Studio Updated");
        assertThat(response.email()).isEqualTo("studio@example.test");
        assertThat(response.shopDescription()).isEqualTo("New desc");
        assertThat(response.makerCategories()).containsExactlyInAnyOrder("stoneware", "pottery");
    }

    @Test
    void patchUpdatesOnlySuppliedFields() {
        SellerProfile existing = buildSeller(
                1L,
                "Clay Studio",
                "clay@example.test",
                "Makes ceramic kitchenware",
                new LinkedHashSet<>(List.of("ceramics"))
        );
        when(sellerProfileRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(sellerProfileRepository.save(any(SellerProfile.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        SellerProfilePatchRequest patch = new SellerProfilePatchRequest();
        patch.setShopName("Clay Studio II");

        SellerProfileResponse response = sellerProfileService.patch(1L, patch);

        assertThat(response.shopName()).isEqualTo("Clay Studio II");
        assertThat(response.email()).isEqualTo("clay@example.test");
        assertThat(response.shopDescription()).isEqualTo("Makes ceramic kitchenware");
        assertThat(response.makerCategories()).containsExactly("ceramics");
    }

    @Test
    void patchRejectsExplicitNullOnRequiredField() {
        SellerProfile existing = buildSeller(1L, "Clay Studio", "clay@example.test", "Desc", Set.of("ceramics"));
        when(sellerProfileRepository.findById(1L)).thenReturn(Optional.of(existing));

        SellerProfilePatchRequest patch = new SellerProfilePatchRequest();
        patch.setShopName(null);

        assertThatThrownBy(() -> sellerProfileService.patch(1L, patch))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void patchClearsCategoriesWhenEmptySetProvided() {
        SellerProfile existing = buildSeller(
                1L,
                "Clay Studio",
                "clay@example.test",
                "Desc",
                new LinkedHashSet<>(List.of("ceramics"))
        );
        when(sellerProfileRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(sellerProfileRepository.save(any(SellerProfile.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        SellerProfilePatchRequest patch = new SellerProfilePatchRequest();
        patch.setMakerCategories(Set.of());

        SellerProfileResponse response = sellerProfileService.patch(1L, patch);

        assertThat(response.makerCategories()).isEmpty();
    }

    @Test
    void searchByTagDelegatesToRepositoryWithTrimmedTag() {
        SellerProfile seller = buildSeller(1L, "Clay Studio", "clay@example.test", "Desc", Set.of("CERAMICS"));
        when(sellerProfileRepository.findDistinctByTag("ceramics")).thenReturn(List.of(seller));

        List<SellerProfileResponse> results = sellerProfileService.searchByTag("  ceramics  ");

        verify(sellerProfileRepository).findDistinctByTag("ceramics");
        assertThat(results).hasSize(1);
    }

    @Test
    void searchByBlankTagReturnsEmptyList() {
        assertThat(sellerProfileService.searchByTag("   ")).isEmpty();
    }

    private SellerProfile buildSeller(
            Long id,
            String shopName,
            String email,
            String description,
            Set<String> categories) {
        SellerProfile seller = new SellerProfile(shopName, email, description, categories);
        seller.setId(id);
        return seller;
    }
}
