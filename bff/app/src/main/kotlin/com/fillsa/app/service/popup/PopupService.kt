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
    /** targetOs 가 null(X-App-Os 미전송 구버전)이면 대상 OS 가 ALL 인 팝업만 나간다. */
    fun generalPopup(targetOs: Popup.TargetOs? = null): PopupResponse? {
        val generalPopup = popupRepository.findActiveGeneralPopup(LocalDateTime.now(), targetOs)

        return generalPopup?.let {
            PopupResponse.from(it)
        }
    }

    @Transactional(readOnly = true)
    fun versionUpdatePopup(request: VersionUpdatePopupRequest, targetOs: Popup.TargetOs? = null): PopupResponse? {
        val versionUpdatePopup =
            popupRepository.findLatestActiveVersionUpdatePopup(LocalDateTime.now(), request.currentVersion, targetOs)

        return versionUpdatePopup?.let {
            PopupResponse.from(it)
        }
    }
}