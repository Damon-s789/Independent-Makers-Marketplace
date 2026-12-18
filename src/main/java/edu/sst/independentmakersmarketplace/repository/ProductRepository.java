package edu.sst.independentmakersmarketplace.repository;

import edu.sst.independentmakersmarketplace.entity.Product;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Data access repository for {@link Product} entities.
 */
public interface ProductRepository extends JpaRepository<Product, Long> {

    @Query("""
            SELECT DISTINCT p
            FROM Product p
            JOIN p.categoryTags tag
            WHERE LOWER(tag) = LOWER(:tag)
            ORDER BY p.id ASC
            """)
    List<Product> findDistinctByTag(@Param("tag") String tag);

    List<Product> findByOwner_Id(Long ownerId);
}
