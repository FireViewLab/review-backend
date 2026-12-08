package com.example.fireview.domain.cart.service;

import com.example.fireview.domain.cart.dto.CartItemResponse;
import com.example.fireview.domain.cart.dto.CartSummaryResponse;
import com.example.fireview.domain.cart.entity.CartEvent;
import com.example.fireview.domain.cart.entity.CartItem;
import com.example.fireview.domain.cart.repository.CartEventRepository;
import com.example.fireview.domain.cart.repository.CartRepository;
import com.example.fireview.domain.product.entity.Product;
import com.example.fireview.domain.product.service.ProductService;
import com.example.fireview.domain.user.entity.User;
import com.example.fireview.domain.user.repository.UserRepository;
import com.example.fireview.domain.user.service.UserService;
import com.example.fireview.global.exception.CustomException;
import com.example.fireview.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CartService {

    /** 사용자가 직접 담거나 바꿀 수 있는 한 상품의 최대 수량 */
    public static final int MAX_QUANTITY = 99;

    private final CartRepository cartRepository;
    private final UserService userService;
    private final ProductService productService;
    private final CartEventRepository cartEventRepository;
    private final UserRepository userRepository;
    private final Clock clock;

    /** 장바구니 조회 */
    public CartSummaryResponse getCart(String userEmail) {
        User user = userService.findByEmail(userEmail);
        List<CartItemResponse> items = cartRepository.findByUser_IdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(CartItemResponse::from)
                .toList();
        return CartSummaryResponse.of(items);
    }

    /** 장바구니 상품 추가 */
    @Transactional
    public CartItemResponse addToCart(String userEmail, Long productId, int quantity) {
        // 예전에는 검사가 없어 quantity=-5 로 담으면 담긴 수량이 줄거나 음수가 됐다
        User user = userService.findByEmail(userEmail);
        checkManualAdd(user, productId, quantity);
        Product product = productService.findById(productId);
        return add(user, product, quantity, CartEvent.MANUAL);
    }

    /**
     * 사용자가 직접 담을 때(담기·찜에서 옮기기)의 수량 검사. 한 번에 1~99개, 담긴 것과 합쳐도 99개까지.
     * 예약 자동 담기는 쓰지 않는다 — 상한에 걸려 예약이 매번 실패하면 안 되기 때문이다.
     *
     * <p>합계는 사용자 잠금({@link #add}) 전에 읽은 값이라, 같은 상품을 동시에 담으면 드물게 99를 넘을 수 있다.
     */
    public void checkManualAdd(User user, Long productId, int quantity) {
        if (quantity < 1 || quantity > MAX_QUANTITY) throw new CustomException(ErrorCode.INVALID_INPUT);
        int already = cartRepository.findByUser_IdAndProduct_Id(user.getId(), productId)
                .map(CartItem::getQuantity).orElse(0);
        if (already + quantity > MAX_QUANTITY) throw new CustomException(ErrorCode.INVALID_INPUT);
    }

    /**
     * 장바구니에 담고 담기 이력을 한 줄 남긴다. 직접 담기와 예약 자동 담기가 같이 쓴다.
     *
     * @param source {@link CartEvent#MANUAL} / {@link CartEvent#SCHEDULE}
     */
    @Transactional
    public CartItemResponse add(User user, Product product, int quantity, String source) {
        // 읽고 더해서 저장하는 사이에 같은 사용자의 다른 담기(직접·예약)가 끼면 한쪽 증가가 사라진다.
        // 사용자 행을 잠가 같은 사용자의 담기를 한 줄로 세운다. 첫 담기끼리 겹쳐 같은 행을 두 번
        // 만들려다 유니크 제약에 걸리는 것도 함께 막는다.
        userRepository.lockById(user.getId());
        cartEventRepository.save(CartEvent.builder()
                .user(user)
                .product(product)
                .quantity(quantity)
                .source(source)
                .createdAt(LocalDateTime.now(clock))
                .build());

        // 이미 있으면 수량 증가
        return cartRepository.findByUser_IdAndProduct_Id(user.getId(), product.getId())
                .map(item -> {
                    item.setQuantity(item.getQuantity() + quantity);
                    return CartItemResponse.from(cartRepository.save(item));
                })
                .orElseGet(() -> {
                    CartItem item = CartItem.builder()
                            .user(user)
                            .product(product)
                            .quantity(quantity)
                            .build();
                    return CartItemResponse.from(cartRepository.save(item));
                });
    }

    /** 수량 변경 */
    @Transactional
    public CartItemResponse updateQuantity(String userEmail, Long productId, int quantity) {
        if (quantity < 1 || quantity > MAX_QUANTITY) throw new CustomException(ErrorCode.INVALID_INPUT);

        User user = userService.findByEmail(userEmail);
        CartItem item = cartRepository.findByUser_IdAndProduct_Id(user.getId(), productId)
                .orElseThrow(() -> new CustomException(ErrorCode.CART_ITEM_NOT_FOUND));

        item.setQuantity(quantity);
        return CartItemResponse.from(cartRepository.save(item));
    }

    /** 장바구니 상품 삭제 */
    @Transactional
    public void removeFromCart(String userEmail, Long productId) {
        User user = userService.findByEmail(userEmail);
        if (!cartRepository.existsByUser_IdAndProduct_Id(user.getId(), productId)) {
            throw new CustomException(ErrorCode.CART_ITEM_NOT_FOUND);
        }
        cartRepository.deleteByUser_IdAndProduct_Id(user.getId(), productId);
    }

    /**
     * 고른 상품들을 장바구니에서 뺀다. 장바구니에 없는 번호는 무시한다.
     * 화면이 합계를 다시 그릴 수 있게 남은 장바구니를 돌려준다.
     */
    @Transactional
    public CartSummaryResponse removeFromCart(String userEmail, List<Long> productIds) {
        User user = userService.findByEmail(userEmail);
        cartRepository.deleteOfUserAndProducts(user.getId(), Set.copyOf(productIds));
        return getCart(userEmail);
    }

    /** 장바구니 전체 비우기. 행을 읽어 한 건씩 지우지 않고 삭제 문장 하나로 비운다 */
    @Transactional
    public void clearCart(String userEmail) {
        User user = userService.findByEmail(userEmail);
        cartRepository.deleteAllOfUser(user.getId());
    }
}
