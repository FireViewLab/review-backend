package com.example.fireview.domain.cart.repository;

import com.example.fireview.domain.cart.entity.CartItem;
import com.example.fireview.domain.product.entity.Product;
import com.example.fireview.domain.product.repository.ProductRepository;
import com.example.fireview.domain.user.entity.OAuthProvider;
import com.example.fireview.domain.user.entity.User;
import com.example.fireview.domain.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** 장바구니 여러 개 삭제 쿼리가 내 장바구니 중 고른 상품만 빼는지 확인한다 */
@DataJpaTest
@ActiveProfiles("test")
class CartBulkDeleteJpaTest {

    @Autowired CartRepository carts;
    @Autowired UserRepository users;
    @Autowired ProductRepository products;
    @Autowired EntityManager em;

    private User user(String email) {
        return users.save(User.builder().email(email).nickname(email).provider(OAuthProvider.LOCAL).build());
    }

    private Product product(long id) {
        return products.save(Product.builder().id(id).name("상품 " + id).platform("KURLY").price(1000L).build());
    }

    private void cart(User user, Product product) {
        carts.save(CartItem.builder().user(user).product(product).quantity(1).build());
    }

    @Test
    void 고른_상품만_빼고_안_고른_상품과_남의_장바구니는_남긴다() {
        User me = user("me@test.com");
        User other = user("other@test.com");
        Product p1 = product(1L);
        Product p2 = product(2L);
        Product p3 = product(3L);
        cart(me, p1);
        cart(me, p2);
        cart(me, p3);
        cart(other, p1);
        em.flush();
        em.clear();

        assertThat(carts.deleteOfUserAndProducts(me.getId(), List.of(1L, 3L, 999L))).isEqualTo(2);

        assertThat(carts.findAll()).extracting(c -> c.getUser().getId() + ":" + c.getProduct().getId())
                .containsExactlyInAnyOrder(me.getId() + ":2", other.getId() + ":1");
    }
}
