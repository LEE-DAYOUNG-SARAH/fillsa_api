package com.fillsa.app.api.popup

import com.fillsa.app.common.client.AppClientHeaders
import io.swagger.v3.oas.annotations.Operation
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import com.fillsa.app.api.popup.PopupResponse
import com.fillsa.app.api.popup.VersionUpdatePopupRequest
import com.fillsa.app.service.popup.PopupService

@RestController
@RequestMapping("/api/v1/popups")
class PopupController(
    private val popupService: PopupService
) {
    @Operation(summary = "일반 팝업 조회 API")
    @GetMapping("/general")
    fun generalPopup(
        @RequestHeader(AppClientHeaders.APP_OS, required = false) appOs: String?,
    ): ResponseEntity<PopupResponse?> = ResponseEntity.ok(
        popupService.generalPopup(AppClientHeaders.popupTargetOs(appOs))
    )

    @Operation(summary = "버전 업데이트 팝업 조회 API")
    @GetMapping("/version-update")
    fun versionUpdatePopup(
        request: VersionUpdatePopupRequest,
        @RequestHeader(AppClientHeaders.APP_OS, required = false) appOs: String?,
    ): ResponseEntity<PopupResponse?> = ResponseEntity.ok(
        popupService.versionUpdatePopup(request, AppClientHeaders.popupTargetOs(appOs))
    )
}