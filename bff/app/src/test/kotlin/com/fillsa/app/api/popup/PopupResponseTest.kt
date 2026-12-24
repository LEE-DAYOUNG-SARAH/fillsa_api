package com.fillsa.app.api.popup

import com.fasterxml.jackson.databind.ObjectMapper
import com.fillsa.service.popup.Popup
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.LocalDateTime

class PopupResponseTest {

    private fun popup(linkType: Popup.LinkType = Popup.LinkType.NONE, linkUrl: String? = null) = Popup(
        popupSeq = 1L,
        popupType = Popup.PopupType.EVENT,
        title = "제목",
        content = "내용",
        imageUrl = "https://img",
        startDateTime = LocalDateTime.now(),
        endDateTime = LocalDateTime.now().plusDays(1),
        linkType = linkType,
        linkUrl = linkUrl,
    )

    @Test
    fun `기존 필드는 그대로 두고 linkType·linkUrl 만 추가된다 (앱 응답 하위호환)`() {
        val json = ObjectMapper().readTree(
            ObjectMapper().writeValueAsString(PopupResponse.from(popup(Popup.LinkType.EXTERNAL, "https://fillsa.com"))),
        )

        assertThat(json.fieldNames().asSequence().toSet())
            .containsExactlyInAnyOrder("popupSeq", "popupType", "title", "content", "imageUrl", "linkType", "linkUrl")
        assertThat(json["popupType"].asText()).isEqualTo("EVENT")
        assertThat(json["linkType"].asText()).isEqualTo("EXTERNAL")
        assertThat(json["linkUrl"].asText()).isEqualTo("https://fillsa.com")
    }

    @Test
    fun `링크 없는 팝업은 NONE 과 null`() {
        val response = PopupResponse.from(popup())

        assertThat(response.linkType).isEqualTo(Popup.LinkType.NONE)
        assertThat(response.linkUrl).isNull()
    }
}
