package com.example.fireview.domain.searchhistory.entity;

import com.example.fireview.domain.user.entity.User;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * 사용자 한 명의 최근 검색어 한 줄.
 *
 * <p>인기 검색어 집계(SearchKeywordCounter)와 별개다. 그쪽은 모든 사용자의 검색 횟수를 세고,
 * 이쪽은 로그인 사용자 본인에게만 보여 주는 기록이다. 같은 검색어는 한 줄로 두고
 * 다시 검색하면 시각만 갱신한다.
 */
@Entity
@Table(name = "search_histories",
        uniqueConstraints = @UniqueConstraint(name = "uk_search_history_user_keyword",
                columnNames = {"user_id", "keyword"}),
        indexes = @Index(name = "idx_search_history_user_time", columnList = "user_id, searchedAt"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class SearchHistory {

    /** 저장하는 검색어 최대 길이. 넘으면 잘라서 저장한다 */
    public static final int MAX_KEYWORD_LENGTH = 100;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = MAX_KEYWORD_LENGTH)
    private String keyword;

    @Column(nullable = false)
    private LocalDateTime searchedAt;

    /** 같은 검색어를 다시 검색했을 때 맨 위로 올린다 */
    public void touch(LocalDateTime now) {
        this.searchedAt = now;
    }

    /**
     * 저장할 검색어로 다듬는다. 앞뒤 공백을 지우고, 안쪽 연속 공백은 하나로 줄이고, 길면 자른다.
     * 비어 있으면 null — 기록하지 않는다.
     */
    public static String normalize(String raw) {
        if (raw == null) return null;
        String k = raw.strip().replaceAll("\\s+", " ");
        if (k.isEmpty()) return null;
        return k.length() > MAX_KEYWORD_LENGTH ? k.substring(0, MAX_KEYWORD_LENGTH) : k;
    }
}
