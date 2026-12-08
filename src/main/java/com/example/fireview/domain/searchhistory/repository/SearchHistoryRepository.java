package com.example.fireview.domain.searchhistory.repository;

import com.example.fireview.domain.searchhistory.entity.SearchHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SearchHistoryRepository extends JpaRepository<SearchHistory, Long> {

    /** 최근 검색어 화면 (최신순 10개) */
    List<SearchHistory> findTop10ByUser_IdOrderBySearchedAtDescIdDesc(Long userId);

    /** 같은 검색어가 있으면 시각만 갱신하려고 찾는다 */
    Optional<SearchHistory> findByUser_IdAndKeyword(Long userId, String keyword);

    /** 오래된 기록을 잘라내려고 최신순 번호를 읽는다 */
    @Query("SELECT h.id FROM SearchHistory h WHERE h.user.id = :userId ORDER BY h.searchedAt DESC, h.id DESC")
    List<Long> findIdsNewestFirst(@Param("userId") Long userId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM SearchHistory h WHERE h.id IN :ids")
    int deleteByIds(@Param("ids") Collection<Long> ids);

    /** 한 줄 삭제. 내 기록이 아니면 0 이다 */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM SearchHistory h WHERE h.id = :id AND h.user.id = :userId")
    int deleteOfUser(@Param("id") Long id, @Param("userId") Long userId);

    /** 전체 비우기와 회원 탈퇴(UserDataPurger). 행마다 DELETE 를 보내지 않고 한 문장으로 지운다 */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM SearchHistory h WHERE h.user.id = :userId")
    int deleteAllOfUser(@Param("userId") Long userId);
}
