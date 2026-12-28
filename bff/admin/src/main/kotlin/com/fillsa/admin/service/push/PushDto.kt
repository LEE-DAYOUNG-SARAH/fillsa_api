package com.fillsa.admin.service.push

import com.fillsa.service.push.PushDispatchResult
import com.fillsa.service.push.PushHistory
import com.fillsa.service.push.PushHistoryDetail
import java.time.LocalDateTime

/** 수동 발송 요청. targetType=MEMBERS 면 memberSeqs 필수, ALL 이면 memberSeqs 는 무시한다. */
data class PushSendRequest(
    val title: String,
    val body: String,
    val targetType: PushHistory.PushTargetType,
    val memberSeqs: List<Long>? = null,
)

data class PushTargetCountResponse(
    /** 실제 발송 토큰 수(같은 기기 중복 제거 후) */
    val targetCount: Int,
    /** 대상 회원 수 */
    val memberCount: Int,
)

data class PushSendResponse(
    /** 이력 저장 실패 시 null (발송은 완료) */
    val pushHistorySeq: Long?,
    val targetCount: Int,
    val successCount: Int,
    val failureCount: Int,
    val invalidTokenCount: Int,
) {
    companion object {
        fun from(result: PushDispatchResult) = PushSendResponse(
            pushHistorySeq = result.pushHistorySeq,
            targetCount = result.targetCount,
            successCount = result.successCount,
            failureCount = result.failureCount,
            invalidTokenCount = result.invalidTokenCount,
        )
    }
}

data class PushHistoryResponse(
    val pushHistorySeq: Long,
    val pushType: PushHistory.PushType,
    val targetType: PushHistory.PushTargetType,
    val title: String,
    val body: String,
    val targetCount: Int,
    val successCount: Int,
    val failureCount: Int,
    val invalidTokenCount: Int,
    val adminSeq: Long?,
    /** 수동 발송자 이름. 스케줄 발송·삭제된 관리자는 null */
    val adminName: String?,
    /** 발송 일시 */
    val sentAt: LocalDateTime,
) {
    companion object {
        fun from(history: PushHistory, adminName: String?) = PushHistoryResponse(
            pushHistorySeq = history.pushHistorySeq,
            pushType = history.pushType,
            targetType = history.targetType,
            title = history.title,
            body = history.body,
            targetCount = history.targetCount,
            successCount = history.successCount,
            failureCount = history.failureCount,
            invalidTokenCount = history.invalidTokenCount,
            adminSeq = history.adminSeq,
            adminName = adminName,
            sentAt = history.createdAt,
        )
    }
}

data class PushResultResponse(
    val pushHistoryDetailSeq: Long,
    val memberSeq: Long,
    val nickname: String?,
    val memberDeviceSeq: Long,
    /** 토큰 앞 12자리 */
    val tokenPrefix: String,
    /** Y / N */
    val successYn: String,
    val errorCode: String?,
    val errorMessage: String?,
) {
    companion object {
        fun from(detail: PushHistoryDetail, nickname: String?) = PushResultResponse(
            pushHistoryDetailSeq = detail.pushHistoryDetailSeq,
            memberSeq = detail.memberSeq,
            nickname = nickname,
            memberDeviceSeq = detail.memberDeviceSeq,
            tokenPrefix = detail.tokenPrefix,
            successYn = detail.successYn,
            errorCode = detail.errorCode,
            errorMessage = detail.errorMessage,
        )
    }
}
