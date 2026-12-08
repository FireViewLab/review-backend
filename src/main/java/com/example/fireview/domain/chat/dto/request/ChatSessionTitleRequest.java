package com.example.fireview.domain.chat.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * @param title 새 대화 제목. 공백만 있으면 안 된다. 저장할 때 앞뒤 공백을 지운다
 */
public record ChatSessionTitleRequest(

        @NotBlank(message = "제목을 입력해주세요.")
        @Size(max = 100, message = "제목은 100자 이내로 입력해주세요.")
        String title
) {}
