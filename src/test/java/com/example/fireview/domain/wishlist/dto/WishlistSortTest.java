package com.example.fireview.domain.wishlist.dto;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class WishlistSortTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 12, 1, 9, 0);

    private static WishlistResponse item(long id, Long price, Double avgRti, int addedMinutes) {
        return new WishlistResponse(id, id, "상품 " + id, null, price, null, "KURLY",
                avgRti, null, null, null, null, T.plusMinutes(addedMinutes));
    }

    // 1: 3만원·신뢰도 80·가장 먼저 찜, 2: 1만원·신뢰도 없음, 3: 가격 없음·신뢰도 50·가장 최근
    private final List<WishlistResponse> items = List.of(
            item(1, 30000L, 80.0, 0),
            item(2, 10000L, null, 1),
            item(3, null, 50.0, 2));

    private static List<Long> ids(List<WishlistResponse> sorted) {
        return sorted.stream().map(WishlistResponse::productId).toList();
    }

    @Test
    void 최근순과_오래된순은_찜한_시각으로_정렬한다() {
        assertThat(ids(WishlistSort.LATEST.sort(items))).containsExactly(3L, 2L, 1L);
        assertThat(ids(WishlistSort.OLDEST.sort(items))).containsExactly(1L, 2L, 3L);
    }

    @Test
    void 가격순은_어느_방향이든_가격_없는_상품을_맨_뒤로_보낸다() {
        assertThat(ids(WishlistSort.PRICE_ASC.sort(items))).containsExactly(2L, 1L, 3L);
        assertThat(ids(WishlistSort.PRICE_DESC.sort(items))).containsExactly(1L, 2L, 3L);
    }

    @Test
    void 신뢰도순은_분석_전_상품을_맨_뒤로_보낸다() {
        assertThat(ids(WishlistSort.TRUST_DESC.sort(items))).containsExactly(1L, 3L, 2L);
    }

    @Test
    void 값이_같으면_최근에_찜한_것이_앞이다() {
        List<WishlistResponse> same = List.of(item(1, 10000L, null, 0), item(2, 10000L, null, 5));

        assertThat(ids(WishlistSort.PRICE_ASC.sort(same))).containsExactly(2L, 1L);
    }
}
