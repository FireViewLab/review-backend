package com.example.fireview.domain.feedback.repository;

import com.example.fireview.domain.feedback.entity.AnalysisFeedback;
import com.example.fireview.domain.feedback.entity.AnalysisFeedbackType;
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

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 분석 피드백을 취소(삭제)하면 근거 신호 행까지 지워진다.
 * 신호는 컬렉션 테이블에 따로 있어 일괄 DELETE 로 지우면 외래 키에 막힌다. 엔티티로 지워야 한다.
 */
@DataJpaTest
@ActiveProfiles("test")
class AnalysisFeedbackCancelJpaTest {

    @Autowired AnalysisFeedbackRepository feedbacks;
    @Autowired UserRepository users;
    @Autowired ProductRepository products;
    @Autowired EntityManager em;

    @Test
    void 근거_신호가_있는_피드백도_신호와_함께_지운다() {
        User me = users.save(User.builder().email("me@test.com").nickname("me").provider(OAuthProvider.LOCAL).build());
        Product product = products.save(Product.builder().id(1L).name("상품").platform("KURLY").build());
        AnalysisFeedback f = feedbacks.save(AnalysisFeedback.builder().submitter(me).product(product)
                .externalReviewId("r-1").feedbackType(AnalysisFeedbackType.SCORE_MISMATCH)
                .relatedSignals(new ArrayList<>(List.of("TEXT_SHORT", "REPETITION"))).build());
        em.flush();
        em.clear();

        feedbacks.delete(feedbacks.findById(f.getId()).orElseThrow());
        em.flush();

        assertThat(feedbacks.count()).isZero();
        Number signals = (Number) em.createNativeQuery("SELECT COUNT(*) FROM analysis_feedback_signals").getSingleResult();
        assertThat(signals.longValue()).isZero();
    }
}
