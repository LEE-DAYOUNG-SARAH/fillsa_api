package com.fillsa.service.appversion

import jakarta.persistence.*
import com.fillsa.util.entity.BaseEntity

@Entity
@Table(name = "app_versions")
class AppVersion(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val appVersionSeq: Long = 0L,

    /** 이 행이 적용되는 앱 OS. 앱은 `X-App-Os` 헤더로 보낸다. OS 당 1행(UNIQUE). */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10, unique = true)
    val osType: OsType,

    @Column(nullable = false)
    var minVersion: String,

    @Column(nullable = false)
    var nowVersion: String
): BaseEntity() {
    fun modify(minVersion: String?, nowVersion: String?) {
        minVersion?.takeIf { it.isNotBlank() }?.let { this.minVersion = it }
        nowVersion?.takeIf { it.isNotBlank() }?.let { this.nowVersion = it }
    }

    enum class OsType {
        IOS,
        ANDROID,
    }
}
