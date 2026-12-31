package com.fillsa.service.popup

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import java.time.LocalDateTime

interface BannerRepository : JpaRepository<Banner, Long> {
    /** 노출 기간 안의 활성 배너 중 가장 최근 등록된 1건. 기간이 겹치면 최신 등록이 이긴다. */
    @Query("""
        SELECT b
        FROM Banner b
        WHERE b.isActive = true
            AND b.startDateTime <= :now
            AND b.endDateTime >= :now
        ORDER BY b.createdAt DESC, b.bannerSeq DESC
        LIMIT 1
    """)
    fun findActiveBanner(now: LocalDateTime): Banner?
}
