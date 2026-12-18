package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.exception.DuplicateEmailException;
import edu.sst.independentmakersmarketplace.exception.ResourceNotFoundException;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import java.util.LinkedHashSet;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business logic for managing {@link SellerProfile} resources.
 */
@Service
@Transactional(readOnly = true)
public class SellerProfileService {

    private final SellerProfileRepository sellerProfileRepository;

    public SellerProfileService(SellerProfileRepository sellerProfileRepository) {
        this.sellerProfileRepository = sellerProfileRepository;
    }

    @Transactional
    public SellerProfileResponse create(SellerProfileCreateRequest request) {
        String shopName = ServiceInputHelper.requireNonBlank(request.shopName(), "shopName", 120);
        String email = ServiceInputHelper.validateEmail(request.email());
        ensureEmailAvailable(email, null);

        SellerProfile profile = new SellerProfile(
                shopName,
                email,
                ServiceInputHelper.normalizeOptionalText(request.shopDescription(), "shopDescription", 2000),
                ServiceInputHelper.normalizeTags(request.makerCategories(), "makerCategories", false)
        );
        return toResponse(sellerProfileRepository.save(profile));
    }

    public List<SellerProfileResponse> findAll() {
        return sellerProfileRepository.findAll(Sort.by(Sort.Direction.ASC, "id"))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public SellerProfileResponse findById(Long id) {
        return toResponse(loadProfile(id));
    }

    @Transactional
    public SellerProfileResponse replace(Long id, SellerProfileReplaceRequest request) {
        SellerProfile existing = loadProfile(id);
        String shopName = ServiceInputHelper.requireNonBlank(request.shopName(), "shopName", 120);
        String email = ServiceInputHelper.validateEmail(request.email());
        ensureEmailAvailable(email, id);

        existing.setShopName(shopName);
        existing.setEmail(email);
        existing.setShopDescription(
                ServiceInputHelper.normalizeOptionalText(request.shopDescription(), "shopDescription", 2000));
        existing.setMakerCategories(
                ServiceInputHelper.normalizeTags(request.makerCategories(), "makerCategories", false));

        return toResponse(sellerProfileRepository.save(existing));
    }

    @Transactional
    public SellerProfileResponse patch(Long id, SellerProfilePatchRequest request) {
        SellerProfile existing = loadProfile(id);

        if (request.isShopNameProvided()) {
            existing.setShopName(ServiceInputHelper.requireNonBlank(request.getShopName(), "shopName", 120));
        }
        if (request.isEmailProvided()) {
            String email = ServiceInputHelper.validateEmail(request.getEmail());
            ensureEmailAvailable(email, id);
            existing.setEmail(email);
        }
        if (request.isShopDescriptionProvided()) {
            existing.setShopDescription(
                    ServiceInputHelper.normalizeOptionalText(request.getShopDescription(), "shopDescription", 2000));
        }
        if (request.isMakerCategoriesProvided()) {
            existing.setMakerCategories(
                    ServiceInputHelper.normalizeTags(request.getMakerCategories(), "makerCategories", true));
        }

        return toResponse(sellerProfileRepository.save(existing));
    }

    public List<SellerProfileResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            return List.of();
        }
        return sellerProfileRepository.findDistinctByTag(tag.trim())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private SellerProfile loadProfile(Long id) {
        return sellerProfileRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Seller profile not found with id: " + id));
    }

    private void ensureEmailAvailable(String email, Long currentProfileId) {
        sellerProfileRepository.findByEmailIgnoreCase(email).ifPresent(found -> {
            if (currentProfileId == null || !found.getId().equals(currentProfileId)) {
                throw new DuplicateEmailException("A seller profile with email '" + email + "' already exists");
            }
        });
    }

    private SellerProfileResponse toResponse(SellerProfile entity) {
        return new SellerProfileResponse(
                entity.getId(),
                entity.getShopName(),
                entity.getEmail(),
                entity.getShopDescription(),
                new LinkedHashSet<>(entity.getMakerCategories())
        );
    }
}
