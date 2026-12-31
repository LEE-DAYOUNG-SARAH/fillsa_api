package com.fillsa.app.common.client

import com.fillsa.service.appversion.AppVersion
import com.fillsa.service.popup.Popup
import com.fillsa.util.exception.BusinessException
import com.fillsa.util.exception.ErrorCode

/**
 * 앱이 모든 `/api` 요청에 붙이는 클라이언트 헤더.
 * - `X-App-Version`: 앱 버전(필수)
 * - `X-App-Os`: `IOS` / `ANDROID`. 이 헤더가 생기기 전에 배포된 구버전 앱은 보내지 않으므로 없으면 [AppVersion.OsType.LEGACY] 로 본다.
 */
object AppClientHeaders {
    const val APP_VERSION = "X-App-Version"
    const val APP_OS = "X-App-Os"

    /** 헤더 값 → OS. 없거나 비면 LEGACY, IOS·ANDROID 가 아니면 1007. */
    fun resolveOs(value: String?): AppVersion.OsType {
        if (value.isNullOrBlank()) return AppVersion.OsType.LEGACY
        return when (value.trim().uppercase()) {
            "IOS" -> AppVersion.OsType.IOS
            "ANDROID" -> AppVersion.OsType.ANDROID
            else -> throw BusinessException(ErrorCode.UNSUPPORTED_APP_VERSION)
        }
    }

    /** 팝업 대상 OS 필터. LEGACY(헤더 없음)는 null → ALL 팝업만 받는다. */
    fun popupTargetOs(value: String?): Popup.TargetOs? =
        when (resolveOs(value)) {
            AppVersion.OsType.IOS -> Popup.TargetOs.IOS
            AppVersion.OsType.ANDROID -> Popup.TargetOs.ANDROID
            AppVersion.OsType.LEGACY -> null
        }
}
