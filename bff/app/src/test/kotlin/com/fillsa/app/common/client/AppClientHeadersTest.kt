package com.fillsa.app.common.client

import com.fillsa.service.appversion.AppVersion
import com.fillsa.service.popup.Popup
import com.fillsa.util.exception.ErrorCode
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class AppClientHeadersTest {

    @Test
    fun `X-App-Os - 없거나 비면 LEGACY, 대소문자 무시`() {
        assertThat(AppClientHeaders.resolveOs(null)).isEqualTo(AppVersion.OsType.LEGACY)
        assertThat(AppClientHeaders.resolveOs(" ")).isEqualTo(AppVersion.OsType.LEGACY)
        assertThat(AppClientHeaders.resolveOs("ios")).isEqualTo(AppVersion.OsType.IOS)
        assertThat(AppClientHeaders.resolveOs("ANDROID")).isEqualTo(AppVersion.OsType.ANDROID)
    }

    @Test
    fun `X-App-Os - IOS·ANDROID 외 값(LEGACY 포함)은 1007`() {
        listOf("WEB", "LEGACY").forEach {
            assertThatThrownBy { AppClientHeaders.resolveOs(it) }
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.UNSUPPORTED_APP_VERSION)
        }
    }

    @Test
    fun `팝업 대상 OS - 헤더 없으면 null`() {
        assertThat(AppClientHeaders.popupTargetOs(null)).isNull()
        assertThat(AppClientHeaders.popupTargetOs("IOS")).isEqualTo(Popup.TargetOs.IOS)
    }
}
