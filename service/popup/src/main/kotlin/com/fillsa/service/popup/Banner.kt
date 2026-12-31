package com.fillsa.service.popup

import com.fillsa.util.entity.BaseEntity
import jakarta.persistence.*
import java.time.LocalDateTime

/**
 * 앱 홈 상단 배너. 앱에는 노출 기간 안의 활성 배너 중 가장 최근 등록된 1건만 나간다(팝업과 같은 규칙).
 *
 * 팝업과 같은 "사용자 안내물" 도메인이라 popup 모듈에 두고, 이동 링크 종류는 [Popup.LinkType] 을 그대로 쓴다.
 * 노출 기간은 한국 시간(Asia/Seoul) 기준이다.
 */
@Entity
@Table(name = "banners")
class Banner(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val bannerSeq: Long = 0L,

    @Column(nullable = false, length = 50)
    var title: String,

    @Column(nullable = false, length = 500)
    var imageUrl: String,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    var linkType: Popup.LinkType = Popup.LinkType.NONE,

    @Column(length = 500)
    var linkUrl: String? = null,

    @Column(nullable = false)
    var startDateTime: LocalDateTime,

    @Column(nullable = false)
    var endDateTime: LocalDateTime,

    @Column(nullable = false)
    var isActive: Boolean = true,
) : BaseEntity()
