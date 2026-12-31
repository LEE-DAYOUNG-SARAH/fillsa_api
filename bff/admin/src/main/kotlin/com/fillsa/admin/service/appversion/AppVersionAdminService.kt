package com.fillsa.admin.service.appversion

import com.fillsa.service.appversion.AppVersion
import com.fillsa.service.appversion.AppVersionRepository
import com.fillsa.util.exception.BusinessException
import com.fillsa.util.exception.ErrorCode
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * ⚠️ 앱 서버는 최소 버전을 OS 별로 최대 60초 캐시한다 — 여기서 바꾼 값은 앱 서버에 최대 1분 뒤 반영된다.
 */
@Service
class AppVersionAdminService(
    private val appVersionRepository: AppVersionRepository,
) {
    @Transactional(readOnly = true)
    fun get(): AppVersionsResponse = AppVersionsResponse(
        ios = AppVersionResponse.from(getAppVersion(AppVersion.OsType.IOS)),
        android = AppVersionResponse.from(getAppVersion(AppVersion.OsType.ANDROID)),
        legacy = AppVersionResponse.from(getAppVersion(AppVersion.OsType.LEGACY)),
    )

    @Transactional
    fun update(osType: AppVersion.OsType, request: AppVersionModifyRequest): AppVersionResponse {
        val appVersion = getAppVersion(osType)
        appVersion.modify(request.minVersion, request.nowVersion)
        return AppVersionResponse.from(appVersion)
    }

    private fun getAppVersion(osType: AppVersion.OsType): AppVersion =
        appVersionRepository.findByOsType(osType)
            ?: throw BusinessException(ErrorCode.NOT_FOUND, "앱 버전 정보가 존재하지 않습니다: $osType")
}
