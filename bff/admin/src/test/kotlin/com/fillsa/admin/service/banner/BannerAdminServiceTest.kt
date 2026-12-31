package com.fillsa.admin.service.banner

import com.fillsa.admin.fixture.AdminFixtures
import com.fillsa.service.popup.Popup
import com.fillsa.util.exception.BusinessException
import com.fillsa.util.exception.ErrorCode
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.data.domain.PageRequest
import org.springframework.test.context.ActiveProfiles
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class BannerAdminServiceTest @Autowired constructor(
    private val sut: BannerAdminService,
    private val adminFixtures: AdminFixtures,
    private val bannerAdminRepository: BannerAdminQueryRepository,
) {
    private val now = LocalDateTime.now()

    private fun request(
        title: String = "필사 캐릭터 이름 짓기 이벤트",
        imageUrl: String? = "https://cdn.fillsa.com/admin/images/a.png",
        linkType: Popup.LinkType = Popup.LinkType.EXTERNAL,
        linkUrl: String? = "https://forms.gle/abc",
        start: LocalDateTime = now.minusHours(1),
        end: LocalDateTime = now.plusDays(13),
        isActive: Boolean = true,
    ) = BannerSaveRequest(
        title = title,
        imageUrl = imageUrl,
        linkType = linkType,
        linkUrl = linkUrl,
        startDateTime = start,
        endDateTime = end,
        isActive = isActive,
    )

    @Test
    fun `등록 - 외부 링크 배너를 저장하고 노출 중으로 표시한다`() {
        val saved = sut.create(request())

        assertThat(saved.title).isEqualTo("필사 캐릭터 이름 짓기 이벤트")
        assertThat(saved.linkType).isEqualTo(Popup.LinkType.EXTERNAL)
        assertThat(saved.linkUrl).isEqualTo("https://forms.gle/abc")
        assertThat(saved.isExposed).isTrue()
    }

    @Test
    fun `등록 - NONE 이면 linkUrl 은 버린다`() {
        val saved = sut.create(request(linkType = Popup.LinkType.NONE, linkUrl = "https://forms.gle/abc"))

        assertThat(saved.linkType).isEqualTo(Popup.LinkType.NONE)
        assertThat(saved.linkUrl).isNull()
    }

    @Test
    fun `등록 실패 - 외부 링크가 https 가 아니면 400`() {
        assertThatThrownBy { sut.create(request(linkUrl = "http://forms.gle/abc")) }
            .isInstanceOf(BusinessException::class.java)
            .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVALID_VALUE)
    }

    @Test
    fun `등록 실패 - 제목이 비었거나 50자를 넘으면 400`() {
        assertThatThrownBy { sut.create(request(title = "  ")) }
            .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVALID_VALUE)
        assertThatThrownBy { sut.create(request(title = "가".repeat(51))) }
            .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVALID_VALUE)
    }

    @Test
    fun `등록 실패 - 이미지가 없거나 비었으면 400`() {
        assertThatThrownBy { sut.create(request(imageUrl = null)) }
            .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVALID_VALUE)
        assertThatThrownBy { sut.create(request(imageUrl = "  ")) }
            .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVALID_VALUE)
    }

    @Test
    fun `등록 실패 - 종료 일시가 시작 일시보다 앞서면 400`() {
        assertThatThrownBy { sut.create(request(start = now.plusDays(2), end = now.plusDays(1))) }
            .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVALID_VALUE)
    }

    @Test
    fun `노출 - 기간이 겹치면 가장 최근 등록된 배너만 노출된다`() {
        val older = adminFixtures.banner(title = "먼저 등록")
        val newer = adminFixtures.banner(title = "나중 등록")

        val exposed = sut.exposed()
        val page = sut.list(PageRequest.of(0, 10), null, null)

        assertThat(exposed!!.bannerSeq).isEqualTo(newer.bannerSeq)
        assertThat(page.content.single { it.bannerSeq == newer.bannerSeq }.isExposed).isTrue()
        assertThat(page.content.single { it.bannerSeq == older.bannerSeq }.isExposed).isFalse()
    }

    @Test
    fun `노출 - 비활성이거나 기간 밖이면 노출되지 않는다`() {
        adminFixtures.banner(title = "꺼짐", isActive = false)
        adminFixtures.banner(title = "종료", startDateTime = now.minusDays(10), endDateTime = now.minusDays(1))
        adminFixtures.banner(title = "예정", startDateTime = now.plusDays(1), endDateTime = now.plusDays(5))

        assertThat(sut.exposed()).isNull()
    }

    @Test
    fun `목록 - 기본 정렬 bannerSeq desc`() {
        val b1 = adminFixtures.banner(title = "첫번째")
        val b2 = adminFixtures.banner(title = "두번째")

        val page = sut.list(PageRequest.of(0, 10), null, null)

        assertThat(page.content.map { it.bannerSeq }).containsExactly(b2.bannerSeq, b1.bannerSeq)
    }

    @Test
    fun `수정·토글·삭제`() {
        val banner = adminFixtures.banner(title = "원래 제목")

        val updated = sut.update(banner.bannerSeq, request(title = "바뀐 제목", linkType = Popup.LinkType.NONE, linkUrl = null))
        assertThat(updated.title).isEqualTo("바뀐 제목")

        val toggled = sut.toggleActive(banner.bannerSeq, false)
        assertThat(toggled.isActive).isFalse()
        assertThat(toggled.isExposed).isFalse()

        sut.delete(banner.bannerSeq)
        assertThat(bannerAdminRepository.findById(banner.bannerSeq)).isEmpty()
    }

    @Test
    fun `없는 배너 수정은 404`() {
        assertThatThrownBy { sut.update(-1L, request()) }
            .hasFieldOrPropertyWithValue("errorCode", ErrorCode.NOT_FOUND)
    }
}
