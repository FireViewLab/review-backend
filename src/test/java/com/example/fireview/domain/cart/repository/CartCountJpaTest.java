package com.example.fireview.domain.cart.repository;

import com.example.fireview.domain.cart.entity.CartItem;
import com.example.fireview.domain.product.entity.Product;
import com.example.fireview.domain.product.repository.ProductRepository;
import com.example.fireview.domain.user.entity.OAuthProvider;
import com.example.fireview.domain.user.entity.User;
import com.example.fireview.domain.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/** 상단바 뱃지에 쓰는 장바구니 종류 수와 수량 합계 */
@DataJpaTest
@ActiveProfiles("test")
class CartCountJpaTest {

    @Autowired CartRepository carts;
    @Autowired UserRepository users;
    @Autowired ProductRepository products;

    private User user(String email) {
        return users.save(User.builder().email(email).nickname(email).provider(OAuthProvider.LOCAL).build());
    }

    @Test
    void 내_장바구니의_종류_수와_수량_합계를_센다() {
        User me = user("me@test.com");
        User other = user("other@test.com");
        Product p1 = products.save(Product.builder().id(1L).name("상품 1").platform("KURLY").build());
        Product p2 = products.save(Product.builder().id(2L).name("상품 2").platform("KURLY").build());
        carts.save(CartItem.builder().user(me).product(p1).quantity(3).build());
        carts.save(CartItem.builder().user(me).product(p2).quantity(2).build());
        carts.save(CartItem.builder().user(other).product(p1).quantity(9).build());

        assertThat(carts.countByUser_Id(me.getId())).isEqualTo(2);
        assertThat(carts.sumQuantityByUserId(me.getId())).isEqualTo(5);
    }

    @Test
    void 비어_있으면_둘_다_0이다() {
        User me = user("me@test.com");

        assertThat(carts.countByUser_Id(me.getId())).isZero();
        assertThat(carts.sumQuantityByUserId(me.getId())).isZero();
    }
}
