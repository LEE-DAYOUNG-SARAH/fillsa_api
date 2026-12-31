package com.fillsa.admin.service.appversion

import com.fillsa.service.appversion.AppVersion
import java.time.LocalDateTime

data class AppVersionModifyRequest(
    val minVersion: String? = null,
    val nowVersion: String? = null,
)

data class AppVersionResponse(
    val osType: AppVersion.OsType,
    val minVersion: String,
    val nowVersion: String,
    val updatedAt: LocalDateTime,
) {
    companion object {
        fun from(appVersion: AppVersion) = AppVersionResponse(
            osType = appVersion.osType,
            minVersion = appVersion.minVersion,
            nowVersion = appVersion.nowVersion,
            updatedAt = appVersion.updatedAt,
        )
    }
}

/** OS 별 버전 정보. legacy = `X-App-Os` 헤더를 보내지 않는 구버전 앱에 적용. */
data class AppVersionsResponse(
    val ios: AppVersionResponse,
    val android: AppVersionResponse,
    val legacy: AppVersionResponse,
)
