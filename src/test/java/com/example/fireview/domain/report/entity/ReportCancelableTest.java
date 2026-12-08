package com.example.fireview.domain.report.entity;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class ReportCancelableTest {

    @ParameterizedTest
    @EnumSource(ReportStatus.class)
    void 접수_상태에서만_취소할_수_있다(ReportStatus status) {
        Report report = Report.builder().status(status).build();

        assertThat(report.isCancelable()).isEqualTo(status == ReportStatus.PENDING);
    }
}
