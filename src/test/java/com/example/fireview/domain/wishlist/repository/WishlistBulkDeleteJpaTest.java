package com.example.fireview.domain.wishlist.repository;

import com.example.fireview.domain.product.entity.Product;
import com.example.fireview.domain.product.repository.ProductRepository;
import com.example.fireview.domain.user.entity.OAuthProvider;
import com.example.fireview.domain.user.entity.User;
import com.example.fireview.domain.user.repository.UserRepository;
import com.example.fireview.domain.wishlist.entity.Wishlist;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** 찜 여러 개 삭제 쿼리가 내 찜 중 고른 상품만 지우는지 확인한다 */
@DataJpaTest
@ActiveProfiles("test")
class WishlistBulkDeleteJpaTest {

    @Autowired WishlistRepository wishlists;
    @Autowired UserRepository users;
    @Autowired ProductRepository products;
    @Autowired EntityManager em;

    private User user(String email) {
        return users.save(User.builder().email(email).nickname(email).provider(OAuthProvider.LOCAL).build());
    }

    private Product product(long id) {
        return products.save(Product.builder().id(id).name("상품 " + id).platform("KURLY").build());
    }

    private void wish(User user, Product product) {
        wishlists.save(Wishlist.builder().user(user).product(product).build());
    }

    @Test
    void 고른_상품만_지우고_안_고른_찜과_남의_찜은_남긴다() {
        User me = user("me@test.com");
        User other = user("other@test.com");
        Product p1 = product(1L);
        Product p2 = product(2L);
        Product p3 = product(3L);
        wish(me, p1);
        wish(me, p2);
        wish(me, p3);
        wish(other, p1);
        em.flush();
        em.clear();

        assertThat(wishlists.deleteOfUserAndProducts(me.getId(), List.of(1L, 2L, 999L))).isEqualTo(2);

        assertThat(wishlists.findAll()).extracting(w -> w.getUser().getId() + ":" + w.getProduct().getId())
                .containsExactlyInAnyOrder(me.getId() + ":3", other.getId() + ":1");
    }
}
