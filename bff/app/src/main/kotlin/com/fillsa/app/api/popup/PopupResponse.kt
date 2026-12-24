package com.fillsa.app.api.popup

import io.swagger.v3.oas.annotations.media.Schema
import com.fillsa.service.popup.Popup

data class PopupResponse(
    @Schema(description = "팝업 일련번호", required = true)
    val popupSeq: Long,

    @Schema(description = "팝업 타입", required = true)
    val popupType: Popup.PopupType,

    @Schema(description = "팝업 제목", required = true)
    val title: String,

    @Schema(description = "팝업 내용", required = true)
    val content: String,

    @Schema(description = "팝업 이미지 url", required = false)
    val imageUrl: String?,

    @Schema(description = "팝업 이미지 탭 시 이동 종류 (NONE: 이동 없음, DEEPLINK: 앱 내부 화면, EXTERNAL: 외부 브라우저)", required = true)
    val linkType: Popup.LinkType,

    @Schema(description = "이동 주소 (DEEPLINK: 앱 딥링크 URI, EXTERNAL: https URL, NONE: null)", required = false)
    val linkUrl: String?,
) {
    companion object {
        fun from(popup: Popup): PopupResponse {
            return PopupResponse(
                popupSeq = popup.popupSeq,
                popupType = popup.popupType,
                title = popup.title,
                content = popup.content,
                imageUrl = popup.imageUrl,
                linkType = popup.linkType,
                linkUrl = popup.linkUrl,
            )
        }
    }
}
