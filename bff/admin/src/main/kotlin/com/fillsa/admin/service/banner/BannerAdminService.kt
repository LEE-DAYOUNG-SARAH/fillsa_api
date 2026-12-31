package com.fillsa.admin.service.banner

import com.fillsa.admin.common.dto.PageEnvelope
import com.fillsa.admin.common.link.LinkPolicy
import com.fillsa.service.popup.Banner
import com.fillsa.service.popup.BannerRepository
import com.fillsa.util.exception.BusinessException
import com.fillsa.util.exception.ErrorCode
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

@Service
class BannerAdminService(
    private val bannerAdminRepository: BannerAdminQueryRepository,
    private val bannerRepository: BannerRepository,
) {

    @Transactional(readOnly = true)
    fun list(pageable: Pageable, isActive: Boolean?, keyword: String?): PageEnvelope<BannerResponse> {
        val exposedSeq = exposedBannerSeq()
        val page = bannerAdminRepository.search(
            isActive = isActive,
            keyword = keyword?.takeIf { it.isNotBlank() },
            pageable = withDefaultSort(pageable),
        )
        return PageEnvelope.from(page) { BannerResponse.from(it, exposedSeq) }
    }

    /** 지금 앱에 노출 중인 배너. 없으면 null. 앱 API 와 같은 조회를 쓴다. */
    @Transactional(readOnly = true)
    fun exposed(now: LocalDateTime = LocalDateTime.now()): BannerResponse? =
        bannerRepository.findActiveBanner(now)?.let { BannerResponse.from(it, it.bannerSeq) }

    @Transactional
    fun create(request: BannerSaveRequest): BannerResponse {
        validate(request)
        val link = LinkPolicy.normalize(request.linkType, request.linkUrl)
        val saved = bannerAdminRepository.save(
            Banner(
                title = request.title.trim(),
                imageUrl = request.imageUrl!!.trim(),
                linkType = link.type,
                linkUrl = link.url,
                startDateTime = request.startDateTime,
                endDateTime = request.endDateTime,
                isActive = request.isActive,
            ),
        )
        return BannerResponse.from(saved, exposedBannerSeq())
    }

    @Transactional
    fun update(bannerSeq: Long, request: BannerSaveRequest): BannerResponse {
        validate(request)
        val banner = getBanner(bannerSeq)
        val link = LinkPolicy.normalize(request.linkType, request.linkUrl)
        banner.title = request.title.trim()
        banner.imageUrl = request.imageUrl!!.trim()
        banner.linkType = link.type
        banner.linkUrl = link.url
        banner.startDateTime = request.startDateTime
        banner.endDateTime = request.endDateTime
        banner.isActive = request.isActive
        bannerAdminRepository.flush()
        return BannerResponse.from(banner, exposedBannerSeq())
    }

    @Transactional
    fun toggleActive(bannerSeq: Long, isActive: Boolean): BannerResponse {
        val banner = getBanner(bannerSeq)
        banner.isActive = isActive
        bannerAdminRepository.flush()
        return BannerResponse.from(banner, exposedBannerSeq())
    }

    @Transactional
    fun delete(bannerSeq: Long) {
        bannerAdminRepository.delete(getBanner(bannerSeq))
    }

    private fun validate(request: BannerSaveRequest) {
        val title = request.title.trim()
        if (title.isEmpty()) throw invalid("제목은 필수입니다.")
        if (title.length > MAX_TITLE_LENGTH) throw invalid("제목은 최대 ${MAX_TITLE_LENGTH}자입니다.")
        if (request.imageUrl.isNullOrBlank()) throw invalid("이미지는 필수입니다.")
        if (!request.endDateTime.isAfter(request.startDateTime)) throw invalid("노출 종료 일시는 시작 일시보다 뒤여야 합니다.")
    }

    private fun exposedBannerSeq(): Long? = bannerRepository.findActiveBanner(LocalDateTime.now())?.bannerSeq

    private fun getBanner(bannerSeq: Long): Banner =
        bannerAdminRepository.findById(bannerSeq)
            .orElseThrow { BusinessException(ErrorCode.NOT_FOUND, "존재하지 않는 bannerSeq: $bannerSeq") }

    private fun withDefaultSort(pageable: Pageable): Pageable =
        if (pageable.sort.isSorted) pageable
        else PageRequest.of(pageable.pageNumber, pageable.pageSize, Sort.by(Sort.Direction.DESC, "bannerSeq"))

    private fun invalid(message: String) = BusinessException(ErrorCode.INVALID_VALUE, message)

    companion object {
        const val MAX_TITLE_LENGTH = 50
    }
}
