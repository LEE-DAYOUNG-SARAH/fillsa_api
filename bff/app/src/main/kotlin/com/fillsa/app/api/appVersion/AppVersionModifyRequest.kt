package com.fillsa.app.api.appVersion

import com.fillsa.service.appversion.AppVersion
import io.swagger.v3.oas.annotations.media.Schema

data class AppVersionModifyRequest (
    @Schema(description = "최소버전(안보내면 변경안함)")
    val minVersion: String?,

    @Schema(description = "현재버전(안보내면 변경안함)")
    val nowVersion: String?,

    @Schema(description = "수정할 OS (IOS, ANDROID, LEGACY). 안보내면 LEGACY(X-App-Os 미전송 구버전)")
    val osType: AppVersion.OsType? = null,
)