package edu.sst.independentmakersmarketplace.service;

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
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business logic for managing {@link Product} listings.
 */
@Service
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;
    private final SellerProfileRepository sellerProfileRepository;

    public ProductService(
            ProductRepository productRepository,
            SellerProfileRepository sellerProfileRepository) {
        this.productRepository = productRepository;
        this.sellerProfileRepository = sellerProfileRepository;
    }

    @Transactional
    public ProductResponse create(ProductCreateRequest request) {
        String productName = ServiceInputHelper.requireNonBlank(request.productName(), "productName", 150);
        SellerProfile owner = loadOwner(request.ownerId());

        Product product = new Product(
                productName,
                ServiceInputHelper.normalizeOptionalText(request.description(), "description", 2000),
                ServiceInputHelper.normalizeTags(request.categoryTags(), "categoryTags", false),
                owner
        );
        return toResponse(productRepository.save(product));
    }

    public List<ProductResponse> findAll() {
        return productRepository.findAll(Sort.by(Sort.Direction.ASC, "id"))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public ProductResponse findById(Long id) {
        return toResponse(loadProduct(id));
    }

    @Transactional
    public ProductResponse replace(Long id, ProductReplaceRequest request) {
        Product existing = loadProduct(id);
        String productName = ServiceInputHelper.requireNonBlank(request.productName(), "productName", 150);
        SellerProfile owner = loadOwner(request.ownerId());

        existing.setProductName(productName);
        existing.setDescription(
                ServiceInputHelper.normalizeOptionalText(request.description(), "description", 2000));
        existing.setCategoryTags(
                ServiceInputHelper.normalizeTags(request.categoryTags(), "categoryTags", false));
        existing.setOwner(owner);

        return toResponse(productRepository.save(existing));
    }

    @Transactional
    public ProductResponse patch(Long id, ProductPatchRequest request) {
        Product existing = loadProduct(id);

        if (request.isProductNameProvided()) {
            existing.setProductName(
                    ServiceInputHelper.requireNonBlank(request.getProductName(), "productName", 150));
        }
        if (request.isDescriptionProvided()) {
            existing.setDescription(
                    ServiceInputHelper.normalizeOptionalText(request.getDescription(), "description", 2000));
        }
        if (request.isCategoryTagsProvided()) {
            existing.setCategoryTags(
                    ServiceInputHelper.normalizeTags(request.getCategoryTags(), "categoryTags", true));
        }
        if (request.isOwnerIdProvided()) {
            existing.setOwner(loadOwner(request.getOwnerId()));
        }

        return toResponse(productRepository.save(existing));
    }

    public List<ProductResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            return List.of();
        }
        return productRepository.findDistinctByTag(tag.trim())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public List<ProductResponse> findByOwnerId(Long ownerId) {
        if (!sellerProfileRepository.existsById(ownerId)) {
            throw new ResourceNotFoundException("Seller profile not found with id: " + ownerId);
        }
        return productRepository.findByOwner_Id(ownerId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private Product loadProduct(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
    }

    private SellerProfile loadOwner(Long ownerId) {
        if (ownerId == null || ownerId <= 0) {
            throw new BadRequestException("ownerId must be a positive number");
        }
        return sellerProfileRepository.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Seller profile not found with id: " + ownerId));
    }

    private ProductResponse toResponse(Product entity) {
        return new ProductResponse(
                entity.getId(),
                entity.getProductName(),
                entity.getDescription(),
                new LinkedHashSet<>(entity.getCategoryTags()),
                entity.getOwner().getId()
        );
    }
}
