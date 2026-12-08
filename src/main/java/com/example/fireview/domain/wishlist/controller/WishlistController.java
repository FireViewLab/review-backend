package com.example.fireview.domain.wishlist.controller;

import com.example.fireview.domain.cart.dto.CartItemResponse;
import com.example.fireview.domain.wishlist.dto.WishlistResponse;
import com.example.fireview.domain.wishlist.dto.WishlistSort;
import com.example.fireview.domain.wishlist.service.WishlistCartMoveService;
import com.example.fireview.domain.wishlist.service.WishlistService;
import com.example.fireview.global.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "찜", description = "찜 목록 관리")
@RestController
@RequestMapping("/api/wishlist")
@RequiredArgsConstructor
public class WishlistController {

    private final WishlistService wishlistService;
    private final WishlistCartMoveService moveService;

    /**
     * 찜 목록 조회. sort 를 빼면 최근에 찜한 순
     * GET /api/wishlist?sort=LATEST|OLDEST|PRICE_ASC|PRICE_DESC|TRUST_DESC
     */
    @GetMapping
    public ApiResponse<List<WishlistResponse>> getWishlist(
            @RequestParam(required = false) WishlistSort sort,
            @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success(wishlistService.getWishlist(jwt.getSubject(), sort));
    }

    /**
     * 찜 추가
     * POST /api/wishlist/{productId}
     */
    @PostMapping("/{productId}")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<WishlistResponse> addWishlist(
            @PathVariable Long productId,
            @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success("찜 목록에 추가됐습니다.",
                wishlistService.addWishlist(jwt.getSubject(), productId));
    }

    /**
     * 찜 삭제
     * DELETE /api/wishlist/{productId}
     */
    @DeleteMapping("/{productId}")
    public ApiResponse<Void> removeWishlist(
            @PathVariable Long productId,
            @AuthenticationPrincipal Jwt jwt) {
        wishlistService.removeWishlist(jwt.getSubject(), productId);
        return ApiResponse.ok("찜 목록에서 삭제됐습니다.");
    }

    /**
     * 찜한 상품을 장바구니로 옮긴다. 장바구니에 이미 있으면 수량을 더하고, 찜에서는 뺀다
     * POST /api/wishlist/{productId}/to-cart?quantity=1
     */
    @PostMapping("/{productId}/to-cart")
    public ApiResponse<CartItemResponse> moveToCart(
            @PathVariable Long productId,
            @RequestParam(defaultValue = "1") int quantity,
            @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success("장바구니로 옮겼습니다.",
                moveService.moveToCart(jwt.getSubject(), productId, quantity));
    }

    /**
     * 찜 여부 확인
     * GET /api/wishlist/{productId}/check
     */
    @GetMapping("/{productId}/check")
    public ApiResponse<Map<String, Boolean>> checkWishlist(
            @PathVariable Long productId,
            @AuthenticationPrincipal Jwt jwt) {
        boolean isWishlisted = wishlistService.isWishlisted(jwt.getSubject(), productId);
        return ApiResponse.success(Map.of("wishlisted", isWishlisted));
    }
}
