package com.fillsa.app.common.client

import com.fillsa.service.appversion.AppVersion
import com.fillsa.service.popup.Popup
import com.fillsa.util.exception.ErrorCode
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class AppClientHeadersTest {

    @Test
    fun `X-App-Os - IOS·ANDROID 는 대소문자 무시`() {
        assertThat(AppClientHeaders.resolveOs("ios")).isEqualTo(AppVersion.OsType.IOS)
        assertThat(AppClientHeaders.resolveOs(" ANDROID ")).isEqualTo(AppVersion.OsType.ANDROID)
    }

    @Test
    fun `X-App-Os - 없거나 비었거나 다른 값이면 1007`() {
        listOf(null, "", " ", "WEB", "LEGACY").forEach {
            assertThatThrownBy { AppClientHeaders.resolveOs(it) }
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.UNSUPPORTED_APP_VERSION)
        }
    }

    @Test
    fun `팝업 대상 OS - 헤더 OS 로 변환, 없으면 1007`() {
        assertThat(AppClientHeaders.popupTargetOs("IOS")).isEqualTo(Popup.TargetOs.IOS)
        assertThat(AppClientHeaders.popupTargetOs("android")).isEqualTo(Popup.TargetOs.ANDROID)
        assertThatThrownBy { AppClientHeaders.popupTargetOs(null) }
            .hasFieldOrPropertyWithValue("errorCode", ErrorCode.UNSUPPORTED_APP_VERSION)
    }
}
