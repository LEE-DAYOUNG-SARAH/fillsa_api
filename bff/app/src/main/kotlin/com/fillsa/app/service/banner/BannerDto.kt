package com.fillsa.app.service.banner

import com.fillsa.service.popup.Banner
import com.fillsa.service.popup.Popup
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "앱 홈 배너")
data class BannerResponse(
    @Schema(description = "배너 일련번호")
    val bannerSeq: Long,
    @Schema(description = "제목")
    val title: String,
    @Schema(description = "썸네일 이미지 URL", nullable = true)
    val imageUrl: String?,
    @Schema(description = "탭 이동 종류 — NONE: 이동 없음, DEEPLINK: 앱 내부 화면, EXTERNAL: 외부 브라우저")
    val linkType: Popup.LinkType,
    @Schema(description = "이동 주소 — DEEPLINK 는 앱 딥링크 URI, EXTERNAL 은 https URL, NONE 이면 null", nullable = true)
    val linkUrl: String?,
) {
    companion object {
        fun from(banner: Banner) = BannerResponse(
            bannerSeq = banner.bannerSeq,
            title = banner.title,
            imageUrl = banner.imageUrl,
            linkType = banner.linkType,
            linkUrl = banner.linkUrl,
        )
    }
}
