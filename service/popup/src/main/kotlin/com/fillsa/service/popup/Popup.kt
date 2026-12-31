package com.fillsa.service.popup

import jakarta.persistence.*
import com.fillsa.util.entity.BaseEntity
import java.time.LocalDateTime

@Entity
@Table(name = "popups")
class Popup(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val popupSeq: Long = 0L,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    var popupType: PopupType,

    @Column(nullable = false, length = 200)
    var title: String,

    @Column(nullable = false, columnDefinition = "TEXT")
    var content: String,

    @Column(nullable = true, length = 500)
    var imageUrl: String?,

    @Column(nullable = false)
    var startDateTime: LocalDateTime,

    @Column(nullable = false)
    var endDateTime: LocalDateTime,

    @Column(nullable = false)
    var isActive: Boolean = true,

    @Column(length = 20)
    var targetVersion: String? = null,

    /** 노출 대상 OS. ALL 이면 모두. 앱이 `X-App-Os` 를 보내지 않으면 ALL 팝업만 받는다. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    var targetOs: TargetOs = TargetOs.ALL,

    /** 팝업 이미지 탭 시 이동 종류. NONE 이면 이동하지 않는다. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    var linkType: LinkType = LinkType.NONE,

    /** 이동 주소 — DEEPLINK 는 앱 딥링크 URI, EXTERNAL 은 https URL. NONE 이면 null. */
    @Column(length = 500)
    var linkUrl: String? = null,
) : BaseEntity() {
    /** 팝업 탭 시 이동 방식. 앱은 DEEPLINK 를 앱 내 라우터로, EXTERNAL 을 외부 브라우저로 연다. */
    enum class LinkType {
        NONE,
        DEEPLINK,
        EXTERNAL,
    }

    enum class TargetOs {
        ALL,
        IOS,
        ANDROID,
    }

    enum class PopupType() {
        NOTICE,
        VERSION_UPDATE,
        EVENT
    }
}