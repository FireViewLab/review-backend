package com.example.fireview.domain.searchhistory.dto;

import com.example.fireview.domain.searchhistory.entity.SearchHistory;

import java.time.LocalDateTime;

public record SearchHistoryResponse(
        Long id,
        String keyword,
        LocalDateTime searchedAt
) {
    public static SearchHistoryResponse from(SearchHistory h) {
        return new SearchHistoryResponse(h.getId(), h.getKeyword(), h.getSearchedAt());
    }
}
