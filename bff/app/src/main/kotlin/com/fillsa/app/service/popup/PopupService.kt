package com.fillsa.app.service.popup

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import com.fillsa.app.api.popup.PopupResponse
import com.fillsa.app.api.popup.VersionUpdatePopupRequest
import com.fillsa.service.popup.Popup
import com.fillsa.service.popup.PopupRepository
import java.time.LocalDateTime

@Service
class PopupService(
    private val popupRepository: PopupRepository
) {
    @Transactional(readOnly = true)
    /** 대상 OS 가 targetOs 이거나 ALL 인 팝업만 나간다. */
    fun generalPopup(targetOs: Popup.TargetOs): PopupResponse? {
        val generalPopup = popupRepository.findActiveGeneralPopup(LocalDateTime.now(), targetOs)

        return generalPopup?.let {
            PopupResponse.from(it)
        }
    }

    @Transactional(readOnly = true)
    fun versionUpdatePopup(request: VersionUpdatePopupRequest, targetOs: Popup.TargetOs): PopupResponse? {
        val versionUpdatePopup =
            popupRepository.findLatestActiveVersionUpdatePopup(LocalDateTime.now(), request.currentVersion, targetOs)

        return versionUpdatePopup?.let {
            PopupResponse.from(it)
        }
    }
}