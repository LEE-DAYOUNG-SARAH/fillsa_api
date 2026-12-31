package com.fillsa.admin.service.banner

import com.fillsa.service.popup.Banner
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface BannerAdminQueryRepository : JpaRepository<Banner, Long> {

    /** 어드민 배너 목록. isActive 정확일치, keyword 제목 부분일치. null 이면 무시. */
    @Query(
        """
        select b
        from Banner b
        where (:isActive is null or b.isActive = :isActive)
            and (:keyword is null or lower(b.title) like lower(concat('%', :keyword, '%')))
        """,
    )
    fun search(
        @Param("isActive") isActive: Boolean?,
        @Param("keyword") keyword: String?,
        pageable: Pageable,
    ): Page<Banner>
}
