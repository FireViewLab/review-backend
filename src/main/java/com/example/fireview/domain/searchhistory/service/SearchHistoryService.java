package com.example.fireview.domain.searchhistory.service;

import com.example.fireview.domain.searchhistory.dto.SearchHistoryResponse;
import com.example.fireview.domain.searchhistory.entity.SearchHistory;
import com.example.fireview.domain.searchhistory.repository.SearchHistoryRepository;
import com.example.fireview.domain.user.entity.User;
import com.example.fireview.domain.user.service.UserService;
import com.example.fireview.global.exception.CustomException;
import com.example.fireview.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/** 로그인 사용자 본인의 최근 검색어. 사용자당 최근 {@value #KEEP} 개만 남긴다 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SearchHistoryService {

    /** 사용자당 남기는 기록 수. 화면에는 10개만 보이지만 지우면 그 아래가 올라오도록 여유를 둔다 */
    static final int KEEP = 20;

    private final SearchHistoryRepository searchHistoryRepository;
    private final UserService userService;
    private final Clock clock;

    /** 최근 검색어 (최신순 10개) */
    public List<SearchHistoryResponse> getRecent(String email) {
        User user = userService.findByEmail(email);
        return searchHistoryRepository.findTop10ByUser_IdOrderBySearchedAtDescIdDesc(user.getId())
                .stream().map(SearchHistoryResponse::from).toList();
    }

    /**
     * 검색어 한 번을 기록한다. 같은 검색어가 있으면 시각만 올리고, {@value #KEEP} 개를 넘으면 오래된 것부터 지운다.
     * 빈 검색어는 기록하지 않는다.
     */
    @Transactional
    public void record(String email, String rawKeyword) {
        String keyword = SearchHistory.normalize(rawKeyword);
        if (keyword == null) return;
        User user = userService.findByEmail(email);
        LocalDateTime now = LocalDateTime.now(clock);

        searchHistoryRepository.findByUser_IdAndKeyword(user.getId(), keyword)
                .ifPresentOrElse(
                        h -> h.touch(now),
                        () -> searchHistoryRepository.save(
                                SearchHistory.builder().user(user).keyword(keyword).searchedAt(now).build()));
        searchHistoryRepository.flush();

        List<Long> ids = searchHistoryRepository.findIdsNewestFirst(user.getId());
        if (ids.size() > KEEP) {
            searchHistoryRepository.deleteByIds(ids.subList(KEEP, ids.size()));
        }
    }

    /** 한 줄 삭제. 남의 기록이나 없는 기록은 404 */
    @Transactional
    public void delete(String email, Long id) {
        User user = userService.findByEmail(email);
        if (searchHistoryRepository.deleteOfUser(id, user.getId()) == 0) {
            throw new CustomException(ErrorCode.SEARCH_HISTORY_NOT_FOUND);
        }
    }

    /** 전체 비우기. 지운 수를 돌려준다 */
    @Transactional
    public int clear(String email) {
        User user = userService.findByEmail(email);
        return searchHistoryRepository.deleteAllOfUser(user.getId());
    }
}
