package com.example.fireview.domain.feedback.entity;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class AnalysisFeedbackCancelableTest {

    @ParameterizedTest
    @EnumSource(AnalysisFeedbackStatus.class)
    void 접수_상태에서만_취소할_수_있다(AnalysisFeedbackStatus status) {
        AnalysisFeedback feedback = AnalysisFeedback.builder().status(status).build();

        assertThat(feedback.isCancelable()).isEqualTo(status == AnalysisFeedbackStatus.SUBMITTED);
    }
}
