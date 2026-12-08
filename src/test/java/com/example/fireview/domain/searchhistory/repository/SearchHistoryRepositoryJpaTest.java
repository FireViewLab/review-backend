package com.example.fireview.domain.searchhistory.repository;

import com.example.fireview.domain.searchhistory.entity.SearchHistory;
import com.example.fireview.domain.user.entity.OAuthProvider;
import com.example.fireview.domain.user.entity.User;
import com.example.fireview.domain.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@ActiveProfiles("test")
class SearchHistoryRepositoryJpaTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 12, 8, 9, 0);

    @Autowired SearchHistoryRepository histories;
    @Autowired UserRepository users;

    private User me;
    private User other;

    @BeforeEach
    void setUp() {
        me = users.save(User.builder().email("me@test.com").nickname("me").provider(OAuthProvider.LOCAL).build());
        other = users.save(User.builder().email("o@test.com").nickname("o").provider(OAuthProvider.LOCAL).build());
    }

    private SearchHistory save(User user, String keyword, int minutes) {
        return histories.saveAndFlush(SearchHistory.builder().user(user).keyword(keyword)
                .searchedAt(T.plusMinutes(minutes)).build());
    }

    @Test
    void 최근_검색어는_내_것만_최신순_10개다() {
        for (int i = 0; i < 12; i++) save(me, "검색 " + i, i);
        save(other, "남의 검색", 100);

        assertThat(histories.findTop10ByUser_IdOrderBySearchedAtDescIdDesc(me.getId()))
                .extracting(SearchHistory::getKeyword)
                .hasSize(10).first().isEqualTo("검색 11");
    }

    @Test
    void 같은_사용자의_같은_검색어는_두_줄이_될_수_없다() {
        save(me, "니트", 0);

        assertThatThrownBy(() -> save(me, "니트", 1)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void 한_줄_삭제는_내_기록만_지운다() {
        SearchHistory mine = save(me, "니트", 0);
        SearchHistory theirs = save(other, "니트", 0);

        assertThat(histories.deleteOfUser(theirs.getId(), me.getId())).isZero();
        assertThat(histories.deleteOfUser(mine.getId(), me.getId())).isEqualTo(1);
        assertThat(histories.findAll()).extracting(SearchHistory::getId).containsExactly(theirs.getId());
    }

    @Test
    void 최신순_번호는_시각이_같으면_나중에_만든_것이_앞이다() {
        SearchHistory first = save(me, "a", 0);
        SearchHistory second = save(me, "b", 0);

        assertThat(histories.findIdsNewestFirst(me.getId())).containsExactly(second.getId(), first.getId());
    }
}
