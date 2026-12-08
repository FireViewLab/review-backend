package com.example.fireview.domain.searchhistory.service;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.oauth2.jwt.Jwt;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class SearchHistoryRecorderTest {

    private final SearchHistoryService service = mock(SearchHistoryService.class);
    private final SearchHistoryRecorder recorder = new SearchHistoryRecorder(service);

    private static Jwt jwt(String subject) {
        return Jwt.withTokenValue("t").header("alg", "none").subject(subject).build();
    }

    @Test
    void 로그인하지_않았으면_기록하지_않는다() {
        recorder.recordIfLoggedIn(null, "니트");

        verifyNoInteractions(service);
    }

    @Test
    void 로그인했으면_토큰의_사용자로_기록한다() {
        recorder.recordIfLoggedIn(jwt("me@test.com"), "니트");

        verify(service).record("me@test.com", "니트");
    }

    @Test
    void 기록이_실패해도_예외를_밖으로_내보내지_않는다() {
        doThrow(new DataIntegrityViolationException("uk_search_history_user_keyword"))
                .when(service).record(anyString(), anyString());

        assertThatCode(() -> recorder.recordIfLoggedIn(jwt("me@test.com"), "니트")).doesNotThrowAnyException();
    }
}
