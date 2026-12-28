package com.fillsa.admin.service.push

import com.fillsa.admin.common.dto.PageEnvelope
import com.fillsa.admin.service.member.MemberAdminQueryRepository
import com.fillsa.service.admin.AdminRepository
import com.fillsa.service.member.MemberDevice
import com.fillsa.service.member.MemberDeviceRepository
import com.fillsa.service.push.PushCommand
import com.fillsa.service.push.PushDispatcher
import com.fillsa.service.push.PushHistory
import com.fillsa.service.push.PushTargets
import com.fillsa.util.exception.BusinessException
import com.fillsa.util.exception.ErrorCode
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 어드민 푸시 — 발송 이력 조회 + 즉시 발송.
 * 서버 푸시는 iOS 만 대상이다(안드로이드는 앱 로컬 알림이라 FCM 토큰이 없다).
 */
@Service
class PushAdminService(
    private val pushAdminQueryRepository: PushAdminQueryRepository,
    private val pushResultAdminQueryRepository: PushResultAdminQueryRepository,
    private val memberDeviceRepository: MemberDeviceRepository,
    private val memberAdminQueryRepository: MemberAdminQueryRepository,
    private val adminRepository: AdminRepository,
    private val pushDispatcher: PushDispatcher,
) {
    /** 중복 클릭 등으로 같은 발송이 동시에 두 번 나가는 것을 막는다 (어드민 컨테이너 1개 기준) */
    private val sending = AtomicBoolean(false)

    @Transactional(readOnly = true)
    fun list(pageable: Pageable, pushType: PushHistory.PushType?, from: LocalDate?, to: LocalDate?): PageEnvelope<PushHistoryResponse> {
        if (from != null && to != null && from.isAfter(to)) {
            throw BusinessException(ErrorCode.INVALID_VALUE, "from 은 to 보다 늦을 수 없습니다.")
        }
        val page = pushAdminQueryRepository.search(
            pushType = pushType,
            fromAt = from?.atStartOfDay(),
            toAt = to?.plusDays(1)?.atStartOfDay(),
            pageable = withDefaultSort(pageable, "pushHistorySeq"),
        )
        val adminNames = adminNames(page.content.mapNotNull { it.adminSeq })
        return PageEnvelope.from(page) { PushHistoryResponse.from(it, it.adminSeq?.let(adminNames::get)) }
    }

    @Transactional(readOnly = true)
    fun get(pushHistorySeq: Long): PushHistoryResponse {
        val history = getHistory(pushHistorySeq)
        val adminName = history.adminSeq?.let { adminNames(listOf(it))[it] }
        return PushHistoryResponse.from(history, adminName)
    }

    @Transactional(readOnly = true)
    fun results(pushHistorySeq: Long, pageable: Pageable): PageEnvelope<PushResultResponse> {
        getHistory(pushHistorySeq)
        val page = pushResultAdminQueryRepository.findByPushHistorySeq(
            pushHistorySeq,
            withDefaultSort(pageable, "pushHistoryDetailSeq", Sort.Direction.ASC),
        )
        val nicknames = memberAdminQueryRepository.findAllById(page.content.map { it.memberSeq }.distinct())
            .associate { it.memberSeq to it.nickname }
        return PageEnvelope.from(page) { PushResultResponse.from(it, nicknames[it.memberSeq]) }
    }

    @Transactional(readOnly = true)
    fun countTargets(targetType: PushHistory.PushTargetType, memberSeqs: List<Long>?): PushTargetCountResponse {
        val devices = findTargets(targetType, memberSeqs)
        return PushTargetCountResponse(
            targetCount = PushTargets.distinctByToken(devices).size,
            memberCount = devices.map { it.member.memberSeq }.distinct().size,
        )
    }

    @Transactional
    fun send(adminSeq: Long, request: PushSendRequest): PushSendResponse {
        val title = request.title.trim()
        val body = request.body.trim()
        validateMessage(title, body)

        if (!pushDispatcher.isEnabled()) {
            throw BusinessException(ErrorCode.SERVICE_UNAVAILABLE, "FCM 이 설정되지 않아 푸시를 발송할 수 없습니다.")
        }
        val devices = findTargets(request.targetType, request.memberSeqs)
        if (devices.isEmpty()) {
            throw BusinessException(ErrorCode.INVALID_VALUE, "발송 대상이 없습니다. (알림을 허용한 iOS 기기만 대상)")
        }

        if (!sending.compareAndSet(false, true)) {
            throw BusinessException(ErrorCode.CONFLICT, "다른 푸시를 발송하는 중입니다. 잠시 후 다시 시도해 주세요.")
        }
        try {
            val result = pushDispatcher.dispatch(
                command = PushCommand(
                    pushType = PushHistory.PushType.MANUAL,
                    targetType = request.targetType,
                    title = title,
                    body = body,
                    adminSeq = adminSeq,
                ),
                devices = devices,
            )
            return PushSendResponse.from(result)
        } finally {
            sending.set(false)
        }
    }

    private fun findTargets(targetType: PushHistory.PushTargetType, memberSeqs: List<Long>?): List<MemberDevice> =
        when (targetType) {
            PushHistory.PushTargetType.ALL -> memberDeviceRepository.findPushTargets(MemberDevice.OsType.IOS)
            PushHistory.PushTargetType.MEMBERS -> {
                val seqs = memberSeqs.orEmpty().distinct()
                if (seqs.isEmpty()) {
                    throw BusinessException(ErrorCode.INVALID_VALUE, "특정 회원 발송은 memberSeqs 가 필요합니다.")
                }
                if (seqs.size > MAX_MEMBER_SEQS) {
                    throw BusinessException(ErrorCode.INVALID_VALUE, "특정 회원 발송은 최대 ${MAX_MEMBER_SEQS}명까지입니다.")
                }
                memberDeviceRepository.findPushTargetsByMemberSeqs(MemberDevice.OsType.IOS, seqs)
            }
        }

    private fun validateMessage(title: String, body: String) {
        if (title.isEmpty() || title.length > MAX_TITLE_LENGTH) {
            throw BusinessException(ErrorCode.INVALID_VALUE, "제목은 1~${MAX_TITLE_LENGTH}자여야 합니다.")
        }
        if (body.isEmpty() || body.length > MAX_BODY_LENGTH) {
            throw BusinessException(ErrorCode.INVALID_VALUE, "본문은 1~${MAX_BODY_LENGTH}자여야 합니다.")
        }
    }

    private fun getHistory(pushHistorySeq: Long): PushHistory =
        pushAdminQueryRepository.findById(pushHistorySeq)
            .orElseThrow { BusinessException(ErrorCode.NOT_FOUND, "존재하지 않는 pushHistorySeq: $pushHistorySeq") }

    private fun adminNames(adminSeqs: List<Long>): Map<Long, String> =
        if (adminSeqs.isEmpty()) emptyMap()
        else adminRepository.findAllById(adminSeqs.distinct()).associate { it.adminSeq to it.name }

    private fun withDefaultSort(pageable: Pageable, property: String, direction: Sort.Direction = Sort.Direction.DESC): Pageable =
        if (pageable.sort.isSorted) pageable
        else PageRequest.of(pageable.pageNumber, pageable.pageSize, Sort.by(direction, property))

    companion object {
        const val MAX_TITLE_LENGTH = 50
        const val MAX_BODY_LENGTH = 500
        const val MAX_MEMBER_SEQS = 100
    }
}
