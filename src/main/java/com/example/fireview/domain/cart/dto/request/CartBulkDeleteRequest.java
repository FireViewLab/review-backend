package com.example.fireview.domain.cart.dto.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * @param productIds 장바구니에서 뺄 상품 번호. 한 번에 100개까지. 장바구니에 없는 번호는 무시한다
 */
public record CartBulkDeleteRequest(

        @NotEmpty(message = "삭제할 상품을 골라주세요.")
        @Size(max = 100, message = "한 번에 100개까지 삭제할 수 있습니다.")
        List<@NotNull Long> productIds
) {}
