package com.example.fireview.domain.searchhistory.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/**
 * 검색 API 가 부르는 최근 검색어 기록 창구.
 *
 * <p>검색은 비로그인에도 열려 있으므로 토큰이 없으면 아무것도 하지 않는다.
 * 기록은 부가 기능이라 실패해도 검색 결과는 그대로 나가야 한다. 같은 검색어를 동시에 두 번 보내
 * 유니크 제약에 걸리는 경우도 여기서 삼킨다. 기록은 자기 트랜잭션에서 끝나므로 검색에 영향이 없다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SearchHistoryRecorder {

    private final SearchHistoryService searchHistoryService;

    public void recordIfLoggedIn(Jwt jwt, String keyword) {
        if (jwt == null) return;
        try {
            searchHistoryService.record(jwt.getSubject(), keyword);
        } catch (RuntimeException e) {
            log.warn("[SearchHistory] 최근 검색어 기록 실패 - keyword={}, cause={}", keyword, e.toString());
        }
    }
}
