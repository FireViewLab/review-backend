package com.example.fireview.domain.notification.service;

import com.example.fireview.domain.notification.entity.NotificationCategory;
import com.example.fireview.domain.notification.entity.NotificationType;
import com.example.fireview.domain.notification.repository.NotificationRepository;
import com.example.fireview.domain.user.entity.User;
import com.example.fireview.domain.user.repository.UserSettingRepository;
import com.example.fireview.domain.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.EnumSet;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 분류를 고르면 그 분류의 유형만, 안 고르면 모든 유형을 넘긴다 */
class NotificationFilterServiceTest {

    private static final String EMAIL = "me@test.com";
    private static final Pageable PAGE = PageRequest.of(0, 20);

    private NotificationRepository repository;
    private NotificationService service;

    @BeforeEach
    void setUp() {
        repository = mock(NotificationRepository.class);
        UserService userService = mock(UserService.class);
        when(userService.findByEmail(EMAIL)).thenReturn(User.builder().id(1L).email(EMAIL).build());
        when(repository.findFiltered(anyLong(), anyCollection(), anyBoolean(), any())).thenReturn(Page.empty());
        service = new NotificationService(repository, mock(UserSettingRepository.class), userService);
    }

    @Test
    void 분류를_고르면_그_분류의_유형만_넘긴다() {
        service.getMyNotifications(EMAIL, NotificationCategory.ANALYSIS, true, PAGE);

        verify(repository).findFiltered(1L,
                EnumSet.of(NotificationType.ANALYSIS_COMPLETE, NotificationType.ANALYSIS_FAILED), true, PAGE);
    }

    @Test
    void 분류가_없으면_모든_유형을_넘긴다() {
        service.getMyNotifications(EMAIL, null, false, PAGE);

        verify(repository).findFiltered(1L, EnumSet.allOf(NotificationType.class), false, PAGE);
    }
}
