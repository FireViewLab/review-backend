package com.example.fireview.domain.feedback.service;

import com.example.fireview.domain.dataserver.service.DataProductTagService;
import com.example.fireview.domain.feedback.entity.AnalysisFeedback;
import com.example.fireview.domain.feedback.entity.AnalysisFeedbackStatus;
import com.example.fireview.domain.feedback.repository.AnalysisFeedbackRepository;
import com.example.fireview.domain.notification.service.NotificationService;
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

/** 분석 피드백 취소는 접수 상태인 내 피드백만 지운다 */
class AnalysisFeedbackCancelServiceTest {

    private static final String EMAIL = "me@test.com";

    private AnalysisFeedbackRepository repository;
    private AnalysisFeedbackService service;
    private final User me = User.builder().id(1L).email(EMAIL).build();

    @BeforeEach
    void setUp() {
        repository = mock(AnalysisFeedbackRepository.class);
        UserService userService = mock(UserService.class);
        when(userService.findByEmail(EMAIL)).thenReturn(me);
        service = new AnalysisFeedbackService(repository, mock(ReviewRepository.class),
                mock(DataProductTagService.class), userService, mock(NotificationService.class));
    }

    private AnalysisFeedback feedback(User submitter, AnalysisFeedbackStatus status) {
        AnalysisFeedback f = AnalysisFeedback.builder().id(7L).submitter(submitter).status(status).build();
        when(repository.findById(7L)).thenReturn(Optional.of(f));
        return f;
    }

    private void expectError(ErrorCode code) {
        assertThatThrownBy(() -> service.cancelMyFeedback(7L, EMAIL))
                .isInstanceOf(CustomException.class)
                .extracting(e -> ((CustomException) e).getErrorCode())
                .isEqualTo(code);
        verify(repository, never()).delete(any());
    }

    @Test
    void 접수_상태인_내_피드백을_지운다() {
        AnalysisFeedback f = feedback(me, AnalysisFeedbackStatus.SUBMITTED);

        service.cancelMyFeedback(7L, EMAIL);

        verify(repository).delete(f);
    }

    @Test
    void 검토가_시작됐으면_409다() {
        feedback(me, AnalysisFeedbackStatus.UNDER_REVIEW);

        expectError(ErrorCode.FEEDBACK_NOT_CANCELABLE);
    }

    @Test
    void 남의_피드백이면_403이다() {
        feedback(User.builder().id(99L).build(), AnalysisFeedbackStatus.SUBMITTED);

        expectError(ErrorCode.REPORT_FORBIDDEN);
    }

    @Test
    void 없는_피드백이면_404다() {
        when(repository.findById(7L)).thenReturn(Optional.empty());

        expectError(ErrorCode.FEEDBACK_NOT_FOUND);
    }
}
