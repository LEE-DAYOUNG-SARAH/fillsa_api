package com.fillsa.app.common.client

import com.fillsa.service.appversion.AppVersion
import com.fillsa.service.popup.Popup
import com.fillsa.util.exception.BusinessException
import com.fillsa.util.exception.ErrorCode

/**
 * 앱이 모든 `/api` 요청에 붙이는 클라이언트 헤더. 둘 다 필수다.
 * - `X-App-Version`: 앱 버전
 * - `X-App-Os`: `IOS` / `ANDROID`. 없거나 다른 값이면 1007(UNSUPPORTED_APP_VERSION) — 헤더를 보내지 않는 구버전 앱은 강제 업데이트 대상이다.
 */
object AppClientHeaders {
    const val APP_VERSION = "X-App-Version"
    const val APP_OS = "X-App-Os"

    /** 헤더 값 → OS. 없거나 IOS·ANDROID 가 아니면 1007. 대소문자는 무시한다. */
    fun resolveOs(value: String?): AppVersion.OsType =
        when (value?.trim()?.uppercase()) {
            "IOS" -> AppVersion.OsType.IOS
            "ANDROID" -> AppVersion.OsType.ANDROID
            else -> throw BusinessException(ErrorCode.UNSUPPORTED_APP_VERSION)
        }

    /** 팝업 대상 OS 필터 — 이 OS 대상이거나 ALL 인 팝업만 나간다. */
    fun popupTargetOs(value: String?): Popup.TargetOs =
        when (resolveOs(value)) {
            AppVersion.OsType.IOS -> Popup.TargetOs.IOS
            AppVersion.OsType.ANDROID -> Popup.TargetOs.ANDROID
        }
}
