package com.fillsa.admin.service.banner

import com.fillsa.service.popup.Banner
import com.fillsa.service.popup.Popup
import java.time.LocalDateTime

/** 노출 기간은 한국 시간. 시간대 없는 `2026-12-31T00:00:00` 을 보내고, 오프셋이 붙으면 한국 시간으로 바꿔 저장한다. */
data class BannerSaveRequest(
    val title: String,
    /** 필수. 비었으면 400. */
    val imageUrl: String? = null,
    /** 탭 이동 종류. 생략하면 NONE. */
    val linkType: Popup.LinkType = Popup.LinkType.NONE,
    /** DEEPLINK: 앱 딥링크 URI, EXTERNAL: https URL. NONE 이면 무시(null 저장). */
    val linkUrl: String? = null,
    val startDateTime: LocalDateTime,
    val endDateTime: LocalDateTime,
    val isActive: Boolean = true,
)

data class BannerActiveRequest(
    val isActive: Boolean,
)

data class BannerResponse(
    val bannerSeq: Long,
    val title: String,
    val imageUrl: String,
    val linkType: Popup.LinkType,
    val linkUrl: String?,
    val startDateTime: LocalDateTime,
    val endDateTime: LocalDateTime,
    val isActive: Boolean,
    /** 지금 앱에 실제로 노출 중인 배너인지 (기간 안·활성·겹치면 최신 1건) */
    val isExposed: Boolean,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime,
) {
    companion object {
        fun from(banner: Banner, exposedBannerSeq: Long?) = BannerResponse(
            bannerSeq = banner.bannerSeq,
            title = banner.title,
            imageUrl = banner.imageUrl,
            linkType = banner.linkType,
            linkUrl = banner.linkUrl,
            startDateTime = banner.startDateTime,
            endDateTime = banner.endDateTime,
            isActive = banner.isActive,
            isExposed = banner.bannerSeq == exposedBannerSeq,
            createdAt = banner.createdAt,
            updatedAt = banner.updatedAt,
        )
    }
}
