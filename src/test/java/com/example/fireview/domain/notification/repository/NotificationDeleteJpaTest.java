package com.example.fireview.domain.notification.repository;

import com.example.fireview.domain.notification.entity.Notification;
import com.example.fireview.domain.notification.entity.NotificationType;
import com.example.fireview.domain.user.entity.OAuthProvider;
import com.example.fireview.domain.user.entity.User;
import com.example.fireview.domain.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/** 읽은 알림 일괄 삭제 쿼리가 내 읽은 알림만 지우는지 확인한다 */
@DataJpaTest
@ActiveProfiles("test")
class NotificationDeleteJpaTest {

    @Autowired NotificationRepository notifications;
    @Autowired UserRepository users;
    @Autowired EntityManager em;

    private User user(String email) {
        return users.save(User.builder().email(email).nickname(email).provider(OAuthProvider.LOCAL).build());
    }

    private Notification notification(User receiver, boolean read) {
        return notifications.save(Notification.builder().receiver(receiver).type(NotificationType.SYSTEM)
                .title("제목").message("본문").isRead(read).build());
    }

    @Test
    void 내가_읽은_알림만_지우고_안_읽은_알림과_남의_알림은_남긴다() {
        User me = user("me@test.com");
        User other = user("other@test.com");
        notification(me, true);
        notification(me, true);
        Notification unread = notification(me, false);
        Notification theirsRead = notification(other, true);
        em.flush();
        em.clear();

        assertThat(notifications.deleteReadOfUser(me.getId())).isEqualTo(2);

        assertThat(notifications.findAll()).extracting(Notification::getId)
                .containsExactlyInAnyOrder(unread.getId(), theirsRead.getId());
    }

    @Test
    void 읽은_알림이_없으면_아무것도_지우지_않는다() {
        User me = user("me@test.com");
        notification(me, false);
        em.flush();

        assertThat(notifications.deleteReadOfUser(me.getId())).isZero();
        assertThat(notifications.count()).isEqualTo(1);
    }
}
