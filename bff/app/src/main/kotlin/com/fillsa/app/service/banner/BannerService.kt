package com.fillsa.app.service.banner

import com.fillsa.service.popup.BannerRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

@Service
class BannerService(
    private val bannerRepository: BannerRepository,
) {
    /**
     * 지금 노출할 배너 1건. 없으면 null — 앱은 배너 영역을 숨긴다.
     * 기간이 겹치는 활성 배너가 여럿이면 가장 최근 등록된 것을 고른다(일반 팝업과 같은 규칙).
     * 컨테이너 시간대가 Asia/Seoul 이므로 now 는 한국 시간이다.
     */
    @Transactional(readOnly = true)
    fun activeBanner(now: LocalDateTime = LocalDateTime.now()): BannerResponse? =
        bannerRepository.findActiveBanner(now)?.let { BannerResponse.from(it) }
}
