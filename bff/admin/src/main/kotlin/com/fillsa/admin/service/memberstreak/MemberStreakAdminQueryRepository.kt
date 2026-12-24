package com.fillsa.admin.service.memberstreak

import com.fillsa.service.member.MemberStreak
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.LocalDate

interface MemberStreakAdminQueryRepository : JpaRepository<MemberStreak, Long> {

    /**
     * 어드민 연속 필사 랭킹. keyword 는 회원 닉네임 부분일치(대소문자 무시). null 이면 무시된다.
     */
    @Query(
        value = """
        select ms
        from MemberStreak ms
            join fetch ms.member m
        where (:keyword is null or lower(m.nickname) like lower(concat('%', :keyword, '%')))
        """,
        countQuery = """
        select count(ms)
        from MemberStreak ms
            join ms.member m
        where (:keyword is null or lower(m.nickname) like lower(concat('%', :keyword, '%')))
        """,
    )
    fun search(@Param("keyword") keyword: String?, pageable: Pageable): Page<MemberStreak>

    /**
     * 기본 정렬(현재 연속 내림차순)용 목록. 화면에 표시하는 값과 같은 "보정된 currentStreak"
     * (lastWrittenDate 가 today/yesterday 가 아니면 0) 으로 정렬한다 — DB 원본 currentStreak 는
     * 연속이 끊겨도 다음 필사 전까지 옛 값이 남아 있어, 원본으로 정렬하면 화면상 0 인 회원이 위로 올라온다.
     * 동률이면 마지막 작성일 최신순, 그다음 memberSeq 내림차순(페이지 간 순서 고정).
     */
    @Query(
        value = """
        select ms
        from MemberStreak ms
            join fetch ms.member m
        where (:keyword is null or lower(m.nickname) like lower(concat('%', :keyword, '%')))
        order by
            (case when ms.lastWrittenDate = :today or ms.lastWrittenDate = :yesterday then ms.currentStreak else 0 end) desc,
            ms.lastWrittenDate desc,
            m.memberSeq desc
        """,
        countQuery = """
        select count(ms)
        from MemberStreak ms
            join ms.member m
        where (:keyword is null or lower(m.nickname) like lower(concat('%', :keyword, '%')))
        """,
    )
    fun searchOrderByCurrentStreak(
        @Param("keyword") keyword: String?,
        @Param("today") today: LocalDate,
        @Param("yesterday") yesterday: LocalDate,
        pageable: Pageable,
    ): Page<MemberStreak>

    @Query("select coalesce(max(ms.maxStreak), 0) from MemberStreak ms")
    fun findMaxStreak(): Int

    /**
     * 조회 시점(today) 기준 보정된 currentStreak(lastWrittenDate 가 today/yesterday 가 아니면 0)의 평균.
     */
    @Query(
        """
        select coalesce(
            avg(case when ms.lastWrittenDate = :today or ms.lastWrittenDate = :yesterday then ms.currentStreak else 0 end),
            0.0
        )
        from MemberStreak ms
        """,
    )
    fun findAvgCurrentStreak(@Param("today") today: LocalDate, @Param("yesterday") yesterday: LocalDate): Double

    fun countByLastWrittenDate(lastWrittenDate: LocalDate): Long

    /**
     * 조회 시점 기준 보정된 currentStreak 이 30일 이상 유지되는 회원 수.
     */
    @Query(
        """
        select count(ms)
        from MemberStreak ms
        where (case when ms.lastWrittenDate = :today or ms.lastWrittenDate = :yesterday then ms.currentStreak else 0 end) >= 30
        """,
    )
    fun countOver30(@Param("today") today: LocalDate, @Param("yesterday") yesterday: LocalDate): Long
}
