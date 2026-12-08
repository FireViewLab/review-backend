package com.example.fireview.domain.wishlist.repository;

import com.example.fireview.domain.wishlist.entity.Wishlist;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface WishlistRepository extends JpaRepository<Wishlist, Long> {

    List<Wishlist> findByUser_IdOrderByCreatedAtDesc(Long userId);

    Optional<Wishlist> findByUser_IdAndProduct_Id(Long userId, Long productId);

    boolean existsByUser_IdAndProduct_Id(Long userId, Long productId);

    void deleteByUser_IdAndProduct_Id(Long userId, Long productId);

    long countByUser_Id(Long userId);

    /** 고른 상품들을 내 찜에서 한 문장으로 지운다. 찜에 없는 번호는 무시한다 */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM Wishlist x WHERE x.user.id = :userId AND x.product.id IN :productIds")
    int deleteOfUserAndProducts(@Param("userId") Long userId, @Param("productIds") Collection<Long> productIds);

    /** 회원 탈퇴(UserDataPurger). 행마다 DELETE 를 보내지 않고 한 문장으로 지운다 */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM Wishlist x WHERE x.user.id = :userId")
    int deleteAllOfUser(@Param("userId") Long userId);
}
