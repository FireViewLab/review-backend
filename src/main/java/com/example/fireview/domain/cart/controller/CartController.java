package com.example.fireview.domain.cart.controller;

import com.example.fireview.domain.cart.dto.CartItemResponse;
import com.example.fireview.domain.cart.dto.CartSummaryResponse;
import com.example.fireview.domain.cart.dto.request.CartBulkDeleteRequest;
import com.example.fireview.domain.cart.service.CartService;
import com.example.fireview.domain.wishlist.dto.WishlistResponse;
import com.example.fireview.domain.wishlist.service.WishlistCartMoveService;
import com.example.fireview.global.response.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

@Tag(name = "장바구니", description = "장바구니 관리")
@RestController
@Validated
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;
    private final WishlistCartMoveService moveService;

    /**
     * 장바구니 조회
     * GET /api/cart
     */
    @GetMapping
    public ApiResponse<CartSummaryResponse> getCart(
            @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success(cartService.getCart(jwt.getSubject()));
    }

    /**
     * 장바구니 상품 추가
     * POST /api/cart/{productId}?quantity=1
     */
    @PostMapping("/{productId}")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CartItemResponse> addToCart(
            @PathVariable Long productId,
            @RequestParam(defaultValue = "1") @Min(1) @Max(CartService.MAX_QUANTITY) int quantity,
            @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success("장바구니에 추가됐습니다.",
                cartService.addToCart(jwt.getSubject(), productId, quantity));
    }

    /**
     * 수량 변경
     * PUT /api/cart/{productId}?quantity=3
     */
    @PutMapping("/{productId}")
    public ApiResponse<CartItemResponse> updateQuantity(
            @PathVariable Long productId,
            @RequestParam @Min(1) @Max(CartService.MAX_QUANTITY) int quantity,
            @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success(
                cartService.updateQuantity(jwt.getSubject(), productId, quantity));
    }

    /**
     * 장바구니 상품 삭제
     * DELETE /api/cart/{productId}
     */
    @DeleteMapping("/{productId}")
    public ApiResponse<Void> removeFromCart(
            @PathVariable Long productId,
            @AuthenticationPrincipal Jwt jwt) {
        cartService.removeFromCart(jwt.getSubject(), productId);
        return ApiResponse.ok("장바구니에서 삭제됐습니다.");
    }

    /**
     * 장바구니 전체 비우기
     * DELETE /api/cart
     */
    @DeleteMapping
    public ApiResponse<Void> clearCart(
            @AuthenticationPrincipal Jwt jwt) {
        cartService.clearCart(jwt.getSubject());
        return ApiResponse.ok("장바구니를 비웠습니다.");
    }

    /**
     * 장바구니 여러 개 삭제. DELETE 에 본문을 싣지 않으려고 POST 로 받는다.
     * 장바구니에 없는 번호는 무시하고, 합계를 다시 그릴 수 있게 남은 장바구니를 준다
     * POST /api/cart/bulk-delete
     */
    @PostMapping("/bulk-delete")
    public ApiResponse<CartSummaryResponse> removeFromCart(
            @Valid @RequestBody CartBulkDeleteRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success("선택한 상품을 장바구니에서 삭제했습니다.",
                cartService.removeFromCart(jwt.getSubject(), request.productIds()));
    }

    /**
     * 장바구니 상품을 찜으로 옮긴다("나중에 사기"). 이미 찜했으면 찜은 그대로 두고 장바구니에서만 뺀다
     * POST /api/cart/{productId}/to-wishlist
     */
    @PostMapping("/{productId}/to-wishlist")
    public ApiResponse<WishlistResponse> moveToWishlist(
            @PathVariable Long productId,
            @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success("찜 목록으로 옮겼습니다.",
                moveService.moveToWishlist(jwt.getSubject(), productId));
    }
}
