package com.example.fireview.domain.cart.repository;

import com.example.fireview.domain.cart.entity.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CartRepository extends JpaRepository<CartItem, Long> {

    List<CartItem> findByUser_IdOrderByCreatedAtDesc(Long userId);

    Optional<CartItem> findByUser_IdAndProduct_Id(Long userId, Long productId);

    boolean existsByUser_IdAndProduct_Id(Long userId, Long productId);

    void deleteByUser_IdAndProduct_Id(Long userId, Long productId);

    /** 장바구니에 담긴 상품 종류 수 (상단바 뱃지) */
    long countByUser_Id(Long userId);

    /** 장바구니에 담긴 수량 합계. 비어 있으면 0 */
    @Query("SELECT COALESCE(SUM(c.quantity), 0) FROM CartItem c WHERE c.user.id = :userId")
    long sumQuantityByUserId(@Param("userId") Long userId);

    @Query("SELECT SUM(c.product.price * c.quantity) FROM CartItem c WHERE c.user.id = :userId")
    Long sumTotalByUserId(Long userId);

    /** 고른 상품들을 내 장바구니에서 한 문장으로 뺀다. 장바구니에 없는 번호는 무시한다 */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM CartItem x WHERE x.user.id = :userId AND x.product.id IN :productIds")
    int deleteOfUserAndProducts(@Param("userId") Long userId, @Param("productIds") Collection<Long> productIds);

    /** 장바구니 비우기와 회원 탈퇴(UserDataPurger). 행마다 DELETE 를 보내지 않고 한 문장으로 지운다 */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM CartItem x WHERE x.user.id = :userId")
    int deleteAllOfUser(@Param("userId") Long userId);
}
