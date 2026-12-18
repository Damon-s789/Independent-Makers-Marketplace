package edu.sst.independentmakersmarketplace.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import edu.sst.independentmakersmarketplace.dto.ProductReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.ProductResponse;
import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.exception.BadRequestException;
import edu.sst.independentmakersmarketplace.exception.ResourceNotFoundException;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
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

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private SellerProfileRepository sellerProfileRepository;

    @InjectMocks
    private ProductService productService;

    @Test
    void createPersistsProductWithExistingOwner() {
        SellerProfile owner = buildSeller(1L);
        when(sellerProfileRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> {
                    Product saved = invocation.getArgument(0);
                    saved.setId(10L);
                    return saved;
                });

        ProductCreateRequest request = new ProductCreateRequest(
                "Glazed tea mug",
                "Handmade blue stoneware mug",
                Set.of("drinkware"),
                1L
        );

        ProductResponse response = productService.create(request);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.productName()).isEqualTo("Glazed tea mug");
        assertThat(response.ownerId()).isEqualTo(1L);
        assertThat(response.categoryTags()).containsExactly("drinkware");
    }

    @Test
    void createThrowsWhenOwnerDoesNotExist() {
        when(sellerProfileRepository.findById(404L)).thenReturn(Optional.empty());

        ProductCreateRequest request = new ProductCreateRequest(
                "Glazed tea mug",
                "Handmade mug",
                Set.of("drinkware"),
                404L
        );

        assertThatThrownBy(() -> productService.create(request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void findByIdThrowsWhenProductMissing() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void replaceUpdatesAllProductFieldsAndOwner() {
        SellerProfile oldOwner = buildSeller(1L);
        SellerProfile newOwner = buildSeller(2L);
        Product existing = buildProduct(10L, "Old Mug", "Old desc", Set.of("drinkware"), oldOwner);

        when(productRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(sellerProfileRepository.findById(2L)).thenReturn(Optional.of(newOwner));
        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProductReplaceRequest request = new ProductReplaceRequest(
                "Carved Bowl",
                "Walnut salad bowl",
                Set.of("kitchenware", "woodwork"),
                2L
        );

        ProductResponse response = productService.replace(10L, request);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.productName()).isEqualTo("Carved Bowl");
        assertThat(response.ownerId()).isEqualTo(2L);
        assertThat(response.categoryTags()).containsExactlyInAnyOrder("kitchenware", "woodwork");
    }

    @Test
    void patchPreservesOmittedFieldsAndClearsTagsOnEmptySet() {
        SellerProfile owner = buildSeller(1L);
        Product existing = buildProduct(
                10L,
                "Glazed tea mug",
                "Handmade blue stoneware mug",
                new LinkedHashSet<>(List.of("drinkware", "ceramics")),
                owner
        );
        when(productRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProductPatchRequest patch = new ProductPatchRequest();
        patch.setCategoryTags(Set.of());

        ProductResponse response = productService.patch(10L, patch);

        assertThat(response.productName()).isEqualTo("Glazed tea mug");
        assertThat(response.description()).isEqualTo("Handmade blue stoneware mug");
        assertThat(response.ownerId()).isEqualTo(1L);
        assertThat(response.categoryTags()).isEmpty();
    }

    @Test
    void patchRejectsExplicitNullOnProductNameAndOwnerId() {
        SellerProfile owner = buildSeller(1L);
        Product existing = buildProduct(10L, "Mug", "Desc", Set.of("drinkware"), owner);
        when(productRepository.findById(10L)).thenReturn(Optional.of(existing));

        ProductPatchRequest nullName = new ProductPatchRequest();
        nullName.setProductName(null);
        assertThatThrownBy(() -> productService.patch(10L, nullName))
                .isInstanceOf(BadRequestException.class);

        ProductPatchRequest nullOwner = new ProductPatchRequest();
        nullOwner.setOwnerId(null);
        assertThatThrownBy(() -> productService.patch(10L, nullOwner))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void findByOwnerIdReturnsProductsWhenOwnerExists() {
        SellerProfile owner = buildSeller(1L);
        Product p1 = buildProduct(10L, "Mug", "Desc 1", Set.of("drinkware"), owner);
        Product p2 = buildProduct(11L, "Plate", "Desc 2", Set.of("tableware"), owner);

        when(sellerProfileRepository.existsById(1L)).thenReturn(true);
        when(productRepository.findByOwner_Id(1L)).thenReturn(List.of(p1, p2));

        List<ProductResponse> results = productService.findByOwnerId(1L);

        assertThat(results).hasSize(2);
        assertThat(results).extracting(ProductResponse::ownerId).containsOnly(1L);
    }

    @Test
    void findByOwnerIdThrowsWhenOwnerMissing() {
        when(sellerProfileRepository.existsById(999L)).thenReturn(false);

        assertThatThrownBy(() -> productService.findByOwnerId(999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    private SellerProfile buildSeller(Long id) {
        SellerProfile seller = new SellerProfile("Clay Studio", "clay" + id + "@example.test", "Desc", Set.of("ceramics"));
        seller.setId(id);
        return seller;
    }

    private Product buildProduct(Long id, String name, String desc, Set<String> tags, SellerProfile owner) {
        Product product = new Product(name, desc, tags, owner);
        product.setId(id);
        return product;
    }
}
