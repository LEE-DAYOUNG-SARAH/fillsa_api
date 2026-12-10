package com.fillsa.admin.service.member

import com.fillsa.service.member.Member
import com.fillsa.service.member.MemberDevice
import java.time.LocalDateTime

data class MemberListItem(
    val memberSeq: Long,
    val nickname: String?,
    val profileImageUrl: String?,
    val oauthProvider: Member.OAuthProvider,
    val adminYn: String,
    val withdrawalYn: String,
    val currentStreak: Int,
    val createdAt: LocalDateTime,
    /** 최근 사용 기기(updatedAt 최신)의 OS. 등록 기기가 없으면 null */
    val osType: MemberDevice.OsType?,
) {
    companion object {
        fun from(member: Member, currentStreak: Int, osType: MemberDevice.OsType?) = MemberListItem(
            memberSeq = member.memberSeq,
            nickname = member.nickname,
            profileImageUrl = member.profileImageUrl,
            oauthProvider = member.oauthProvider,
            adminYn = member.adminYn,
            withdrawalYn = member.withdrawalYn,
            currentStreak = currentStreak,
            createdAt = member.createdAt,
            osType = osType,
        )
    }
}

/**
 * 회원별 "최근 사용 기기 OS" 판정용 JPQL 생성자 프로젝션 (member_devices).
 * 회원 목록·대시보드가 같은 기준을 쓰도록 판정은 [latestOsTypeByMember] 한 곳에서 한다.
 */
data class MemberDeviceOsRow(
    val memberSeq: Long,
    val osType: MemberDevice.OsType?,
    val updatedAt: LocalDateTime,
    val memberDeviceSeq: Long,
)

/** 회원별 최근 사용 기기(updatedAt 최신, 동률이면 memberDeviceSeq 큰 쪽)의 OS. OS 가 null 인 기기는 무시한다. */
fun List<MemberDeviceOsRow>.latestOsTypeByMember(): Map<Long, MemberDevice.OsType> =
    filter { it.osType != null }
        .groupBy { it.memberSeq }
        .mapValues { (_, rows) ->
            rows.maxWith(compareBy<MemberDeviceOsRow>({ it.updatedAt }, { it.memberDeviceSeq })).osType!!
        }

data class MemberDeviceResponse(
    val memberDeviceSeq: Long,
    val deviceModel: String?,
    val osType: MemberDevice.OsType,
    val osVersion: String?,
    val appVersion: String?,
    val activeYn: String,
    val updatedAt: LocalDateTime,
) {
    companion object {
        fun from(device: MemberDevice) = MemberDeviceResponse(
            memberDeviceSeq = device.memberDeviceSeq,
            deviceModel = device.deviceModel,
            osType = device.osType,
            osVersion = device.osVersion,
            appVersion = device.appVersion,
            activeYn = device.activeYn,
            updatedAt = device.updatedAt,
        )
    }
}

data class MemberDetailResponse(
    val memberSeq: Long,
    val nickname: String?,
    val profileImageUrl: String?,
    val oauthProvider: Member.OAuthProvider,
    val adminYn: String,
    val withdrawalYn: String,
    val currentStreak: Int,
    val createdAt: LocalDateTime,
    val oauthId: String,
    val withdrawalAt: LocalDateTime?,
    /** 최근 사용 기기 OS (목록과 같은 기준). 등록 기기가 없으면 null */
    val osType: MemberDevice.OsType?,
    val maxStreak: Int,
    val totalCompletedCount: Int,
    val devices: List<MemberDeviceResponse>,
) {
    companion object {
        fun from(
            member: Member,
            currentStreak: Int,
            maxStreak: Int,
            totalCompletedCount: Int,
            devices: List<MemberDeviceResponse>,
            osType: MemberDevice.OsType?,
        ) = MemberDetailResponse(
            memberSeq = member.memberSeq,
            nickname = member.nickname,
            profileImageUrl = member.profileImageUrl,
            oauthProvider = member.oauthProvider,
            adminYn = member.adminYn,
            withdrawalYn = member.withdrawalYn,
            currentStreak = currentStreak,
            createdAt = member.createdAt,
            oauthId = member.oauthId,
            withdrawalAt = member.withdrawalAt,
            osType = osType,
            maxStreak = maxStreak,
            totalCompletedCount = totalCompletedCount,
            devices = devices,
        )
    }
}

data class MemberSummaryResponse(
    val totalCount: Long,
    val activeCount: Long,
    val withdrawnCount: Long,
    val adminCount: Long,
    /** 탈퇴 제외 회원 중 최근 사용 기기가 iOS 인 회원 수 (대시보드와 같은 기준) */
    val iosCount: Long,
    /** 탈퇴 제외 회원 중 최근 사용 기기가 Android 인 회원 수 */
    val androidCount: Long,
)

/** 팀원(관리자) 표시 지정/해제 요청. adminYn 은 YnFlag("Y"/"N"). */
data class MemberAdminRoleRequest(
    val adminYn: String,
)
