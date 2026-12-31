package com.fillsa.admin.api.banner

import com.fillsa.admin.common.dto.PageEnvelope
import com.fillsa.admin.service.banner.BannerActiveRequest
import com.fillsa.admin.service.banner.BannerAdminService
import com.fillsa.admin.service.banner.BannerResponse
import com.fillsa.admin.service.banner.BannerSaveRequest
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.data.domain.Pageable
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/admin/v1/banners")
@Tag(name = "banners", description = "배너 관리")
class BannerAdminController(
    private val bannerAdminService: BannerAdminService,
) {

    @GetMapping
    @Operation(summary = "배너 목록 (기본 정렬 bannerSeq,desc)")
    fun getBanners(
        pageable: Pageable,
        @RequestParam(required = false) isActive: Boolean?,
        @RequestParam(required = false) keyword: String?,
    ): ResponseEntity<PageEnvelope<BannerResponse>> =
        ResponseEntity.ok(bannerAdminService.list(pageable, isActive, keyword))

    @GetMapping("/exposed")
    @Operation(summary = "지금 앱에 노출 중인 배너 (없으면 204)")
    fun getExposedBanner(): ResponseEntity<BannerResponse> =
        bannerAdminService.exposed()?.let { ResponseEntity.ok(it) } ?: ResponseEntity.noContent().build()

    @PostMapping
    @Operation(summary = "배너 등록")
    fun createBanner(@RequestBody request: BannerSaveRequest): ResponseEntity<BannerResponse> =
        ResponseEntity.status(HttpStatus.CREATED).body(bannerAdminService.create(request))

    @PutMapping("/{bannerSeq}")
    @Operation(summary = "배너 수정")
    fun updateBanner(
        @PathVariable bannerSeq: Long,
        @RequestBody request: BannerSaveRequest,
    ): ResponseEntity<BannerResponse> =
        ResponseEntity.ok(bannerAdminService.update(bannerSeq, request))

    @PatchMapping("/{bannerSeq}/active")
    @Operation(summary = "배너 노출 토글 (목록 스위치용)")
    fun toggleBannerActive(
        @PathVariable bannerSeq: Long,
        @RequestBody request: BannerActiveRequest,
    ): ResponseEntity<BannerResponse> =
        ResponseEntity.ok(bannerAdminService.toggleActive(bannerSeq, request.isActive))

    @DeleteMapping("/{bannerSeq}")
    @Operation(summary = "배너 삭제")
    fun deleteBanner(@PathVariable bannerSeq: Long): ResponseEntity<Void> {
        bannerAdminService.delete(bannerSeq)
        return ResponseEntity.noContent().build()
    }
}
