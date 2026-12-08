package com.example.fireview.domain.dashboard.service;

import com.example.fireview.domain.dashboard.dto.DashboardResponse;
import com.example.fireview.domain.dashboard.entity.ViewHistory;
import com.example.fireview.domain.dashboard.repository.ViewHistoryRepository;
import com.example.fireview.domain.product.dto.ProductResponse;
import com.example.fireview.domain.product.entity.Product;
import com.example.fireview.domain.product.repository.ProductRepository;
import com.example.fireview.domain.user.entity.OAuthProvider;
import com.example.fireview.domain.user.entity.User;
import com.example.fireview.domain.user.repository.UserRepository;
import com.example.fireview.domain.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

/** 최근 본 상품을 지우면 대시보드의 최근 본 상품에서 빠진다 */
@DataJpaTest
@ActiveProfiles("test")
@Import({DashboardService.class, SearchKeywordCounter.class})
class DashboardRecentViewDeleteTest {

    private static final String EMAIL = "u@test.com";

    @Autowired DashboardService dashboardService;
    @Autowired ProductRepository productRepository;
    @Autowired UserRepository userRepository;
    @Autowired ViewHistoryRepository viewHistoryRepository;
    @MockitoBean UserService userService;

    private User user;
    private Product knit;
    private Product coat;

    @BeforeEach
    void setUp() {
        user = userRepository.save(User.builder().email(EMAIL).nickname("u").provider(OAuthProvider.LOCAL).build());
        given(userService.findByEmail(EMAIL)).willReturn(user);
        knit = productRepository.save(Product.builder().id(1L).name("니트").platform("KURLY").build());
        coat = productRepository.save(Product.builder().id(2L).name("코트").platform("KURLY").build());
        viewHistoryRepository.save(ViewHistory.builder().user(user).product(knit).build());
        viewHistoryRepository.save(ViewHistory.builder().user(user).product(coat).build());
    }

    private java.util.List<String> recentNames() {
        DashboardResponse res = dashboardService.getDashboard(EMAIL);
        return res.recentProducts().stream().map(ProductResponse::name).toList();
    }

    @Test
    void 한_상품을_지우면_최근_본_상품에서_빠진다() {
        assertThat(dashboardService.removeRecentView(EMAIL, knit.getId())).isEqualTo(1);

        assertThat(recentNames()).containsExactly("코트");
    }

    @Test
    void 전체를_비우면_최근_본_상품이_빈다() {
        assertThat(dashboardService.clearRecentViews(EMAIL)).isEqualTo(2);

        assertThat(recentNames()).isEmpty();
    }

    @Test
    void 본_적_없는_상품을_지워도_예외_없이_0이다() {
        assertThat(dashboardService.removeRecentView(EMAIL, 999L)).isZero();

        assertThat(recentNames()).containsExactlyInAnyOrder("니트", "코트");
    }
}
