package com.fillsa.app.api.banner

import com.fillsa.app.service.banner.BannerResponse
import com.fillsa.app.service.banner.BannerService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/banners")
@Tag(name = "banners", description = "홈 배너")
class BannerController(
    private val bannerService: BannerService,
) {
    @Operation(summary = "노출 중인 홈 배너 조회 (없으면 빈 본문)")
    @GetMapping("/active")
    fun activeBanner(): ResponseEntity<BannerResponse?> = ResponseEntity.ok(bannerService.activeBanner())
}
