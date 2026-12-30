package com.fillsa.service.push

import com.fillsa.service.member.MemberDevice

/** 발송 단위 — 토큰 1개. 같은 토큰에 여러 기기 행이 있으면 가장 최근 갱신된 행을 대표로 쓴다. */
data class PushTarget(
    val token: String,
    val memberSeq: Long,
    val memberDeviceSeq: Long,
)

object PushTargets {
    fun distinctByToken(devices: List<MemberDevice>): List<PushTarget> =
        devices
            .filter { !it.pushToken.isNullOrBlank() }
            .groupBy { it.pushToken!! }
            .map { (token, sameTokenDevices) ->
                val representative = sameTokenDevices.maxWith(
                    compareBy<MemberDevice> { it.updatedAt }.thenBy { it.memberDeviceSeq },
                )
                PushTarget(
                    token = token,
                    memberSeq = representative.member.memberSeq,
                    memberDeviceSeq = representative.memberDeviceSeq,
                )
            }
}
