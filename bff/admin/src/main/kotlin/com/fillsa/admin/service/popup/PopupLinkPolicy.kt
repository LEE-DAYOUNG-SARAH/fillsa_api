package com.fillsa.admin.service.popup

import com.fillsa.admin.common.link.LinkPolicy
import com.fillsa.service.popup.Popup
import com.fillsa.util.exception.BusinessException
import com.fillsa.util.exception.ErrorCode

/**
 * 팝업 탭 이동 링크 검증. 공통 규칙은 [LinkPolicy], 팝업 전용 규칙만 여기서 더한다.
 * - VERSION_UPDATE 팝업은 링크를 붙이지 않는다(신규 기능 안내 전용, 버튼은 [닫기]만).
 */
object PopupLinkPolicy {

    fun normalize(popupType: Popup.PopupType, linkType: Popup.LinkType, linkUrl: String?): LinkPolicy.Link {
        if (linkType != Popup.LinkType.NONE && popupType == Popup.PopupType.VERSION_UPDATE) {
            throw BusinessException(ErrorCode.INVALID_VALUE, "버전 업데이트 팝업에는 이동 링크를 설정할 수 없습니다.")
        }
        return LinkPolicy.normalize(linkType, linkUrl)
    }
}
