package com.example.fireview.domain.report.repository;

import com.example.fireview.domain.product.entity.Product;
import com.example.fireview.domain.product.repository.ProductRepository;
import com.example.fireview.domain.report.entity.Report;
import com.example.fireview.domain.report.entity.ReportReason;
import com.example.fireview.domain.user.entity.OAuthProvider;
import com.example.fireview.domain.user.entity.User;
import com.example.fireview.domain.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/** 신고를 취소(삭제)하면 같은 리뷰를 다시 신고할 수 있다 */
@DataJpaTest
@ActiveProfiles("test")
class ReportCancelJpaTest {

    @Autowired ReportRepository reports;
    @Autowired UserRepository users;
    @Autowired ProductRepository products;
    @Autowired EntityManager em;

    @Test
    void 취소한_외부_리뷰_신고는_중복_검사에_걸리지_않아_다시_신고할_수_있다() {
        User me = users.save(User.builder().email("me@test.com").nickname("me").provider(OAuthProvider.LOCAL).build());
        Product product = products.save(Product.builder().id(1L).name("상품").platform("KURLY").build());
        Report first = reports.save(Report.builder().reporter(me).product(product).externalReviewId("r-1")
                .reason(ReportReason.AD_REVIEW).build());
        em.flush();

        reports.delete(first);
        em.flush();

        assertThat(reports.existsByReporter_IdAndProduct_IdAndExternalReviewId(me.getId(), 1L, "r-1")).isFalse();
        reports.save(Report.builder().reporter(me).product(product).externalReviewId("r-1")
                .reason(ReportReason.AD_REVIEW).build());
        em.flush();
        assertThat(reports.countByReporter_Id(me.getId())).isEqualTo(1);
    }
}
