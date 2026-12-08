package com.example.fireview.domain.wishlist.service;

import com.example.fireview.domain.product.service.ProductService;
import com.example.fireview.domain.user.entity.User;
import com.example.fireview.domain.user.service.UserService;
import com.example.fireview.domain.wishlist.repository.WishlistRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WishlistBulkDeleteServiceTest {

    private static final String EMAIL = "me@test.com";

    private WishlistRepository repository;
    private WishlistService service;

    @BeforeEach
    void setUp() {
        repository = mock(WishlistRepository.class);
        UserService userService = mock(UserService.class);
        when(userService.findByEmail(EMAIL)).thenReturn(User.builder().id(1L).email(EMAIL).build());
        service = new WishlistService(repository, userService, mock(ProductService.class));
    }

    @Test
    void 같은_번호가_여러_번_와도_한_번만_넘기고_지운_수를_돌려준다() {
        when(repository.deleteOfUserAndProducts(1L, Set.of(3L, 5L))).thenReturn(2);

        assertThat(service.removeWishlists(EMAIL, List.of(3L, 5L, 3L))).isEqualTo(2);
        verify(repository).deleteOfUserAndProducts(1L, Set.of(3L, 5L));
    }

    @Test
    void 전체_비우기는_내_찜만_지운다() {
        when(repository.deleteAllOfUser(1L)).thenReturn(4);

        assertThat(service.clearWishlist(EMAIL)).isEqualTo(4);
    }
}
