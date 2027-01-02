package com.fillsa.app.common.interceptor

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import mu.KotlinLogging
import org.springframework.stereotype.Component
import org.springframework.web.servlet.HandlerInterceptor
import com.fillsa.app.service.appVersion.AppVersionService

@Component
class AppVersionInterceptor(
    private val appVersionService: AppVersionService
): HandlerInterceptor {
    private val log = KotlinLogging.logger {  }

    override fun preHandle(request: HttpServletRequest, response: HttpServletResponse, handler: Any): Boolean {
        // 테스트 헤더가 하나라도 있으면 OS 별 규칙으로 검사한다(기존 헤더는 보지 않음). 없으면 기존 동작 그대로.
        val testVersion = request.getHeader(TEST_APP_VERSION)
        val testOs = request.getHeader(TEST_APP_OS)
        if (testVersion != null || testOs != null) {
            log.debug { "testAppVersion = [$testVersion], testAppOs = [$testOs]" }
            appVersionService.verifyTestHeaders(testVersion, testOs)
            return true
        }

        val clientVersion = request.getHeader("X-App-Version")
        log.debug { "clientVersion = [$clientVersion]" }

        appVersionService.verifyAppVersion(clientVersion)

        return true
    }

    companion object {
        const val TEST_APP_VERSION = "X-Test-App-Version"
        const val TEST_APP_OS = "X-Test-App-Os"
    }
}
