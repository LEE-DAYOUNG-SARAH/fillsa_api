package com.fillsa.admin.service.member

import com.fillsa.service.member.Member
import com.fillsa.service.member.MemberDevice
import com.fillsa.service.member.MemberQuote
import com.fillsa.service.member.MemberStreak
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface MemberAdminQueryRepository : JpaRepository<Member, Long> {

    /**
     * 어드민 회원 목록. keyword 는 닉네임·OAuth ID 부분일치, oauthProvider/withdrawalYn 은 정확일치.
     * osType 은 최근 사용 기기(updatedAt 최신, 동률이면 seq 큰 쪽 — latestOsTypeByMember 와 같은 기준)의 OS 와 일치하는 회원. 기기가 없는 회원은 제외된다.
     * 모든 조건이 null 이면 무시된다.
     */
    @Query(
        """
        select m
        from Member m
        where (:keyword is null
                or lower(m.nickname) like lower(concat('%', :keyword, '%'))
                or lower(m.oauthId) like lower(concat('%', :keyword, '%')))
            and (:oauthProvider is null or m.oauthProvider = :oauthProvider)
            and (:withdrawalYn is null or m.withdrawalYn = :withdrawalYn)
            and (:osType is null or exists (
                select d.memberDeviceSeq
                from MemberDevice d
                where d.member = m
                    and d.osType = :osType
                    and not exists (
                        select d2.memberDeviceSeq
                        from MemberDevice d2
                        where d2.member = m
                            and d2.osType is not null
                            and (d2.updatedAt > d.updatedAt
                                or (d2.updatedAt = d.updatedAt and d2.memberDeviceSeq > d.memberDeviceSeq))
                    )
            ))
        """,
    )
    fun search(
        @Param("keyword") keyword: String?,
        @Param("oauthProvider") oauthProvider: Member.OAuthProvider?,
        @Param("withdrawalYn") withdrawalYn: String?,
        @Param("osType") osType: MemberDevice.OsType?,
        pageable: Pageable,
    ): Page<Member>

    /** 통계 카드(전체/활성/탈퇴)용. */
    fun countByWithdrawalYn(withdrawalYn: String): Long

    /** 통계 카드(팀원 수)용. */
    fun countByAdminYn(adminYn: String): Long
}

/**
 * 회원 목록·상세의 연속 필사 조회용 (member_streaks).
 * 이름은 memberstreak 패키지의 MemberStreakAdminQueryRepository 와의 Spring 빈 이름 충돌을 피하기 위해
 * 별도로 부여되었다 (동일 simple name 의 리포지토리가 다른 패키지에 존재하면 @EnableJpaRepositories 스캔 시
 * BeanDefinitionOverrideException 발생).
 */
interface MemberStreakLookupRepository : JpaRepository<MemberStreak, Long> {
    fun findByMember(member: Member): MemberStreak?

    fun findAllByMember_MemberSeqIn(memberSeqs: List<Long>): List<MemberStreak>
}

/**
 * 회원 상세의 누적 필사 완료 건수 조회용 (member_quotes).
 * 이름은 memberquote 패키지의 MemberQuoteAdminQueryRepository 와의 Spring 빈 이름 충돌을 피하기 위해
 * 별도로 부여되었다 (동일 simple name 의 리포지토리가 다른 패키지에 존재하면 @EnableJpaRepositories 스캔 시
 * BeanDefinitionOverrideException 발생).
 */
interface MemberQuoteCompletionRepository : JpaRepository<MemberQuote, Long> {
    fun countByMemberAndCompleted(member: Member, completed: Boolean): Long
}

/** 회원 상세의 등록 디바이스 목록 조회용 (member_devices). */
interface MemberDeviceAdminQueryRepository : JpaRepository<MemberDevice, Long> {
    fun findAllByMemberOrderByUpdatedAtDesc(member: Member): List<MemberDevice>

    /** 회원 목록의 OS 표시용 — 해당 회원들의 기기 OS·갱신 시각 (판정은 latestOsTypeByMember). */
    @Query(
        """
        select new com.fillsa.admin.service.member.MemberDeviceOsRow(d.member.memberSeq, d.osType, d.updatedAt, d.memberDeviceSeq)
        from MemberDevice d
        where d.member.memberSeq in :memberSeqs
        """,
    )
    fun findOsRowsByMemberSeqIn(@Param("memberSeqs") memberSeqs: List<Long>): List<MemberDeviceOsRow>

    /** 회원 통계 카드(iOS/AOS 회원 수)용 — 탈퇴하지 않은 회원의 기기 OS (판정은 latestOsTypeByMember). */
    @Query(
        """
        select new com.fillsa.admin.service.member.MemberDeviceOsRow(m.memberSeq, d.osType, d.updatedAt, d.memberDeviceSeq)
        from MemberDevice d
            join d.member m
        where m.withdrawalYn = 'N'
        """,
    )
    fun findActiveMemberOsRows(): List<MemberDeviceOsRow>
}
