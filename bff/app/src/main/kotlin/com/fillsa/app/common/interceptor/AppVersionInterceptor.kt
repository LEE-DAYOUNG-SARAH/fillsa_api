package com.fillsa.app.common.interceptor

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import mu.KotlinLogging
import org.springframework.stereotype.Component
import org.springframework.web.servlet.HandlerInterceptor
import com.fillsa.app.common.client.AppClientHeaders
import com.fillsa.app.service.appVersion.AppVersionService

@Component
class AppVersionInterceptor(
    private val appVersionService: AppVersionService
): HandlerInterceptor {
    private val log = KotlinLogging.logger {  }

    override fun preHandle(request: HttpServletRequest, response: HttpServletResponse, handler: Any): Boolean {
        val clientVersion = request.getHeader(AppClientHeaders.APP_VERSION)
        val clientOs = request.getHeader(AppClientHeaders.APP_OS)
        log.debug { "clientVersion = [$clientVersion], clientOs = [$clientOs]" }

        appVersionService.verifyAppVersion(clientVersion, AppClientHeaders.resolveOs(clientOs))

        return true
    }
}