package com.fillsa.admin.service.push

import com.fillsa.admin.fixture.AdminFixtures
import com.fillsa.service.member.MemberDevice
import com.fillsa.service.member.MemberDeviceRepository
import com.fillsa.service.push.PushHistory
import com.fillsa.service.push.PushHistoryDetailRepository
import com.fillsa.service.push.PushHistoryRepository
import com.fillsa.service.push.PushSendResult
import com.fillsa.service.push.PushSender
import com.fillsa.util.exception.BusinessException
import com.fillsa.util.exception.ErrorCode
import com.ninjasquad.springmockk.MockkBean
import io.mockk.every
import io.mockk.slot
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.data.domain.PageRequest
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.ActiveProfiles
import java.time.LocalDate

/**
 * 이력 저장이 REQUIRES_NEW 트랜잭션이라 테스트 트랜잭션 롤백으로 지워지지 않는다.
 * 그래서 이 클래스는 @Transactional 을 쓰지 않고, 테스트마다 만든 데이터를 직접 지운다.
 */
@SpringBootTest
@ActiveProfiles("test")
class PushAdminServiceTest @Autowired constructor(
    private val sut: PushAdminService,
    private val adminFixtures: AdminFixtures,
    private val memberDeviceRepository: MemberDeviceRepository,
    private val pushHistoryRepository: PushHistoryRepository,
    private val pushHistoryDetailRepository: PushHistoryDetailRepository,
    private val jdbcTemplate: JdbcTemplate,
) {
    @MockkBean
    private lateinit var pushSender: PushSender

    @BeforeEach
    fun setUp() {
        every { pushSender.isEnabled() } returns true
        every { pushSender.send(any(), any(), any()) } answers {
            thirdArg<List<String>>().map { PushSendResult.success(it) }
        }
    }

    @AfterEach
    fun cleanUp() {
        listOf(
            "push_history_details", "push_histories", "member_quotes", "member_devices",
            "members", "daily_quotes", "quotes", "admins",
        ).forEach { jdbcTemplate.execute("DELETE FROM $it") }
    }

    private fun iosDevice(
        withdrawalYn: String = "N",
        pushAgreedYn: String = "Y",
        activeYn: String = "Y",
        pushToken: String? = "token-" + System.nanoTime(),
        osType: MemberDevice.OsType = MemberDevice.OsType.IOS,
        nickname: String = "회원",
    ): MemberDevice = adminFixtures.memberDevice(
        member = adminFixtures.member(nickname = nickname, withdrawalYn = withdrawalYn),
        osType = osType,
        activeYn = activeYn,
        pushToken = pushToken,
        pushAgreedYn = pushAgreedYn,
    )

    @Test
    fun `대상 - 알림 허용한 활성 iOS 기기만, 탈퇴 회원 제외, 같은 토큰은 1회`() {
        iosDevice() // 대상
        iosDevice(pushToken = "shared-token") // 대상 (토큰 공유)
        iosDevice(pushToken = "shared-token") // 같은 토큰 — 1회로 센다
        iosDevice(withdrawalYn = "Y") // 탈퇴
        iosDevice(pushAgreedYn = "N") // 알림 미허용
        iosDevice(activeYn = "N") // 비활성(로그아웃)
        iosDevice(pushToken = null) // 토큰 없음
        iosDevice(osType = MemberDevice.OsType.ANDROID) // 안드로이드

        val count = sut.countTargets(PushHistory.PushTargetType.ALL, null)

        assertThat(count.targetCount).isEqualTo(2)
        assertThat(count.memberCount).isEqualTo(3)
    }

    @Test
    fun `21시 대상 - 오늘 명언 필사를 완료한 회원은 제외한다`() {
        val dailyQuote = adminFixtures.dailyQuote(adminFixtures.quote(), quoteDate = LocalDate.now())
        val done = iosDevice()
        val notDone = iosDevice()
        val inProgress = iosDevice()
        adminFixtures.memberQuote(done.member, dailyQuote, completed = true)
        adminFixtures.memberQuote(inProgress.member, dailyQuote, completed = false)

        val targets = memberDeviceRepository.findPushTargetsNotCompleted(MemberDevice.OsType.IOS, dailyQuote.dailyQuoteSeq)

        assertThat(targets.map { it.memberDeviceSeq })
            .containsExactlyInAnyOrder(notDone.memberDeviceSeq, inProgress.memberDeviceSeq)
    }

    @Test
    fun `발송 - 이력과 토큰별 결과를 남기고, 무효 토큰은 정리한다`() {
        val admin = adminFixtures.admin(name = "다영")
        val ok = iosDevice(pushToken = "ok-token-1234567", nickname = "성공회원")
        val bad = iosDevice(pushToken = "bad-token-1234567")
        every { pushSender.send(any(), any(), any()) } answers {
            thirdArg<List<String>>().map {
                if (it == bad.pushToken) PushSendResult.failure(it, "UNREGISTERED", "Requested entity was not found.", invalidToken = true)
                else PushSendResult.success(it)
            }
        }

        val response = sut.send(admin.adminSeq, PushSendRequest(" 이벤트 ", " 참여하세요 ", PushHistory.PushTargetType.ALL))

        assertThat(response.targetCount).isEqualTo(2)
        assertThat(response.successCount).isEqualTo(1)
        assertThat(response.failureCount).isEqualTo(1)
        assertThat(response.invalidTokenCount).isEqualTo(1)

        val history = sut.get(response.pushHistorySeq!!)
        assertThat(history.pushType).isEqualTo(PushHistory.PushType.MANUAL)
        assertThat(history.title).isEqualTo("이벤트")
        assertThat(history.body).isEqualTo("참여하세요")
        assertThat(history.adminName).isEqualTo("다영")

        val results = sut.results(response.pushHistorySeq!!, PageRequest.of(0, 10)).content
        assertThat(results).hasSize(2)
        val failed = results.single { it.successYn == "N" }
        assertThat(failed.errorCode).isEqualTo("UNREGISTERED")
        assertThat(failed.tokenPrefix).isEqualTo("bad-token-12")
        assertThat(results.single { it.successYn == "Y" }.nickname).isEqualTo("성공회원")

        // 무효 토큰은 지워져 다음 발송부터 빠진다
        assertThat(memberDeviceRepository.findById(bad.memberDeviceSeq).get().pushToken).isNull()
        assertThat(memberDeviceRepository.findById(ok.memberDeviceSeq).get().pushToken).isEqualTo("ok-token-1234567")
    }

    @Test
    fun `발송 - 특정 회원만 보낸다`() {
        val admin = adminFixtures.admin()
        val target = iosDevice(pushToken = "target-token")
        iosDevice(pushToken = "other-token")
        val tokens = slot<List<String>>()
        every { pushSender.send(any(), any(), capture(tokens)) } answers { tokens.captured.map { PushSendResult.success(it) } }

        val response = sut.send(
            admin.adminSeq,
            PushSendRequest("테스트", "본문", PushHistory.PushTargetType.MEMBERS, listOf(target.member.memberSeq)),
        )

        assertThat(tokens.captured).containsExactly("target-token")
        assertThat(response.targetCount).isEqualTo(1)
        assertThat(pushHistoryRepository.findById(response.pushHistorySeq!!).get().targetType)
            .isEqualTo(PushHistory.PushTargetType.MEMBERS)
    }

    @Test
    fun `발송 - 대상이 없으면 400, 아무것도 보내지 않는다`() {
        val admin = adminFixtures.admin()
        iosDevice(pushAgreedYn = "N")

        assertThatThrownBy { sut.send(admin.adminSeq, PushSendRequest("제목", "본문", PushHistory.PushTargetType.ALL)) }
            .isInstanceOf(BusinessException::class.java)
            .extracting("errorCode").isEqualTo(ErrorCode.INVALID_VALUE)
        verify(exactly = 0) { pushSender.send(any(), any(), any()) }
        assertThat(pushHistoryRepository.count()).isZero()
    }

    @Test
    fun `발송 - 제목·본문 검증, 특정 회원 발송인데 회원이 없으면 400`() {
        val admin = adminFixtures.admin()
        iosDevice()

        assertThatThrownBy { sut.send(admin.adminSeq, PushSendRequest("  ", "본문", PushHistory.PushTargetType.ALL)) }
            .isInstanceOf(BusinessException::class.java)
        assertThatThrownBy { sut.send(admin.adminSeq, PushSendRequest("제목", "가".repeat(501), PushHistory.PushTargetType.ALL)) }
            .isInstanceOf(BusinessException::class.java)
        assertThatThrownBy { sut.send(admin.adminSeq, PushSendRequest("제목", "본문", PushHistory.PushTargetType.MEMBERS, emptyList())) }
            .isInstanceOf(BusinessException::class.java)
        verify(exactly = 0) { pushSender.send(any(), any(), any()) }
    }

    @Test
    fun `발송 - FCM 미설정이면 503`() {
        val admin = adminFixtures.admin()
        iosDevice()
        every { pushSender.isEnabled() } returns false

        assertThatThrownBy { sut.send(admin.adminSeq, PushSendRequest("제목", "본문", PushHistory.PushTargetType.ALL)) }
            .isInstanceOf(BusinessException::class.java)
            .extracting("errorCode").isEqualTo(ErrorCode.SERVICE_UNAVAILABLE)
    }

    @Test
    fun `목록 - 종류 필터, 최신순`() {
        val admin = adminFixtures.admin()
        iosDevice()
        val first = sut.send(admin.adminSeq, PushSendRequest("첫번째", "본문", PushHistory.PushTargetType.ALL))
        val second = sut.send(admin.adminSeq, PushSendRequest("두번째", "본문", PushHistory.PushTargetType.ALL))

        val all = sut.list(PageRequest.of(0, 10), null, null, null)
        assertThat(all.content.map { it.pushHistorySeq }).containsExactly(second.pushHistorySeq, first.pushHistorySeq)

        assertThat(sut.list(PageRequest.of(0, 10), PushHistory.PushType.DAILY_QUOTE, null, null).content).isEmpty()
        assertThat(sut.list(PageRequest.of(0, 10), null, LocalDate.now(), LocalDate.now()).content).hasSize(2)
        assertThat(sut.list(PageRequest.of(0, 10), null, LocalDate.now().plusDays(1), null).content).isEmpty()
        assertThat(pushHistoryDetailRepository.count()).isEqualTo(2)
    }
}
