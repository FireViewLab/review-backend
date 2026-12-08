package com.example.fireview.domain.wishlist.service;

import com.example.fireview.domain.cart.entity.CartEvent;
import com.example.fireview.domain.cart.entity.CartItem;
import com.example.fireview.domain.cart.repository.CartEventRepository;
import com.example.fireview.domain.cart.repository.CartRepository;
import com.example.fireview.domain.cart.service.CartService;
import com.example.fireview.domain.product.entity.Product;
import com.example.fireview.domain.product.repository.ProductRepository;
import com.example.fireview.domain.product.service.ProductService;
import com.example.fireview.domain.user.entity.OAuthProvider;
import com.example.fireview.domain.user.entity.User;
import com.example.fireview.domain.user.repository.UserRepository;
import com.example.fireview.domain.user.service.UserService;
import com.example.fireview.domain.wishlist.entity.Wishlist;
import com.example.fireview.domain.wishlist.repository.WishlistRepository;
import com.example.fireview.global.exception.CustomException;
import com.example.fireview.global.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

/** 찜 ↔ 장바구니 옮기기를 실제 DB 로 확인한다 */
@DataJpaTest
@ActiveProfiles("test")
@Import({WishlistCartMoveService.class, CartService.class, WishlistCartMoveServiceTest.FixedClock.class})
class WishlistCartMoveServiceTest {

    private static final String EMAIL = "m@test.com";

    @TestConfiguration
    static class FixedClock {
        @Bean
        Clock clock() {
            return Clock.fixed(Instant.parse("2026-12-08T00:00:00Z"), ZoneId.of("Asia/Seoul"));
        }
    }

    @Autowired WishlistCartMoveService service;
    @Autowired WishlistRepository wishlists;
    @Autowired CartRepository carts;
    @Autowired CartEventRepository events;
    @Autowired UserRepository users;
    @Autowired ProductRepository products;
    @MockitoBean UserService userService;
    @MockitoBean ProductService productService;

    private User user;
    private Product tumbler;

    @BeforeEach
    void setUp() {
        user = users.save(User.builder().email(EMAIL).nickname("m").provider(OAuthProvider.LOCAL).build());
        tumbler = products.save(Product.builder().id(10L).name("텀블러").platform("KURLY").price(1000L).build());
        given(userService.findByEmail(EMAIL)).willReturn(user);
    }

    private void wish() {
        wishlists.save(Wishlist.builder().user(user).product(tumbler).build());
    }

    private void cart(int quantity) {
        carts.save(CartItem.builder().user(user).product(tumbler).quantity(quantity).build());
    }

    @Test
    void 찜을_장바구니로_옮기면_담기고_찜에서_빠지며_직접_담기_이력이_남는다() {
        wish();

        var item = service.moveToCart(EMAIL, 10L, 2);

        assertThat(item.quantity()).isEqualTo(2);
        assertThat(wishlists.existsByUser_IdAndProduct_Id(user.getId(), 10L)).isFalse();
        assertThat(carts.findByUser_IdAndProduct_Id(user.getId(), 10L)).isPresent();
        assertThat(events.findAll()).extracting(CartEvent::getSource).containsExactly(CartEvent.MANUAL);
    }

    @Test
    void 장바구니에_이미_있으면_수량을_더한다() {
        wish();
        cart(3);

        assertThat(service.moveToCart(EMAIL, 10L, 1).quantity()).isEqualTo(4);
    }

    @Test
    void 찜에_없는_상품은_404이고_장바구니에_담지_않는다() {
        assertThatThrownBy(() -> service.moveToCart(EMAIL, 10L, 1))
                .isInstanceOf(CustomException.class)
                .extracting(e -> ((CustomException) e).getErrorCode())
                .isEqualTo(ErrorCode.WISHLIST_NOT_FOUND);
        assertThat(carts.count()).isZero();
    }

    @Test
    void 수량이_1보다_작으면_400이다() {
        wish();

        assertThatThrownBy(() -> service.moveToCart(EMAIL, 10L, 0))
                .isInstanceOf(CustomException.class)
                .extracting(e -> ((CustomException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_INPUT);
        assertThat(wishlists.count()).isEqualTo(1);
    }

    @Test
    void 장바구니를_찜으로_옮기면_찜에_들어가고_장바구니에서_빠진다() {
        cart(2);

        var w = service.moveToWishlist(EMAIL, 10L);

        assertThat(w.productId()).isEqualTo(10L);
        assertThat(wishlists.existsByUser_IdAndProduct_Id(user.getId(), 10L)).isTrue();
        assertThat(carts.findByUser_IdAndProduct_Id(user.getId(), 10L)).isEmpty();
    }

    @Test
    void 이미_찜한_상품이면_찜을_하나만_두고_장바구니에서만_뺀다() {
        wish();
        cart(1);

        service.moveToWishlist(EMAIL, 10L);

        assertThat(wishlists.count()).isEqualTo(1);
        assertThat(carts.count()).isZero();
    }

    @Test
    void 장바구니에_없는_상품은_404다() {
        assertThatThrownBy(() -> service.moveToWishlist(EMAIL, 10L))
                .isInstanceOf(CustomException.class)
                .extracting(e -> ((CustomException) e).getErrorCode())
                .isEqualTo(ErrorCode.CART_ITEM_NOT_FOUND);
    }

    @Test
    void 옮기면서_장바구니_수량이_99개를_넘으면_막고_찜은_남긴다() {
        wish();
        cart(98);

        assertThatThrownBy(() -> service.moveToCart(EMAIL, 10L, 5))
                .isInstanceOf(CustomException.class)
                .extracting(e -> ((CustomException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_INPUT);
        assertThat(wishlists.count()).isEqualTo(1);
        assertThat(carts.findByUser_IdAndProduct_Id(user.getId(), 10L).orElseThrow().getQuantity()).isEqualTo(98);
    }
}
