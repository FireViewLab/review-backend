package com.example.fireview.domain.cart.service;

import com.example.fireview.domain.cart.dto.CartSummaryResponse;
import com.example.fireview.domain.cart.entity.CartItem;
import com.example.fireview.domain.cart.repository.CartRepository;
import com.example.fireview.domain.product.entity.Product;
import com.example.fireview.domain.product.repository.ProductRepository;
import com.example.fireview.domain.product.service.ProductService;
import com.example.fireview.domain.user.entity.OAuthProvider;
import com.example.fireview.domain.user.entity.User;
import com.example.fireview.domain.user.repository.UserRepository;
import com.example.fireview.domain.user.service.UserService;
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
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

/** 장바구니 여러 개 삭제는 남은 장바구니(합계 포함)를 돌려준다 */
@DataJpaTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@ActiveProfiles("test")
@Import({CartService.class, CartBulkDeleteTest.SystemClock.class})
class CartBulkDeleteTest {

    private static final String EMAIL = "c@test.com";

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
    @Autowired jakarta.persistence.EntityManagerFactory emf;
    @MockitoBean UserService userService;
    @MockitoBean ProductService productService;

    @BeforeEach
    void setUp() {
        User user = users.save(User.builder().email(EMAIL).nickname("c").provider(OAuthProvider.LOCAL).build());
        given(userService.findByEmail(EMAIL)).willReturn(user);
        for (long id = 1; id <= 3; id++) {
            Product p = products.save(Product.builder().id(id).name("상품 " + id).platform("KURLY")
                    .price(id * 10000).build());
            carts.save(CartItem.builder().user(user).product(p).quantity(1).build());
        }
    }

    @Test
    void 고른_상품을_빼고_남은_장바구니와_합계를_돌려준다() {
        CartSummaryResponse left = cartService.removeFromCart(EMAIL, List.of(1L, 3L, 3L, 999L));

        assertThat(left.items()).extracting(i -> i.productId()).containsExactly(2L);
        assertThat(left.subtotal()).isEqualTo(20000L);
    }

    @Test
    void 전체_비우기는_삭제_문장_하나로_내_장바구니를_비운다() {
        var stats = emf.unwrap(org.hibernate.SessionFactory.class).getStatistics();
        stats.clear();

        cartService.clearCart(EMAIL);

        assertThat(carts.count()).isZero();
        // 예전에는 파생 삭제(deleteAllByUser_Id)라 행을 읽고 한 건씩 DELETE 를 보냈다
        assertThat(stats.getEntityDeleteCount()).isZero();
    }
}
