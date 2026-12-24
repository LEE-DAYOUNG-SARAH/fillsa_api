package com.fillsa.admin.service.popup

import com.fillsa.service.popup.Popup
import com.fillsa.util.exception.BusinessException
import com.fillsa.util.exception.ErrorCode

/**
 * 팝업 탭 이동 링크 검증·정규화.
 *
 * - NONE: linkUrl 은 버린다(null 저장).
 * - DEEPLINK: `스킴://...` 형식의 앱 딥링크. 웹·스크립트 스킴(http, https, javascript, data 등)은 거부.
 *   앱 스킴이 확정되면 여기서 스킴을 고정한다.
 * - EXTERNAL: https URL 만 허용.
 * - VERSION_UPDATE 팝업은 링크를 붙이지 않는다(신규 기능 안내 전용, 버튼은 [닫기]만).
 */
object PopupLinkPolicy {

    data class Link(val type: Popup.LinkType, val url: String?)

    private const val MAX_URL_LENGTH = 500
    private val DEEPLINK_PATTERN = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://\\S+$")
    private val EXTERNAL_PATTERN = Regex("^https://[^\\s/?#]+\\.[^\\s/?#]+\\S*$")
    private val FORBIDDEN_DEEPLINK_SCHEMES = setOf("http", "https", "javascript", "data", "file", "intent", "about", "vbscript")

    fun normalize(popupType: Popup.PopupType, linkType: Popup.LinkType, linkUrl: String?): Link {
        val url = linkUrl?.trim()?.takeIf { it.isNotEmpty() }

        if (linkType == Popup.LinkType.NONE) return Link(Popup.LinkType.NONE, null)

        if (popupType == Popup.PopupType.VERSION_UPDATE) {
            throw invalid("버전 업데이트 팝업에는 이동 링크를 설정할 수 없습니다.")
        }
        if (url == null) throw invalid("linkType 이 ${linkType.name} 이면 linkUrl 은 필수입니다.")
        if (url.length > MAX_URL_LENGTH) throw invalid("linkUrl 은 최대 ${MAX_URL_LENGTH}자입니다.")

        when (linkType) {
            Popup.LinkType.DEEPLINK -> {
                val scheme = url.substringBefore("://").lowercase()
                if (!DEEPLINK_PATTERN.matches(url) || scheme in FORBIDDEN_DEEPLINK_SCHEMES) {
                    throw invalid("딥링크는 앱 스킴 형식(예: fillsa://calendar)이어야 합니다.")
                }
            }
            Popup.LinkType.EXTERNAL -> {
                if (!EXTERNAL_PATTERN.matches(url)) {
                    throw invalid("외부 링크는 https:// 로 시작하는 주소만 허용합니다.")
                }
            }
            Popup.LinkType.NONE -> Unit
        }
        return Link(linkType, url)
    }

    private fun invalid(message: String) = BusinessException(ErrorCode.INVALID_VALUE, message)
}
