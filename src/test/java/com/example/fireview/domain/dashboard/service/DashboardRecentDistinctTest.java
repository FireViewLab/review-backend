package com.example.fireview.domain.dashboard.service;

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

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

/** 같은 상품을 여러 번 열어도 최근 본 상품에는 한 번만, 마지막으로 본 순서대로 나온다 */
@DataJpaTest
@ActiveProfiles("test")
@Import({DashboardService.class, SearchKeywordCounter.class})
class DashboardRecentDistinctTest {

    private static final String EMAIL = "u@test.com";

    @Autowired DashboardService dashboardService;
    @Autowired ProductRepository productRepository;
    @Autowired UserRepository userRepository;
    @Autowired ViewHistoryRepository viewHistoryRepository;
    @MockitoBean UserService userService;

    private User user;
    private final LocalDateTime base = LocalDateTime.of(2026, 12, 1, 9, 0);
    private int minutes;

    @BeforeEach
    void setUp() {
        user = userRepository.save(User.builder().email(EMAIL).nickname("u").provider(OAuthProvider.LOCAL).build());
        given(userService.findByEmail(EMAIL)).willReturn(user);
    }

    private Product product(long id) {
        return productRepository.save(Product.builder().id(id).name("상품 " + id).platform("KURLY").build());
    }

    /** 저장 시각을 1분씩 늘린다. @PrePersist 가 now 로 덮으므로 저장 뒤에 바꾼다 */
    private void view(Product product) {
        ViewHistory h = viewHistoryRepository.save(ViewHistory.builder().user(user).product(product).build());
        h.setViewedAt(base.plusMinutes(minutes++));
        viewHistoryRepository.saveAndFlush(h);
    }

    private List<String> recentNames() {
        return dashboardService.getDashboard(EMAIL).recentProducts().stream().map(ProductResponse::name).toList();
    }

    @Test
    void 여러_번_본_상품은_한_번만_마지막으로_본_자리에_나온다() {
        Product a = product(1L);
        Product b = product(2L);
        view(a);
        view(b);
        view(a);
        view(a);

        assertThat(recentNames()).containsExactly("상품 1", "상품 2");
    }

    @Test
    void 한_상품만_계속_봐도_다른_상품이_밀려나지_않는다() {
        // 예전에는 최근 조회 기록 10건을 그대로 내려서, 한 상품을 10번 보면 나머지가 모두 사라졌다
        for (long id = 1; id <= 5; id++) view(product(id));
        Product hot = productRepository.findById(1L).orElseThrow();
        for (int i = 0; i < 12; i++) view(hot);

        assertThat(recentNames()).containsExactly("상품 1", "상품 5", "상품 4", "상품 3", "상품 2");
    }

    @Test
    void 서로_다른_상품은_최대_10개까지만_나온다() {
        for (long id = 1; id <= 12; id++) view(product(id));

        assertThat(recentNames()).hasSize(10).first().isEqualTo("상품 12");
    }
}
