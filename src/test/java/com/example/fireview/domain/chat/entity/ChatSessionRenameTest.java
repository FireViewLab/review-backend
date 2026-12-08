package com.example.fireview.domain.chat.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class ChatSessionRenameTest {

    @Test
    void 앞뒤_공백을_지운_제목으로_바꾸고_마지막_대화_시각은_그대로_둔다() {
        LocalDateTime last = LocalDateTime.of(2026, 12, 1, 9, 0);
        ChatSession session = ChatSession.builder().title("샘플 상품에 대한 대화").lastMessageAt(last).build();

        session.rename("  겨울 니트 비교  ");

        assertThat(session.getTitle()).isEqualTo("겨울 니트 비교");
        assertThat(session.getLastMessageAt()).isEqualTo(last);
    }
}
