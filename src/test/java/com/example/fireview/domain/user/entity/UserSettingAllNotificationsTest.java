package com.example.fireview.domain.user.entity;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UserSettingAllNotificationsTest {

    @Test
    void 모두_끄면_마케팅까지_꺼진다() {
        UserSetting s = UserSetting.builder().notifyMarketing(true).build();

        s.setAllNotifications(false);

        assertThat(s.isNotifyRiskyProduct()).isFalse();
        assertThat(s.isNotifyAnalysisComplete()).isFalse();
        assertThat(s.isNotifyFeedbackResult()).isFalse();
        assertThat(s.isNotifyMarketing()).isFalse();
    }

    @Test
    void 모두_켜도_마케팅은_그대로_둔다() {
        UserSetting off = UserSetting.builder().notifyRiskyProduct(false).notifyAnalysisComplete(false)
                .notifyFeedbackResult(false).notifyMarketing(false).build();

        off.setAllNotifications(true);

        assertThat(off.isNotifyRiskyProduct()).isTrue();
        assertThat(off.isNotifyAnalysisComplete()).isTrue();
        assertThat(off.isNotifyFeedbackResult()).isTrue();
        assertThat(off.isNotifyMarketing()).isFalse();
    }

    @Test
    void 마케팅을_이미_켠_사용자가_모두_켜도_마케팅은_켜진_채다() {
        UserSetting s = UserSetting.builder().notifyMarketing(true).build();

        s.setAllNotifications(true);

        assertThat(s.isNotifyMarketing()).isTrue();
    }

    @Test
    void 알림이_아닌_설정은_건드리지_않는다() {
        UserSetting s = UserSetting.builder().theme("DARK").rtiThreshold(70).build();

        s.setAllNotifications(false);

        assertThat(s.getTheme()).isEqualTo("DARK");
        assertThat(s.getRtiThreshold()).isEqualTo(70);
    }
}
