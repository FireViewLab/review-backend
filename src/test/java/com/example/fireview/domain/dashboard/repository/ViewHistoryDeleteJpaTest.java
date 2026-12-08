package com.example.fireview.domain.dashboard.repository;

import com.example.fireview.domain.dashboard.entity.ViewHistory;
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

import static org.assertj.core.api.Assertions.assertThat;

/** 최근 본 상품 삭제 쿼리가 내 기록 중 그 상품만 지우는지 확인한다 */
@DataJpaTest
@ActiveProfiles("test")
class ViewHistoryDeleteJpaTest {

    @Autowired ViewHistoryRepository histories;
    @Autowired UserRepository users;
    @Autowired ProductRepository products;
    @Autowired EntityManager em;

    private User user(String email) {
        return users.save(User.builder().email(email).nickname(email).provider(OAuthProvider.LOCAL).build());
    }

    private Product product(long id) {
        return products.save(Product.builder().id(id).name("상품 " + id).platform("KURLY").build());
    }

    private void view(User user, Product product) {
        histories.save(ViewHistory.builder().user(user).product(product).build());
    }

    @Test
    void 같은_상품을_여러_번_본_기록을_모두_지우고_다른_상품과_남의_기록은_남긴다() {
        User me = user("me@test.com");
        User other = user("other@test.com");
        Product knit = product(1L);
        Product coat = product(2L);
        view(me, knit);
        view(me, knit);
        view(me, coat);
        view(other, knit);
        em.flush();
        em.clear();

        assertThat(histories.deleteOfUserAndProduct(me.getId(), knit.getId())).isEqualTo(2);

        assertThat(histories.findAll()).extracting(h -> h.getUser().getId() + ":" + h.getProduct().getId())
                .containsExactlyInAnyOrder(me.getId() + ":" + coat.getId(), other.getId() + ":" + knit.getId());
    }

    @Test
    void 본_적_없는_상품이면_아무것도_지우지_않는다() {
        User me = user("me@test.com");
        view(me, product(1L));
        em.flush();

        assertThat(histories.deleteOfUserAndProduct(me.getId(), 999L)).isZero();
        assertThat(histories.count()).isEqualTo(1);
    }
}
