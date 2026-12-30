package com.fillsa.service.push

import com.fillsa.util.entity.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

/**
 * 푸시 발송 결과 — 발송 토큰 1개당 1행.
 * 같은 토큰에 여러 계정이 묶여 있으면 가장 최근에 갱신된 기기(회원)를 대표로 기록한다.
 * 토큰 원문은 저장하지 않는다(앞 12자리만).
 */
@Entity
@Table(name = "push_history_details")
class PushHistoryDetail(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val pushHistoryDetailSeq: Long = 0L,

    @Column(nullable = false)
    val pushHistorySeq: Long,

    @Column(nullable = false)
    val memberSeq: Long,

    @Column(nullable = false)
    val memberDeviceSeq: Long,

    @Column(nullable = false, length = 12)
    val tokenPrefix: String,

    @Column(nullable = false, columnDefinition = "char(1)")
    val successYn: String,

    @Column(nullable = true, length = 50)
    val errorCode: String? = null,

    @Column(nullable = true, length = 500)
    val errorMessage: String? = null,
) : BaseEntity()
