package com.example.fireview.domain.searchhistory.entity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class SearchHistoryNormalizeTest {

    @Test
    void 앞뒤_공백을_지우고_안쪽_연속_공백을_하나로_줄인다() {
        assertThat(SearchHistory.normalize("  겨울   니트  ")).isEqualTo("겨울 니트");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   ", "\t\n"})
    void 비어_있으면_기록하지_않도록_null이다(String raw) {
        assertThat(SearchHistory.normalize(raw)).isNull();
    }

    @Test
    void 너무_길면_최대_길이로_자른다() {
        String longKeyword = "가".repeat(SearchHistory.MAX_KEYWORD_LENGTH + 20);

        assertThat(SearchHistory.normalize(longKeyword)).hasSize(SearchHistory.MAX_KEYWORD_LENGTH);
    }
}
