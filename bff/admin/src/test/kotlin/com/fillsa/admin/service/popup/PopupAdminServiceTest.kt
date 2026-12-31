package com.fillsa.admin.service.popup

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
class PopupAdminServiceTest @Autowired constructor(
    private val sut: PopupAdminService,
    private val adminFixtures: AdminFixtures,
    private val popupAdminRepository: PopupAdminQueryRepository,
) {

    @Test
    fun `목록 - 기본 정렬 popupSeq desc`() {
        val p1 = adminFixtures.popup(title = "첫번째 팝업")
        val p2 = adminFixtures.popup(title = "두번째 팝업")

        val page = sut.list(PageRequest.of(0, 10), null, null, null)

        assertThat(page.content).hasSize(2)
        // 기본 정렬 popupSeq desc → 나중에 저장한 p2 가 먼저
        assertThat(page.content[0].popupSeq).isEqualTo(p2.popupSeq)
        assertThat(page.content[1].popupSeq).isEqualTo(p1.popupSeq)
        assertThat(page.page.totalElements).isEqualTo(2)
    }

    @Test
    fun `목록 - popupType 필터`() {
        adminFixtures.popup(title = "공지형", popupType = Popup.PopupType.NOTICE)
        adminFixtures.popup(title = "이벤트형", popupType = Popup.PopupType.EVENT)

        val page = sut.list(PageRequest.of(0, 10), Popup.PopupType.EVENT, null, null)

        assertThat(page.content).hasSize(1)
        assertThat(page.content[0].popupType).isEqualTo(Popup.PopupType.EVENT)
    }

    @Test
    fun `목록 - isActive 필터`() {
        adminFixtures.popup(title = "활성", isActive = true)
        adminFixtures.popup(title = "비활성", isActive = false)

        val page = sut.list(PageRequest.of(0, 10), null, true, null)

        assertThat(page.content).hasSize(1)
        assertThat(page.content[0].isActive).isTrue()
    }

    @Test
    fun `목록 - keyword 는 제목 부분일치 검색`() {
        adminFixtures.popup(title = "긴급 팝업")
        adminFixtures.popup(title = "일반 팝업")

        val page = sut.list(PageRequest.of(0, 10), null, null, "긴급")

        assertThat(page.content).hasSize(1)
        assertThat(page.content[0].title).isEqualTo("긴급 팝업")
    }

    @Test
    fun `목록 - 페이징`() {
        adminFixtures.popup(title = "팝업1")
        adminFixtures.popup(title = "팝업2")
        adminFixtures.popup(title = "팝업3")

        val page = sut.list(PageRequest.of(0, 2), null, null, null)

        assertThat(page.content).hasSize(2)
        assertThat(page.page.totalElements).isEqualTo(3)
        assertThat(page.page.totalPages).isEqualTo(2)
    }

    @Test
    fun `등록 - 팝업을 생성한다`() {
        val result = sut.create(
            PopupSaveRequest(
                popupType = Popup.PopupType.NOTICE,
                title = "새 팝업",
                content = "내용",
                imageUrl = null,
                startDateTime = LocalDateTime.of(2026, 6, 1, 0, 0),
                endDateTime = LocalDateTime.of(2026, 6, 10, 0, 0),
                isActive = true,
                targetVersion = null,
            ),
        )

        assertThat(result.popupSeq).isPositive()
        assertThat(result.title).isEqualTo("새 팝업")
        assertThat(result.popupType).isEqualTo(Popup.PopupType.NOTICE)
    }

    @Test
    fun `수정 - 팝업 정보를 변경한다`() {
        val popup = adminFixtures.popup(title = "원래 제목")

        val result = sut.update(
            popup.popupSeq,
            PopupSaveRequest(
                popupType = Popup.PopupType.EVENT,
                title = "변경된 제목",
                content = "변경된 내용",
                imageUrl = "https://example.com/image.png",
                startDateTime = LocalDateTime.of(2026, 7, 1, 0, 0),
                endDateTime = LocalDateTime.of(2026, 7, 10, 0, 0),
                isActive = false,
                targetVersion = "2.0.0",
                targetOs = Popup.TargetOs.ANDROID,
            ),
        )

        assertThat(result.targetOs).isEqualTo(Popup.TargetOs.ANDROID)
        assertThat(result.title).isEqualTo("변경된 제목")
        assertThat(result.popupType).isEqualTo(Popup.PopupType.EVENT)
        assertThat(result.isActive).isFalse()
        assertThat(result.targetVersion).isEqualTo("2.0.0")
    }

    @Test
    fun `수정 - 존재하지 않으면 404(NOT_FOUND)`() {
        assertThatThrownBy {
            sut.update(
                999_999L,
                PopupSaveRequest(
                    popupType = Popup.PopupType.NOTICE,
                    title = "제목",
                    content = "내용",
                    startDateTime = LocalDateTime.now(),
                    endDateTime = LocalDateTime.now().plusDays(1),
                    isActive = true,
                ),
            )
        }
            .isInstanceOf(BusinessException::class.java)
            .hasFieldOrPropertyWithValue("errorCode", ErrorCode.NOT_FOUND)
    }

    @Test
    fun `삭제 - 팝업을 삭제한다`() {
        val popup = adminFixtures.popup()

        sut.delete(popup.popupSeq)

        assertThat(popupAdminRepository.existsById(popup.popupSeq)).isFalse()
    }

    @Test
    fun `삭제 - 존재하지 않으면 404(NOT_FOUND)`() {
        assertThatThrownBy { sut.delete(999_999L) }
            .isInstanceOf(BusinessException::class.java)
            .hasFieldOrPropertyWithValue("errorCode", ErrorCode.NOT_FOUND)
    }

    @Test
    fun `토글 - 활성에서 비활성으로 변경한다`() {
        val popup = adminFixtures.popup(isActive = true)

        val result = sut.toggleActive(popup.popupSeq, false)

        assertThat(result.isActive).isFalse()
    }

    @Test
    fun `토글 - 비활성에서 활성으로 변경한다`() {
        val popup = adminFixtures.popup(isActive = false)

        val result = sut.toggleActive(popup.popupSeq, true)

        assertThat(result.isActive).isTrue()
    }

    @Test
    fun `토글 - 존재하지 않으면 404(NOT_FOUND)`() {
        assertThatThrownBy { sut.toggleActive(999_999L, true) }
            .isInstanceOf(BusinessException::class.java)
            .hasFieldOrPropertyWithValue("errorCode", ErrorCode.NOT_FOUND)
    }

    // ----- 탭 이동 링크 -----

    private fun saveRequest(
        popupType: Popup.PopupType = Popup.PopupType.EVENT,
        linkType: Popup.LinkType = Popup.LinkType.NONE,
        linkUrl: String? = null,
    ) = PopupSaveRequest(
        popupType = popupType,
        title = "링크 팝업",
        content = "내용",
        startDateTime = LocalDateTime.of(2026, 6, 1, 0, 0),
        endDateTime = LocalDateTime.of(2026, 6, 10, 0, 0),
        isActive = true,
        linkType = linkType,
        linkUrl = linkUrl,
    )

    @Test
    fun `링크 - 생략하면 NONE, linkUrl null`() {
        val created = sut.create(saveRequest())

        assertThat(created.linkType).isEqualTo(Popup.LinkType.NONE)
        assertThat(created.linkUrl).isNull()
    }

    @Test
    fun `링크 - NONE 인데 linkUrl 이 와도 null 로 저장`() {
        val created = sut.create(saveRequest(linkType = Popup.LinkType.NONE, linkUrl = "https://fillsa.com"))

        assertThat(created.linkUrl).isNull()
        assertThat(popupAdminRepository.findById(created.popupSeq).get().linkUrl).isNull()
    }

    @Test
    fun `링크 - DEEPLINK 는 앱 스킴 URI 로 저장 (앞뒤 공백 제거)`() {
        val created = sut.create(saveRequest(linkType = Popup.LinkType.DEEPLINK, linkUrl = "  fillsa://calendar?date=2026-12-24  "))

        assertThat(created.linkType).isEqualTo(Popup.LinkType.DEEPLINK)
        assertThat(created.linkUrl).isEqualTo("fillsa://calendar?date=2026-12-24")
    }

    @Test
    fun `링크 - EXTERNAL 은 https URL 로 저장`() {
        val created = sut.create(saveRequest(linkType = Popup.LinkType.EXTERNAL, linkUrl = "https://fillsa.com/event?id=1"))

        assertThat(created.linkType).isEqualTo(Popup.LinkType.EXTERNAL)
        assertThat(created.linkUrl).isEqualTo("https://fillsa.com/event?id=1")
    }

    @Test
    fun `링크 - 수정으로 링크를 바꾸고 NONE 으로 되돌릴 수 있다`() {
        val created = sut.create(saveRequest(linkType = Popup.LinkType.EXTERNAL, linkUrl = "https://fillsa.com"))

        val changed = sut.update(created.popupSeq, saveRequest(linkType = Popup.LinkType.DEEPLINK, linkUrl = "fillsa://home"))
        assertThat(changed.linkType).isEqualTo(Popup.LinkType.DEEPLINK)
        assertThat(changed.linkUrl).isEqualTo("fillsa://home")

        val cleared = sut.update(created.popupSeq, saveRequest(linkType = Popup.LinkType.NONE))
        assertThat(cleared.linkType).isEqualTo(Popup.LinkType.NONE)
        assertThat(cleared.linkUrl).isNull()
    }

    @Test
    fun `링크 - 잘못된 입력은 400(INVALID_VALUE)`() {
        val invalidCases = listOf(
            saveRequest(linkType = Popup.LinkType.EXTERNAL, linkUrl = null),                     // URL 누락
            saveRequest(linkType = Popup.LinkType.EXTERNAL, linkUrl = "   "),                    // 공백
            saveRequest(linkType = Popup.LinkType.EXTERNAL, linkUrl = "http://fillsa.com"),      // https 아님
            saveRequest(linkType = Popup.LinkType.EXTERNAL, linkUrl = "javascript:alert(1)"),
            saveRequest(linkType = Popup.LinkType.EXTERNAL, linkUrl = "https://"),               // 호스트 없음
            saveRequest(linkType = Popup.LinkType.DEEPLINK, linkUrl = "https://fillsa.com"),     // 웹 스킴은 딥링크 아님
            saveRequest(linkType = Popup.LinkType.DEEPLINK, linkUrl = "javascript://x"),
            saveRequest(linkType = Popup.LinkType.DEEPLINK, linkUrl = "calendar"),               // 스킴 없음
            saveRequest(linkType = Popup.LinkType.EXTERNAL, linkUrl = "https://fillsa.com/" + "a".repeat(500)), // 500자 초과
            saveRequest(popupType = Popup.PopupType.VERSION_UPDATE, linkType = Popup.LinkType.DEEPLINK, linkUrl = "fillsa://home"),
        )

        invalidCases.forEach { request ->
            assertThatThrownBy { sut.create(request) }
                .`as`("linkType=${request.linkType}, linkUrl=${request.linkUrl}, popupType=${request.popupType}")
                .isInstanceOf(BusinessException::class.java)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVALID_VALUE)
        }
    }

    @Test
    fun `링크 - VERSION_UPDATE 라도 NONE 이면 저장된다`() {
        val created = sut.create(saveRequest(popupType = Popup.PopupType.VERSION_UPDATE, linkType = Popup.LinkType.NONE))

        assertThat(created.linkType).isEqualTo(Popup.LinkType.NONE)
    }
}
