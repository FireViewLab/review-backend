package com.example.fireview.domain.wishlist.dto;

import lombok.RequiredArgsConstructor;

import java.util.Comparator;
import java.util.List;

import static java.util.Comparator.comparing;
import static java.util.Comparator.naturalOrder;
import static java.util.Comparator.nullsLast;
import static java.util.Comparator.reverseOrder;

/**
 * 찜 목록 정렬. 찜은 사용자당 수십 개라 DB 가 아니라 응답을 메모리에서 정렬한다.
 * 가격·신뢰도가 없는(분석 전) 상품은 어느 방향이든 맨 뒤로 보낸다.
 * 값이 같으면 최근에 찜한 것이 앞이다.
 */
@RequiredArgsConstructor
public enum WishlistSort {

    /** 최근에 찜한 순 (기본) */
    LATEST(comparing(WishlistResponse::addedAt, nullsLast(reverseOrder()))),
    /** 오래전에 찜한 순 */
    OLDEST(comparing(WishlistResponse::addedAt, nullsLast(naturalOrder()))),
    /** 가격 낮은 순 */
    PRICE_ASC(comparing(WishlistResponse::price, nullsLast(naturalOrder()))),
    /** 가격 높은 순 */
    PRICE_DESC(comparing(WishlistResponse::price, nullsLast(reverseOrder()))),
    /** 리뷰 신뢰도 높은 순 */
    TRUST_DESC(comparing(WishlistResponse::avgRti, nullsLast(reverseOrder())));

    private final Comparator<WishlistResponse> comparator;

    public List<WishlistResponse> sort(List<WishlistResponse> items) {
        Comparator<WishlistResponse> tieBreak = comparing(WishlistResponse::addedAt, nullsLast(reverseOrder()));
        return items.stream().sorted(comparator.thenComparing(tieBreak)).toList();
    }
}
