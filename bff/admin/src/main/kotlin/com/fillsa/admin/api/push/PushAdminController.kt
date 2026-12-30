package com.fillsa.admin.api.push

import com.fillsa.admin.common.dto.PageEnvelope
import com.fillsa.admin.common.security.AdminPrincipal
import com.fillsa.admin.service.push.PushAdminService
import com.fillsa.admin.service.push.PushHistoryResponse
import com.fillsa.admin.service.push.PushResultResponse
import com.fillsa.admin.service.push.PushSendRequest
import com.fillsa.admin.service.push.PushSendResponse
import com.fillsa.admin.service.push.PushTargetCountResponse
import com.fillsa.service.push.PushHistory
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.data.domain.Pageable
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate

@RestController
@RequestMapping("/api/admin/v1/pushes")
@Tag(name = "pushes", description = "푸시 발송·이력 (iOS 서버 푸시)")
class PushAdminController(
    private val pushAdminService: PushAdminService,
) {

    @GetMapping
    @Operation(summary = "푸시 발송 이력 목록 (기본 정렬 pushHistorySeq,desc)")
    fun getPushes(
        pageable: Pageable,
        @RequestParam(required = false) pushType: PushHistory.PushType?,
        @RequestParam(required = false) from: LocalDate?,
        @RequestParam(required = false) to: LocalDate?,
    ): ResponseEntity<PageEnvelope<PushHistoryResponse>> =
        ResponseEntity.ok(pushAdminService.list(pageable, pushType, from, to))

    @GetMapping("/{pushHistorySeq}")
    @Operation(summary = "푸시 발송 이력 단건")
    fun getPush(@PathVariable pushHistorySeq: Long): ResponseEntity<PushHistoryResponse> =
        ResponseEntity.ok(pushAdminService.get(pushHistorySeq))

    @GetMapping("/{pushHistorySeq}/results")
    @Operation(summary = "푸시 발송 기기별 결과 (기본 정렬 pushHistoryDetailSeq,asc)")
    fun getPushResults(
        @PathVariable pushHistorySeq: Long,
        pageable: Pageable,
    ): ResponseEntity<PageEnvelope<PushResultResponse>> =
        ResponseEntity.ok(pushAdminService.results(pushHistorySeq, pageable))

    @GetMapping("/targets/count")
    @Operation(summary = "발송 대상 수 미리보기 (알림 허용 iOS 기기, 중복 토큰 제거)")
    fun countTargets(
        @RequestParam targetType: PushHistory.PushTargetType,
        @RequestParam(required = false) memberSeqs: List<Long>?,
    ): ResponseEntity<PushTargetCountResponse> =
        ResponseEntity.ok(pushAdminService.countTargets(targetType, memberSeqs))

    @PostMapping
    @Operation(summary = "푸시 즉시 발송 (예약 없음)")
    fun sendPush(
        @AuthenticationPrincipal principal: AdminPrincipal,
        @RequestBody request: PushSendRequest,
    ): ResponseEntity<PushSendResponse> =
        ResponseEntity.status(HttpStatus.CREATED).body(pushAdminService.send(principal.adminSeq, request))
}
