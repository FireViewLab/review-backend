package com.example.fireview.domain.wishlist.service;

import com.example.fireview.domain.cart.dto.CartItemResponse;
import com.example.fireview.domain.cart.entity.CartEvent;
import com.example.fireview.domain.cart.entity.CartItem;
import com.example.fireview.domain.cart.repository.CartRepository;
import com.example.fireview.domain.cart.service.CartService;
import com.example.fireview.domain.user.entity.User;
import com.example.fireview.domain.user.service.UserService;
import com.example.fireview.domain.wishlist.dto.WishlistResponse;
import com.example.fireview.domain.wishlist.entity.Wishlist;
import com.example.fireview.domain.wishlist.repository.WishlistRepository;
import com.example.fireview.global.exception.CustomException;
import com.example.fireview.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 찜과 장바구니 사이에서 상품을 옮긴다. 담기와 빼기를 한 트랜잭션으로 묶어
 * 한쪽만 반영되는 일(찜에서는 빠졌는데 장바구니에는 없는 상태)이 없게 한다.
 */
@Service
@RequiredArgsConstructor
public class WishlistCartMoveService {

    private final WishlistRepository wishlistRepository;
    private final CartRepository cartRepository;
    private final CartService cartService;
    private final UserService userService;

    /**
     * 찜한 상품을 장바구니에 담고 찜에서 뺀다. 장바구니에 이미 있으면 수량을 더한다.
     * 직접 담기와 같은 이력({@link CartEvent#MANUAL})을 남겨 반복 담기 추천에도 잡힌다.
     */
    @Transactional
    public CartItemResponse moveToCart(String userEmail, Long productId, int quantity) {
        if (quantity < 1 || quantity > CartService.MAX_QUANTITY) throw new CustomException(ErrorCode.INVALID_INPUT);
        User user = userService.findByEmail(userEmail);
        Wishlist wishlist = wishlistRepository.findByUser_IdAndProduct_Id(user.getId(), productId)
                .orElseThrow(() -> new CustomException(ErrorCode.WISHLIST_NOT_FOUND));
        // 직접 담기와 같은 상한. cartService.add 는 예약 자동 담기도 쓰므로 상한을 거기 두지 않는다
        int already = cartRepository.findByUser_IdAndProduct_Id(user.getId(), productId)
                .map(CartItem::getQuantity).orElse(0);
        if (already + quantity > CartService.MAX_QUANTITY) throw new CustomException(ErrorCode.INVALID_INPUT);

        CartItemResponse added = cartService.add(user, wishlist.getProduct(), quantity, CartEvent.MANUAL);
        wishlistRepository.delete(wishlist);
        return added;
    }

    /**
     * 장바구니 상품을 찜으로 옮기고 장바구니에서 뺀다. 이미 찜한 상품이면 찜은 그대로 두고 장바구니에서만 뺀다.
     */
    @Transactional
    public WishlistResponse moveToWishlist(String userEmail, Long productId) {
        User user = userService.findByEmail(userEmail);
        CartItem item = cartRepository.findByUser_IdAndProduct_Id(user.getId(), productId)
                .orElseThrow(() -> new CustomException(ErrorCode.CART_ITEM_NOT_FOUND));

        Wishlist wishlist = wishlistRepository.findByUser_IdAndProduct_Id(user.getId(), productId)
                .orElseGet(() -> wishlistRepository.save(
                        Wishlist.builder().user(user).product(item.getProduct()).build()));
        cartRepository.delete(item);
        return WishlistResponse.from(wishlist);
    }
}
