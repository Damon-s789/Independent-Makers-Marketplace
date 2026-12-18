package edu.sst.independentmakersmarketplace.repository;

import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Data access repository for {@link SellerProfile} entities.
 */
public interface SellerProfileRepository extends JpaRepository<SellerProfile, Long> {

    Optional<SellerProfile> findByEmailIgnoreCase(String email);

    @Query("""
            SELECT DISTINCT s
            FROM SellerProfile s
            JOIN s.makerCategories tag
            WHERE LOWER(tag) = LOWER(:tag)
            ORDER BY s.id ASC
            """)
    List<SellerProfile> findDistinctByTag(@Param("tag") String tag);
}
