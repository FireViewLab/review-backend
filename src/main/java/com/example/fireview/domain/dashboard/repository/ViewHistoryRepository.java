package com.example.fireview.domain.dashboard.repository;

import com.example.fireview.domain.dashboard.entity.ViewHistory;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ViewHistoryRepository extends JpaRepository<ViewHistory, Long> {
    /**
     * 최근 본 상품 번호. 같은 상품을 여러 번 봤어도 한 번만, 마지막으로 본 시각 순으로 준다.
     * 조회 기록을 그대로 자르면 한 상품을 반복해 본 만큼 다른 상품이 밀려난다.
     */
    @Query("SELECT v.product.id FROM ViewHistory v WHERE v.user.id = :userId "
            + "GROUP BY v.product.id ORDER BY MAX(v.viewedAt) DESC")
    List<Long> findRecentProductIds(@Param("userId") Long userId, Limit limit);
    boolean existsByUser_IdAndProduct_Id(Long userId, Long productId);

    /** 최근 본 상품에서 한 상품을 뺀다. 같은 상품을 여러 번 봤으면 그 기록을 모두 지운다 */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM ViewHistory x WHERE x.user.id = :userId AND x.product.id = :productId")
    int deleteOfUserAndProduct(@Param("userId") Long userId, @Param("productId") Long productId);

    /** 회원 탈퇴(UserDataPurger). 행마다 DELETE 를 보내지 않고 한 문장으로 지운다 */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM ViewHistory x WHERE x.user.id = :userId")
    int deleteAllOfUser(@Param("userId") Long userId);
}
