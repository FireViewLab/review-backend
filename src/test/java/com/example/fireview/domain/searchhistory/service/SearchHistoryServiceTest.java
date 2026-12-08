package com.example.fireview.domain.searchhistory.service;

import com.example.fireview.domain.searchhistory.dto.SearchHistoryResponse;
import com.example.fireview.domain.searchhistory.repository.SearchHistoryRepository;
import com.example.fireview.domain.user.entity.OAuthProvider;
import com.example.fireview.domain.user.entity.User;
import com.example.fireview.domain.user.repository.UserRepository;
import com.example.fireview.domain.user.service.UserService;
import com.example.fireview.global.exception.CustomException;
import com.example.fireview.global.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

/** 최근 검색어 기록·조회·삭제를 실제 DB 로 확인한다. 시계는 검색마다 1분씩 간다 */
@DataJpaTest
@ActiveProfiles("test")
@Import({SearchHistoryService.class, SearchHistoryServiceTest.TickingClock.class})
class SearchHistoryServiceTest {

    private static final String EMAIL = "me@test.com";

    /** 부를 때마다 1분씩 가는 시계. 같은 시각이 겹치지 않아 순서가 분명해진다 */
    @TestConfiguration
    static class TickingClock {
        @Bean
        Clock clock() {
            return new Clock() {
                private Instant now = Instant.parse("2026-12-08T00:00:00Z");
                @Override public ZoneId getZone() { return ZoneOffset.UTC; }
                @Override public Clock withZone(ZoneId zone) { return this; }
                @Override public Instant instant() { now = now.plusSeconds(60); return now; }
            };
        }
    }

    @Autowired SearchHistoryService service;
    @Autowired SearchHistoryRepository histories;
    @Autowired UserRepository users;
    @MockitoBean UserService userService;

    @BeforeEach
    void setUp() {
        User me = users.save(User.builder().email(EMAIL).nickname("me").provider(OAuthProvider.LOCAL).build());
        given(userService.findByEmail(EMAIL)).willReturn(me);
    }

    private List<String> recent() {
        return service.getRecent(EMAIL).stream().map(SearchHistoryResponse::keyword).toList();
    }

    @Test
    void 다시_검색한_검색어는_한_줄로_맨_위에_올라온다() {
        service.record(EMAIL, "니트");
        service.record(EMAIL, "코트");
        service.record(EMAIL, "  니트 ");

        assertThat(recent()).containsExactly("니트", "코트");
        assertThat(histories.count()).isEqualTo(2);
    }

    @Test
    void 빈_검색어는_기록하지_않는다() {
        service.record(EMAIL, "   ");

        assertThat(histories.count()).isZero();
    }

    @Test
    void 스무_개를_넘으면_오래된_것부터_지운다() {
        for (int i = 1; i <= 25; i++) service.record(EMAIL, "검색 " + i);

        assertThat(histories.count()).isEqualTo(SearchHistoryService.KEEP);
        assertThat(recent()).hasSize(10).first().isEqualTo("검색 25");
        assertThat(histories.findAll()).extracting(h -> h.getKeyword()).doesNotContain("검색 1", "검색 5");
    }

    @Test
    void 한_줄을_지우고_없는_기록은_404다() {
        service.record(EMAIL, "니트");
        Long id = service.getRecent(EMAIL).get(0).id();

        service.delete(EMAIL, id);

        assertThat(recent()).isEmpty();
        assertThatThrownBy(() -> service.delete(EMAIL, id))
                .isInstanceOf(CustomException.class)
                .extracting(e -> ((CustomException) e).getErrorCode())
                .isEqualTo(ErrorCode.SEARCH_HISTORY_NOT_FOUND);
    }

    @Test
    void 전체를_비우면_지운_수를_돌려준다() {
        service.record(EMAIL, "니트");
        service.record(EMAIL, "코트");

        assertThat(service.clear(EMAIL)).isEqualTo(2);
        assertThat(recent()).isEmpty();
    }
}
