package com.fillsa.app.service.popup

import com.fillsa.app.api.popup.VersionUpdatePopupRequest
import com.fillsa.service.popup.Popup
import com.fillsa.service.popup.PopupRepository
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
class PopupServiceTest @Autowired constructor(
    private val sut: PopupService,
    private val popupRepository: PopupRepository,
) {
    private fun popup(
        title: String,
        targetOs: Popup.TargetOs,
        popupType: Popup.PopupType = Popup.PopupType.EVENT,
        targetVersion: String? = null,
    ) = popupRepository.save(
        Popup(
            popupType = popupType,
            title = title,
            content = "내용",
            imageUrl = null,
            startDateTime = LocalDateTime.now().minusDays(1),
            endDateTime = LocalDateTime.now().plusDays(1),
            targetVersion = targetVersion,
            targetOs = targetOs,
        ),
    )

    @Test
    fun `일반 팝업 - 대상 OS 가 같거나 ALL 인 팝업만 나간다`() {
        popup("전체", Popup.TargetOs.ALL)
        popup("iOS 전용", Popup.TargetOs.IOS)

        assertThat(sut.generalPopup(Popup.TargetOs.IOS)!!.title).isEqualTo("iOS 전용")
        assertThat(sut.generalPopup(Popup.TargetOs.ANDROID)!!.title).isEqualTo("전체")
    }

    @Test
    fun `일반 팝업 - 다른 OS 전용 팝업만 있으면 나가지 않는다`() {
        popup("Android 전용", Popup.TargetOs.ANDROID)

        assertThat(sut.generalPopup(Popup.TargetOs.IOS)).isNull()
    }

    @Test
    fun `버전 업데이트 팝업 - 다른 OS 대상이면 나가지 않는다`() {
        popup("Android 업데이트", Popup.TargetOs.ANDROID, Popup.PopupType.VERSION_UPDATE, targetVersion = "1.0.39")

        val request = VersionUpdatePopupRequest(currentVersion = "1.0.39")
        assertThat(sut.versionUpdatePopup(request, Popup.TargetOs.IOS)).isNull()
        assertThat(sut.versionUpdatePopup(request, Popup.TargetOs.ANDROID)!!.title).isEqualTo("Android 업데이트")
    }
}
