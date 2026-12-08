package com.example.fireview.domain.notification.service;

import com.example.fireview.domain.notification.entity.Notification;
import com.example.fireview.domain.notification.repository.NotificationRepository;
import com.example.fireview.domain.user.entity.User;
import com.example.fireview.domain.user.repository.UserSettingRepository;
import com.example.fireview.domain.user.service.UserService;
import com.example.fireview.global.exception.CustomException;
import com.example.fireview.global.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 알림 삭제는 본인 알림만 지운다 */
class NotificationDeleteServiceTest {

    private static final String EMAIL = "me@test.com";

    private NotificationRepository repository;
    private NotificationService service;

    @BeforeEach
    void setUp() {
        repository = mock(NotificationRepository.class);
        UserService userService = mock(UserService.class);
        when(userService.findByEmail(EMAIL)).thenReturn(User.builder().id(1L).email(EMAIL).build());
        service = new NotificationService(repository, mock(UserSettingRepository.class), userService);
    }

    @Test
    void 내_알림을_지운다() {
        Notification mine = Notification.builder().id(10L).build();
        when(repository.findByIdAndReceiver_Id(10L, 1L)).thenReturn(Optional.of(mine));

        service.deleteNotification(10L, EMAIL);

        verify(repository).delete(mine);
    }

    @Test
    void 남의_알림이나_없는_알림은_404이고_지우지_않는다() {
        when(repository.findByIdAndReceiver_Id(99L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteNotification(99L, EMAIL))
                .isInstanceOf(CustomException.class)
                .extracting(e -> ((CustomException) e).getErrorCode())
                .isEqualTo(ErrorCode.NOTIFICATION_NOT_FOUND);
        verify(repository, never()).delete(any());
    }

    @Test
    void 읽은_알림_일괄_삭제는_지운_개수를_돌려준다() {
        when(repository.deleteReadOfUser(1L)).thenReturn(3);

        assertThat(service.deleteReadNotifications(EMAIL)).isEqualTo(3);
    }
}
