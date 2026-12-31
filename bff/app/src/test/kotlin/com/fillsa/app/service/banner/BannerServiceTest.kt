package com.fillsa.app.service.banner

import com.fillsa.service.popup.Banner
import com.fillsa.service.popup.BannerRepository
import com.fillsa.service.popup.Popup
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class BannerServiceTest @Autowired constructor(
    private val sut: BannerService,
    private val bannerRepository: BannerRepository,
) {
    private val now = LocalDateTime.of(2027, 1, 5, 12, 0)

    private fun banner(
        title: String,
        start: LocalDateTime = now.minusDays(5),
        end: LocalDateTime = now.plusDays(8),
        isActive: Boolean = true,
    ) = bannerRepository.save(
        Banner(
            title = title,
            imageUrl = "https://cdn.fillsa.com/admin/images/a.png",
            linkType = Popup.LinkType.EXTERNAL,
            linkUrl = "https://forms.gle/abc",
            startDateTime = start,
            endDateTime = end,
            isActive = isActive,
        ),
    )

    @Test
    fun `노출 기간 안의 활성 배너를 내려준다`() {
        val saved = banner("필사 캐릭터 이름 짓기 이벤트")

        val result = sut.activeBanner(now)

        assertThat(result!!.bannerSeq).isEqualTo(saved.bannerSeq)
        assertThat(result.title).isEqualTo("필사 캐릭터 이름 짓기 이벤트")
        assertThat(result.linkType).isEqualTo(Popup.LinkType.EXTERNAL)
        assertThat(result.linkUrl).isEqualTo("https://forms.gle/abc")
    }

    @Test
    fun `기간이 겹치면 가장 최근 등록된 배너를 내려준다`() {
        banner("먼저 등록")
        val newer = banner("나중 등록")

        assertThat(sut.activeBanner(now)!!.bannerSeq).isEqualTo(newer.bannerSeq)
    }

    @Test
    fun `비활성·기간 밖 배너만 있으면 null`() {
        banner("꺼짐", isActive = false)
        banner("종료", start = now.minusDays(10), end = now.minusDays(1))
        banner("예정", start = now.plusDays(1), end = now.plusDays(3))

        assertThat(sut.activeBanner(now)).isNull()
    }

    @Test
    fun `시작·종료 시각 경계도 노출에 포함한다`() {
        banner("경계", start = now, end = now)

        assertThat(sut.activeBanner(now)).isNotNull()
    }
}
