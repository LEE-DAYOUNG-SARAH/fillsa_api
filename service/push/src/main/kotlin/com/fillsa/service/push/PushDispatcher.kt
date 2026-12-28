package com.fillsa.service.push

import com.fillsa.service.member.MemberDevice
import mu.KotlinLogging
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional

/**
 * 푸시 발송 + 이력 기록 + 무효 토큰 정리. 스케줄 발송(앱)과 어드민 수동 발송이 같은 경로를 쓴다.
 *
 * - 같은 토큰은 1회만 발송한다(한 기기에서 여러 계정으로 로그인한 경우).
 * - 이력 저장은 별도 트랜잭션([PushHistoryRecorder])이라, 저장이 실패해도 발송·토큰 정리에는 영향이 없다.
 * - 무효 토큰 정리는 호출부 트랜잭션 안에서 MemberDevice 를 갱신한다 — 호출부는 @Transactional 이어야 한다.
 */
@Service
class PushDispatcher(
    private val pushSender: PushSender,
    private val pushHistoryRecorder: PushHistoryRecorder,
) {
    private val log = KotlinLogging.logger { }

    fun isEnabled(): Boolean = pushSender.isEnabled()

    fun dispatch(command: PushCommand, devices: List<MemberDevice>): PushDispatchResult {
        val targets = PushTargets.distinctByToken(devices)
        if (targets.isEmpty()) {
            log.info { "푸시 발송 대상 없음 [${command.pushType}]" }
            return PushDispatchResult(pushHistorySeq = null, targetCount = 0, successCount = 0, failureCount = 0, invalidTokenCount = 0)
        }

        val results = pushSender.send(command.title, command.body, targets.map { it.token })
        val resultByToken = results.associateBy { it.token }

        // 무효 토큰 정리 — 같은 토큰을 가진 모든 기기 행에서 지운다
        val invalidTokens = results.filter { it.invalidToken }.map { it.token }.toSet()
        devices.filter { it.pushToken in invalidTokens }.forEach { it.clearPushToken() }

        val result = PushDispatchResult(
            pushHistorySeq = null,
            targetCount = targets.size,
            successCount = results.count { it.success },
            failureCount = results.count { !it.success },
            invalidTokenCount = invalidTokens.size,
        )

        val historySeq = runCatching {
            pushHistoryRecorder.record(command, result, targets.map { it to resultByToken.getValue(it.token) })
        }.onFailure {
            log.error(it) { "푸시 이력 저장 실패 [${command.pushType}] — 발송은 완료됨" }
        }.getOrNull()

        log.info { "푸시 발송 [${command.pushType}]: 대상 ${result.targetCount}, 성공 ${result.successCount}, 실패 ${result.failureCount}, 무효 정리 ${result.invalidTokenCount}" }
        return result.copy(pushHistorySeq = historySeq)
    }
}

data class PushCommand(
    val pushType: PushHistory.PushType,
    val targetType: PushHistory.PushTargetType,
    val title: String,
    val body: String,
    val adminSeq: Long? = null,
)

data class PushDispatchResult(
    /** 이력 저장 실패 시 null */
    val pushHistorySeq: Long?,
    val targetCount: Int,
    val successCount: Int,
    val failureCount: Int,
    val invalidTokenCount: Int,
)

@Service
class PushHistoryRecorder(
    private val pushHistoryRepository: PushHistoryRepository,
    private val pushHistoryDetailRepository: PushHistoryDetailRepository,
) {
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    fun record(
        command: PushCommand,
        result: PushDispatchResult,
        targetResults: List<Pair<PushTarget, PushSendResult>>,
    ): Long {
        val history = pushHistoryRepository.save(
            PushHistory(
                pushType = command.pushType,
                targetType = command.targetType,
                title = command.title,
                body = command.body,
                targetCount = result.targetCount,
                successCount = result.successCount,
                failureCount = result.failureCount,
                invalidTokenCount = result.invalidTokenCount,
                adminSeq = command.adminSeq,
            ),
        )
        pushHistoryDetailRepository.saveAll(
            targetResults.map { (target, sendResult) ->
                PushHistoryDetail(
                    pushHistorySeq = history.pushHistorySeq,
                    memberSeq = target.memberSeq,
                    memberDeviceSeq = target.memberDeviceSeq,
                    tokenPrefix = target.token.take(12),
                    successYn = if (sendResult.success) "Y" else "N",
                    errorCode = sendResult.errorCode?.take(50),
                    errorMessage = sendResult.errorMessage?.take(500),
                )
            },
        )
        return history.pushHistorySeq
    }
}
