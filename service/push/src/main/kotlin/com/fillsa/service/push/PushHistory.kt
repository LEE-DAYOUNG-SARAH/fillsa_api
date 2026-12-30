package com.fillsa.service.push

import com.fillsa.util.entity.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

/**
 * 푸시 발송 이력 — 발송 1회당 1행. 기기별 결과는 [PushHistoryDetail].
 * createdAt = 발송 시각.
 */
@Entity
@Table(name = "push_histories")
class PushHistory(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val pushHistorySeq: Long = 0L,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    val pushType: PushType,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    val targetType: PushTargetType,

    @Column(nullable = false, length = 100)
    val title: String,

    @Column(nullable = false, length = 1000)
    val body: String,

    /** 발송 토큰 수(같은 토큰은 1회로 센다) */
    @Column(nullable = false)
    val targetCount: Int,

    @Column(nullable = false)
    val successCount: Int,

    @Column(nullable = false)
    val failureCount: Int,

    /** 실패 중 무효 토큰(UNREGISTERED 등)으로 판정돼 정리된 수 */
    @Column(nullable = false)
    val invalidTokenCount: Int,

    /** 어드민 수동 발송자. 스케줄 발송은 null */
    @Column(nullable = true)
    val adminSeq: Long? = null,
) : BaseEntity() {

    enum class PushType {
        /** 09시 오늘의 문장 */
        DAILY_QUOTE,

        /** 21시 미필사자 재알림 */
        DAILY_REMINDER,

        /** 어드민 수동 발송 */
        MANUAL,
    }

    enum class PushTargetType {
        /** 발송 조건을 만족하는 전원 */
        ALL,

        /** 지정 회원 */
        MEMBERS,
    }
}
