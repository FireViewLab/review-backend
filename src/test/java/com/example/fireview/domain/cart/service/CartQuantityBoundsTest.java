package com.example.fireview.domain.cart.service;

import com.example.fireview.domain.cart.entity.CartItem;
import com.example.fireview.domain.cart.repository.CartRepository;
import com.example.fireview.domain.product.entity.Product;
import com.example.fireview.domain.product.repository.ProductRepository;
import com.example.fireview.domain.product.service.ProductService;
import com.example.fireview.domain.user.entity.OAuthProvider;
import com.example.fireview.domain.user.entity.User;
import com.example.fireview.domain.user.repository.UserRepository;
import com.example.fireview.domain.user.service.UserService;
import com.example.fireview.global.exception.CustomException;
import com.example.fireview.global.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Clock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

/** 직접 담기·수량 변경은 1~99개만 받는다 */
@DataJpaTest
@ActiveProfiles("test")
@Import({CartService.class, CartQuantityBoundsTest.SystemClock.class})
class CartQuantityBoundsTest {

    private static final String EMAIL = "q@test.com";

    @TestConfiguration
    static class SystemClock {
        @Bean
        Clock clock() {
            return Clock.systemDefaultZone();
        }
    }

    @Autowired CartService cartService;
    @Autowired CartRepository carts;
    @Autowired UserRepository users;
    @Autowired ProductRepository products;
    @MockitoBean UserService userService;
    @MockitoBean ProductService productService;

    private User user;
    private Product product;

    @BeforeEach
    void setUp() {
        user = users.save(User.builder().email(EMAIL).nickname("q").provider(OAuthProvider.LOCAL).build());
        product = products.save(Product.builder().id(10L).name("텀블러").platform("KURLY").price(1000L).build());
        given(userService.findByEmail(EMAIL)).willReturn(user);
        given(productService.findById(10L)).willReturn(product);
    }

    private static void expectInvalid(Runnable call) {
        assertThatThrownBy(call::run)
                .isInstanceOf(CustomException.class)
                .extracting(e -> ((CustomException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_INPUT);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -5})
    void 담을_때_1개보다_적으면_막고_이미_담긴_수량을_줄이지_않는다(int quantity) {
        carts.save(CartItem.builder().user(user).product(product).quantity(3).build());

        expectInvalid(() -> cartService.addToCart(EMAIL, 10L, quantity));

        assertThat(carts.findByUser_IdAndProduct_Id(user.getId(), 10L).orElseThrow().getQuantity()).isEqualTo(3);
    }

    @Test
    void 한_번에_99개보다_많이_담을_수_없다() {
        expectInvalid(() -> cartService.addToCart(EMAIL, 10L, 100));

        assertThat(carts.count()).isZero();
    }

    @Test
    void 담긴_수량과_합쳐_99개를_넘으면_막고_그대로_둔다() {
        carts.save(CartItem.builder().user(user).product(product).quantity(98).build());

        expectInvalid(() -> cartService.addToCart(EMAIL, 10L, 5));

        assertThat(carts.findByUser_IdAndProduct_Id(user.getId(), 10L).orElseThrow().getQuantity()).isEqualTo(98);
    }

    @Test
    void 합쳐서_딱_99개면_담긴다() {
        carts.save(CartItem.builder().user(user).product(product).quantity(98).build());

        assertThat(cartService.addToCart(EMAIL, 10L, 1).quantity()).isEqualTo(99);
    }

    @Test
    void 수량_변경도_99개를_넘을_수_없다() {
        carts.save(CartItem.builder().user(user).product(product).quantity(1).build());

        expectInvalid(() -> cartService.updateQuantity(EMAIL, 10L, 100));
        assertThat(cartService.updateQuantity(EMAIL, 10L, 99).quantity()).isEqualTo(99);
    }
}
