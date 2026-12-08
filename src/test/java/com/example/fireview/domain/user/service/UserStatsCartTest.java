package com.example.fireview.domain.user.service;

import com.example.fireview.domain.cart.repository.CartRepository;
import com.example.fireview.domain.notification.repository.NotificationRepository;
import com.example.fireview.domain.report.repository.ReportRepository;
import com.example.fireview.domain.review.repository.ReviewFeedbackRepository;
import com.example.fireview.domain.user.dto.UserStatsResponse;
import com.example.fireview.domain.user.entity.User;
import com.example.fireview.domain.user.repository.UserRepository;
import com.example.fireview.domain.wishlist.repository.WishlistRepository;
import com.example.fireview.domain.auth.service.RefreshTokenService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/** 이용 통계 하나로 상단바 뱃지(찜·장바구니·안 읽은 알림)를 그릴 수 있다 */
@ExtendWith(MockitoExtension.class)
class UserStatsCartTest {

    @Mock UserRepository userRepository;
    @Mock WishlistRepository wishlistRepository;
    @Mock CartRepository cartRepository;
    @Mock ReviewFeedbackRepository feedbackRepository;
    @Mock ReportRepository reportRepository;
    @Mock NotificationRepository notificationRepository;
    @Mock RefreshTokenService refreshTokenService;
    @Mock UserDataPurger userDataPurger;
    @InjectMocks UserService userService;

    @Test
    void 장바구니_종류_수와_수량_합계를_함께_준다() {
        User me = User.builder().id(1L).email("me@test.com").build();
        when(userRepository.findByEmail("me@test.com")).thenReturn(Optional.of(me));
        when(wishlistRepository.countByUser_Id(1L)).thenReturn(4L);
        when(notificationRepository.countByReceiver_IdAndIsReadFalse(1L)).thenReturn(2L);
        when(cartRepository.countByUser_Id(1L)).thenReturn(3L);
        when(cartRepository.sumQuantityByUserId(1L)).thenReturn(7L);

        UserStatsResponse stats = userService.getStats("me@test.com");

        assertThat(stats.wishlistCount()).isEqualTo(4);
        assertThat(stats.unreadNotificationCount()).isEqualTo(2);
        assertThat(stats.cartCount()).isEqualTo(3);
        assertThat(stats.cartQuantity()).isEqualTo(7);
    }
}
