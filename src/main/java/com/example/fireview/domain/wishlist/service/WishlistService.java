package com.example.fireview.domain.wishlist.service;

import com.example.fireview.domain.product.entity.Product;
import com.example.fireview.domain.product.service.ProductService;
import com.example.fireview.domain.user.entity.User;
import com.example.fireview.domain.user.service.UserService;
import com.example.fireview.domain.wishlist.dto.WishlistResponse;
import com.example.fireview.domain.wishlist.dto.WishlistSort;
import com.example.fireview.domain.wishlist.entity.Wishlist;
import com.example.fireview.domain.wishlist.repository.WishlistRepository;
import com.example.fireview.global.exception.CustomException;
import com.example.fireview.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WishlistService {

    private final WishlistRepository wishlistRepository;
    private final UserService userService;
    private final ProductService productService;

    /** 찜 목록 조회 (최근에 찜한 순) */
    public List<WishlistResponse> getWishlist(String userEmail) {
        return getWishlist(userEmail, WishlistSort.LATEST);
    }

    /** 찜 목록 조회. sort 가 null 이면 최근에 찜한 순 */
    public List<WishlistResponse> getWishlist(String userEmail, WishlistSort sort) {
        User user = userService.findByEmail(userEmail);
        List<WishlistResponse> items = wishlistRepository.findByUser_IdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(WishlistResponse::from)
                .toList();
        return (sort == null ? WishlistSort.LATEST : sort).sort(items);
    }

    /** 찜 추가 */
    @Transactional
    public WishlistResponse addWishlist(String userEmail, Long productId) {
        User user = userService.findByEmail(userEmail);
        Product product = productService.findById(productId);

        if (wishlistRepository.existsByUser_IdAndProduct_Id(user.getId(), productId)) {
            throw new CustomException(ErrorCode.WISHLIST_ALREADY_EXISTS);
        }

        Wishlist wishlist = Wishlist.builder()
                .user(user)
                .product(product)
                .build();

        return WishlistResponse.from(wishlistRepository.save(wishlist));
    }

    /** 찜 삭제 */
    @Transactional
    public void removeWishlist(String userEmail, Long productId) {
        User user = userService.findByEmail(userEmail);
        if (!wishlistRepository.existsByUser_IdAndProduct_Id(user.getId(), productId)) {
            throw new CustomException(ErrorCode.WISHLIST_NOT_FOUND);
        }
        wishlistRepository.deleteByUser_IdAndProduct_Id(user.getId(), productId);
    }

    /** 고른 상품들을 찜에서 뺀다. 찜에 없는 번호는 무시하고 실제로 지운 수를 돌려준다 */
    @Transactional
    public int removeWishlists(String userEmail, List<Long> productIds) {
        User user = userService.findByEmail(userEmail);
        return wishlistRepository.deleteOfUserAndProducts(user.getId(), Set.copyOf(productIds));
    }

    /** 찜 전체 비우기. 지운 수를 돌려준다. 비어 있으면 0 */
    @Transactional
    public int clearWishlist(String userEmail) {
        User user = userService.findByEmail(userEmail);
        return wishlistRepository.deleteAllOfUser(user.getId());
    }

    /** 찜 여부 확인 */
    public boolean isWishlisted(String userEmail, Long productId) {
        User user = userService.findByEmail(userEmail);
        return wishlistRepository.existsByUser_IdAndProduct_Id(user.getId(), productId);
    }
}
