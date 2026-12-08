package com.example.fireview.domain.wishlist.service;

import com.example.fireview.domain.product.entity.Product;
import com.example.fireview.domain.product.service.ProductService;
import com.example.fireview.domain.user.entity.User;
import com.example.fireview.domain.user.service.UserService;
import com.example.fireview.domain.wishlist.dto.WishlistResponse;
import com.example.fireview.domain.wishlist.dto.WishlistSort;
import com.example.fireview.domain.wishlist.entity.Wishlist;
import com.example.fireview.domain.wishlist.repository.WishlistRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class WishlistSortServiceTest {

    private static final String EMAIL = "me@test.com";
    private static final LocalDateTime T = LocalDateTime.of(2026, 12, 1, 9, 0);

    private WishlistService service;

    private static Wishlist wish(long id, long price, int addedMinutes) {
        Product p = Product.builder().id(id).name("상품 " + id).platform("KURLY").price(price).build();
        return Wishlist.builder().id(id).product(p).createdAt(T.plusMinutes(addedMinutes)).build();
    }

    @BeforeEach
    void setUp() {
        WishlistRepository repository = mock(WishlistRepository.class);
        UserService userService = mock(UserService.class);
        when(userService.findByEmail(EMAIL)).thenReturn(User.builder().id(1L).email(EMAIL).build());
        // 저장소는 최근에 찜한 순으로 준다
        when(repository.findByUser_IdOrderByCreatedAtDesc(1L))
                .thenReturn(List.of(wish(3, 20000, 2), wish(2, 5000, 1), wish(1, 9000, 0)));
        service = new WishlistService(repository, userService, mock(ProductService.class));
    }

    private List<Long> ids(List<WishlistResponse> items) {
        return items.stream().map(WishlistResponse::productId).toList();
    }

    @Test
    void 정렬을_고르지_않으면_최근에_찜한_순이다() {
        assertThat(ids(service.getWishlist(EMAIL))).containsExactly(3L, 2L, 1L);
        assertThat(ids(service.getWishlist(EMAIL, null))).containsExactly(3L, 2L, 1L);
    }

    @Test
    void 가격_낮은_순으로_정렬한다() {
        assertThat(ids(service.getWishlist(EMAIL, WishlistSort.PRICE_ASC))).containsExactly(2L, 1L, 3L);
    }
}
