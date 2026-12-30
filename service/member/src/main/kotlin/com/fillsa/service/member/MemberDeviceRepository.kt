package com.fillsa.service.member

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface MemberDeviceRepository: JpaRepository<MemberDevice, Long> {
    fun findByMemberAndDeviceId(member: Member, deviceId: String): MemberDevice?

    fun findAllByMember(member: Member): List<MemberDevice>

    /**
     * 푸시 발송 대상 — 해당 OS · 활성 기기 · 알림 허용 · 토큰 보유 · 탈퇴하지 않은 회원.
     * 같은 토큰 중복 제거는 호출부(PushTargets)에서 한다.
     */
    @Query("""
        select d
        from MemberDevice d
            join fetch d.member m
        where d.osType = :osType
            and d.activeYn = 'Y'
            and d.pushAgreedYn = 'Y'
            and d.pushToken is not null
            and d.pushToken <> ''
            and m.withdrawalYn = 'N'
    """)
    fun findPushTargets(@Param("osType") osType: MemberDevice.OsType): List<MemberDevice>

    /** [findPushTargets] 조건 + 지정 회원만 (어드민 특정 회원 발송·테스트 발송) */
    @Query("""
        select d
        from MemberDevice d
            join fetch d.member m
        where d.osType = :osType
            and d.activeYn = 'Y'
            and d.pushAgreedYn = 'Y'
            and d.pushToken is not null
            and d.pushToken <> ''
            and m.withdrawalYn = 'N'
            and m.memberSeq in :memberSeqs
    """)
    fun findPushTargetsByMemberSeqs(
        @Param("osType") osType: MemberDevice.OsType,
        @Param("memberSeqs") memberSeqs: Collection<Long>,
    ): List<MemberDevice>

    /** [findPushTargets] 조건 + 해당 일별 명언 필사를 완료하지 않은 회원 (21시 재알림) */
    @Query("""
        select d
        from MemberDevice d
            join fetch d.member m
        where d.osType = :osType
            and d.activeYn = 'Y'
            and d.pushAgreedYn = 'Y'
            and d.pushToken is not null
            and d.pushToken <> ''
            and m.withdrawalYn = 'N'
            and not exists (
                select 1
                from MemberQuote mq
                where mq.member = m
                    and mq.dailyQuote.dailyQuoteSeq = :dailyQuoteSeq
                    and mq.completed = true
            )
    """)
    fun findPushTargetsNotCompleted(
        @Param("osType") osType: MemberDevice.OsType,
        @Param("dailyQuoteSeq") dailyQuoteSeq: Long,
    ): List<MemberDevice>
}
