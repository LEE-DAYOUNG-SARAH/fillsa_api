package com.fillsa.admin.service.member

import com.fillsa.admin.fixture.AdminFixtures
import com.fillsa.service.member.Member
import com.fillsa.service.member.MemberDevice
import com.fillsa.util.exception.BusinessException
import com.fillsa.util.exception.ErrorCode
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.data.domain.PageRequest
import org.springframework.test.context.ActiveProfiles
import org.springframework.transaction.annotation.Transactional
import jakarta.persistence.EntityManager
import java.time.LocalDate
import java.time.LocalDateTime

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class MemberAdminServiceTest @Autowired constructor(
    private val sut: MemberAdminService,
    private val adminFixtures: AdminFixtures,
    private val entityManager: EntityManager,
) {

    @Test
    fun `목록 - 기본 정렬 가입일(createdAt) desc`() {
        val m1 = adminFixtures.member(nickname = "첫번째회원")
        val m2 = adminFixtures.member(nickname = "두번째회원")

        val page = sut.list(PageRequest.of(0, 10), null, null, null)

        assertThat(page.content).hasSize(2)
        // 기본 정렬 createdAt desc → 나중에 저장한 m2 가 먼저
        assertThat(page.content[0].memberSeq).isEqualTo(m2.memberSeq)
        assertThat(page.content[1].memberSeq).isEqualTo(m1.memberSeq)
        assertThat(page.page.totalElements).isEqualTo(2)
    }

    @Test
    fun `목록 - keyword 는 닉네임·OAuth ID 부분일치 검색`() {
        adminFixtures.member(nickname = "행복한회원", oauthId = "kakao-111")
        adminFixtures.member(nickname = "슬픈회원", oauthId = "kakao-222")

        val byNickname = sut.list(PageRequest.of(0, 10), "행복", null, null)
        assertThat(byNickname.content).hasSize(1)
        assertThat(byNickname.content[0].nickname).isEqualTo("행복한회원")

        val byOauthId = sut.list(PageRequest.of(0, 10), "222", null, null)
        assertThat(byOauthId.content).hasSize(1)
        assertThat(byOauthId.content[0].nickname).isEqualTo("슬픈회원")
    }

    @Test
    fun `목록 - oauthProvider 필터`() {
        adminFixtures.member(nickname = "카카오회원", oauthProvider = Member.OAuthProvider.KAKAO)
        adminFixtures.member(nickname = "구글회원", oauthProvider = Member.OAuthProvider.GOOGLE)

        val page = sut.list(PageRequest.of(0, 10), null, Member.OAuthProvider.GOOGLE, null)
        assertThat(page.content).hasSize(1)
        assertThat(page.content[0].nickname).isEqualTo("구글회원")
    }

    @Test
    fun `목록 - oauthProvider APPLE 필터`() {
        adminFixtures.member(nickname = "애플회원", oauthProvider = Member.OAuthProvider.APPLE)
        adminFixtures.member(nickname = "카카오회원", oauthProvider = Member.OAuthProvider.KAKAO)

        val page = sut.list(PageRequest.of(0, 10), null, Member.OAuthProvider.APPLE, null)
        assertThat(page.content).hasSize(1)
        assertThat(page.content[0].oauthProvider).isEqualTo(Member.OAuthProvider.APPLE)
    }

    @Test
    fun `목록 - osType 은 최근 사용 기기 기준, 기기가 없으면 null`() {
        val iosMember = adminFixtures.member(nickname = "아이폰회원")
        adminFixtures.memberDevice(iosMember, osType = MemberDevice.OsType.ANDROID)
        adminFixtures.memberDevice(iosMember, osType = MemberDevice.OsType.IOS) // 나중 기기 = 최근
        val aosMember = adminFixtures.member(nickname = "안드회원")
        adminFixtures.memberDevice(aosMember, osType = MemberDevice.OsType.ANDROID)
        val noDeviceMember = adminFixtures.member(nickname = "기기없음")

        val byNickname = sut.list(PageRequest.of(0, 10), null, null, null).content.associateBy { it.nickname }

        assertThat(byNickname["아이폰회원"]?.osType).isEqualTo(MemberDevice.OsType.IOS)
        assertThat(byNickname["안드회원"]?.osType).isEqualTo(MemberDevice.OsType.ANDROID)
        assertThat(byNickname["기기없음"]?.osType).isNull()
        assertThat(sut.detail(iosMember.memberSeq).osType).isEqualTo(MemberDevice.OsType.IOS)
        assertThat(sut.detail(noDeviceMember.memberSeq).osType).isNull()
    }

    @Test
    fun `목록 - osType 필터는 최근 사용 기기 기준`() {
        val switched = adminFixtures.member(nickname = "안드에서아이폰")
        adminFixtures.memberDevice(switched, osType = MemberDevice.OsType.ANDROID)
        adminFixtures.memberDevice(switched, osType = MemberDevice.OsType.IOS)
        val aos = adminFixtures.member(nickname = "안드")
        adminFixtures.memberDevice(aos, osType = MemberDevice.OsType.ANDROID)
        adminFixtures.member(nickname = "기기없음")

        val ios = sut.list(PageRequest.of(0, 10), null, null, null, MemberDevice.OsType.IOS)
        assertThat(ios.content.map { it.nickname }).containsExactly("안드에서아이폰")

        val android = sut.list(PageRequest.of(0, 10), null, null, null, MemberDevice.OsType.ANDROID)
        assertThat(android.content.map { it.nickname }).containsExactly("안드")
    }

    @Test
    fun `목록 - osType 필터는 updatedAt 동률이면 seq 큰 기기 기준 (목록 osType 표시와 일치)`() {
        val member = adminFixtures.member(nickname = "동률회원")
        adminFixtures.memberDevice(member, osType = MemberDevice.OsType.IOS)
        adminFixtures.memberDevice(member, osType = MemberDevice.OsType.ANDROID) // seq 가 더 큼
        // 두 기기의 updatedAt 을 같게 맞춘다 (벌크 update 는 auditing 을 타지 않음)
        entityManager.flush()
        entityManager.createQuery("update MemberDevice d set d.updatedAt = :t where d.member = :m")
            .setParameter("t", LocalDateTime.of(2026, 12, 1, 12, 0))
            .setParameter("m", member)
            .executeUpdate()
        entityManager.clear()

        val ios = sut.list(PageRequest.of(0, 10), null, null, null, MemberDevice.OsType.IOS)
        val android = sut.list(PageRequest.of(0, 10), null, null, null, MemberDevice.OsType.ANDROID)

        assertThat(ios.content).isEmpty()
        assertThat(android.content.map { it.osType }).containsExactly(MemberDevice.OsType.ANDROID)
    }

    @Test
    fun `요약 - iOS·Android 회원 수 (탈퇴 제외, 최근 사용 기기 기준)`() {
        val ios = adminFixtures.member(nickname = "iOS")
        adminFixtures.memberDevice(ios, osType = MemberDevice.OsType.IOS)
        val aos = adminFixtures.member(nickname = "AOS")
        adminFixtures.memberDevice(aos, osType = MemberDevice.OsType.ANDROID)
        val withdrawn = adminFixtures.member(nickname = "탈퇴", withdrawalYn = "Y")
        adminFixtures.memberDevice(withdrawn, osType = MemberDevice.OsType.IOS)

        val summary = sut.summary()

        assertThat(summary.iosCount).isEqualTo(1)
        assertThat(summary.androidCount).isEqualTo(1)
    }

    @Test
    fun `목록 - withdrawalYn 필터`() {
        adminFixtures.member(nickname = "활성회원", withdrawalYn = "N")
        adminFixtures.member(nickname = "탈퇴회원", withdrawalYn = "Y")

        val page = sut.list(PageRequest.of(0, 10), null, null, "Y")
        assertThat(page.content).hasSize(1)
        assertThat(page.content[0].nickname).isEqualTo("탈퇴회원")
    }

    @Test
    fun `목록 - 페이징`() {
        adminFixtures.member(nickname = "회원1")
        adminFixtures.member(nickname = "회원2")
        adminFixtures.member(nickname = "회원3")

        val page = sut.list(PageRequest.of(0, 2), null, null, null)

        assertThat(page.content).hasSize(2)
        assertThat(page.page.totalElements).isEqualTo(3)
        assertThat(page.page.totalPages).isEqualTo(2)
    }

    @Test
    fun `요약 - 전체·활성·탈퇴·관리자 카운트`() {
        adminFixtures.member(withdrawalYn = "N", adminYn = "N")
        adminFixtures.member(withdrawalYn = "Y", adminYn = "N")
        adminFixtures.member(withdrawalYn = "N", adminYn = "Y")

        val summary = sut.summary()

        assertThat(summary.totalCount).isEqualTo(3)
        assertThat(summary.withdrawnCount).isEqualTo(1)
        assertThat(summary.activeCount).isEqualTo(2)
        assertThat(summary.adminCount).isEqualTo(1)
    }

    @Test
    fun `상세 - 디바이스 목록·누적 필사 건수·현재 연속을 포함한다`() {
        val member = adminFixtures.member(nickname = "상세회원")
        adminFixtures.memberDevice(member, deviceModel = "iPhone 15")
        adminFixtures.memberDevice(member, deviceModel = "Galaxy S23")

        val quote = adminFixtures.quote()
        val dailyQuote1 = adminFixtures.dailyQuote(quote, LocalDate.now().minusDays(1))
        val dailyQuote2 = adminFixtures.dailyQuote(quote, LocalDate.now())
        adminFixtures.memberQuote(member, dailyQuote1, completed = true)
        adminFixtures.memberQuote(member, dailyQuote2, completed = true)

        adminFixtures.memberStreak(member, currentStreak = 5, maxStreak = 10, lastWrittenDate = LocalDate.now())

        val detail = sut.detail(member.memberSeq)

        assertThat(detail.devices).hasSize(2)
        assertThat(detail.totalCompletedCount).isEqualTo(2)
        assertThat(detail.currentStreak).isEqualTo(5)
        assertThat(detail.maxStreak).isEqualTo(10)
    }

    @Test
    fun `상세 - 필사·연속 이력이 없으면 0으로 응답한다`() {
        val member = adminFixtures.member(nickname = "신규회원")

        val detail = sut.detail(member.memberSeq)

        assertThat(detail.devices).isEmpty()
        assertThat(detail.totalCompletedCount).isEqualTo(0)
        assertThat(detail.currentStreak).isEqualTo(0)
        assertThat(detail.maxStreak).isEqualTo(0)
    }

    @Test
    fun `상세 - 존재하지 않으면 404(NOT_FOUND)`() {
        assertThatThrownBy { sut.detail(999_999L) }
            .isInstanceOf(BusinessException::class.java)
            .hasFieldOrPropertyWithValue("errorCode", ErrorCode.NOT_FOUND)
    }

    @Test
    fun `관리자 권한 토글 - N에서 Y로 변경`() {
        val member = adminFixtures.member(adminYn = "N")

        val result = sut.toggleAdminRole(member.memberSeq, "Y")

        assertThat(result.adminYn).isEqualTo("Y")
    }

    @Test
    fun `관리자 권한 토글 - Y에서 N으로 변경`() {
        val member = adminFixtures.member(adminYn = "Y")

        val result = sut.toggleAdminRole(member.memberSeq, "N")

        assertThat(result.adminYn).isEqualTo("N")
    }

    @Test
    fun `관리자 권한 토글 - adminYn 이 Y 또는 N 이 아니면 400(INVALID_VALUE)`() {
        val member = adminFixtures.member()

        assertThatThrownBy { sut.toggleAdminRole(member.memberSeq, "X") }
            .isInstanceOf(BusinessException::class.java)
            .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVALID_VALUE)
    }

    @Test
    fun `관리자 권한 토글 - 존재하지 않으면 404(NOT_FOUND)`() {
        assertThatThrownBy { sut.toggleAdminRole(999_999L, "Y") }
            .isInstanceOf(BusinessException::class.java)
            .hasFieldOrPropertyWithValue("errorCode", ErrorCode.NOT_FOUND)
    }
}
