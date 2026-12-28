package com.fillsa.admin.service.push

import com.fillsa.service.push.PushHistory
import com.fillsa.service.push.PushHistoryDetail
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.LocalDateTime

interface PushAdminQueryRepository : JpaRepository<PushHistory, Long> {

    /** 발송 목록. 조건이 null 이면 무시. 기간은 [fromAt, toAt) */
    @Query(
        """
        select h
        from PushHistory h
        where (:pushType is null or h.pushType = :pushType)
            and (:fromAt is null or h.createdAt >= :fromAt)
            and (:toAt is null or h.createdAt < :toAt)
        """,
    )
    fun search(
        @Param("pushType") pushType: PushHistory.PushType?,
        @Param("fromAt") fromAt: LocalDateTime?,
        @Param("toAt") toAt: LocalDateTime?,
        pageable: Pageable,
    ): Page<PushHistory>
}

interface PushResultAdminQueryRepository : JpaRepository<PushHistoryDetail, Long> {
    fun findByPushHistorySeq(pushHistorySeq: Long, pageable: Pageable): Page<PushHistoryDetail>
}
