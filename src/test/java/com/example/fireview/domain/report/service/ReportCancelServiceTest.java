package com.example.fireview.domain.report.service;

import com.example.fireview.domain.dataserver.service.DataProductTagService;
import com.example.fireview.domain.notification.service.NotificationService;
import com.example.fireview.domain.report.entity.Report;
import com.example.fireview.domain.report.entity.ReportStatus;
import com.example.fireview.domain.report.repository.ReportRepository;
import com.example.fireview.domain.review.repository.ReviewRepository;
import com.example.fireview.domain.user.entity.User;
import com.example.fireview.domain.user.service.UserService;
import com.example.fireview.global.exception.CustomException;
import com.example.fireview.global.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 내 신고 취소는 접수 상태에서만, 내 신고만 지운다 */
class ReportCancelServiceTest {

    private static final String EMAIL = "me@test.com";

    private ReportRepository repository;
    private ReportService service;

    @BeforeEach
    void setUp() {
        repository = mock(ReportRepository.class);
        UserService userService = mock(UserService.class);
        when(userService.findByEmail(EMAIL)).thenReturn(User.builder().id(1L).email(EMAIL).build());
        service = new ReportService(repository, mock(DataProductTagService.class), mock(ReviewRepository.class),
                userService, mock(NotificationService.class));
    }

    private Report report(ReportStatus status) {
        Report r = Report.builder().id(7L).status(status).build();
        when(repository.findByIdAndReporter_Id(7L, 1L)).thenReturn(Optional.of(r));
        return r;
    }

    @Test
    void 접수_상태면_지운다() {
        Report r = report(ReportStatus.PENDING);

        service.cancelMyReport(7L, EMAIL);

        verify(repository).delete(r);
    }

    @Test
    void 검토가_시작됐으면_409이고_지우지_않는다() {
        report(ReportStatus.UNDER_REVIEW);

        assertThatThrownBy(() -> service.cancelMyReport(7L, EMAIL))
                .isInstanceOf(CustomException.class)
                .extracting(e -> ((CustomException) e).getErrorCode())
                .isEqualTo(ErrorCode.REPORT_NOT_CANCELABLE);
        verify(repository, never()).delete(any());
    }

    @Test
    void 남의_신고나_없는_신고는_404다() {
        when(repository.findByIdAndReporter_Id(99L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.cancelMyReport(99L, EMAIL))
                .isInstanceOf(CustomException.class)
                .extracting(e -> ((CustomException) e).getErrorCode())
                .isEqualTo(ErrorCode.REPORT_NOT_FOUND);
        verify(repository, never()).delete(any());
    }
}
