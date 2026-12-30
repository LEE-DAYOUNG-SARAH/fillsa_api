package com.fillsa.app.service.push

import com.fillsa.app.api.quote.DailyQuoteResponse
import com.fillsa.app.service.quote.QuoteService
import com.fillsa.service.member.MemberDevice
import com.fillsa.service.member.MemberDeviceRepository
import com.fillsa.service.push.PushCommand
import com.fillsa.service.push.PushDispatchResult
import com.fillsa.service.push.PushDispatcher
import com.fillsa.service.push.PushHistory
import com.fillsa.service.quote.DailyQuote
import com.fillsa.service.quote.DailyQuoteRepository
import com.fillsa.util.exception.BusinessException
import com.fillsa.util.exception.ErrorCode
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class DailyQuotePushSchedulerTest {

    private val pushDispatcher = mockk<PushDispatcher>()
    private val quoteService = mockk<QuoteService>()
    private val dailyQuoteRepository = mockk<DailyQuoteRepository>()
    private val memberDeviceRepository = mockk<MemberDeviceRepository>()
    private val sut = DailyQuotePushScheduler(pushDispatcher, quoteService, dailyQuoteRepository, memberDeviceRepository)

    private val allTargets = listOf(mockk<MemberDevice>())
    private val notCompletedTargets = listOf(mockk<MemberDevice>())
    private val command = slot<PushCommand>()

    @BeforeEach
    fun setUp() {
        every { pushDispatcher.isEnabled() } returns true
        every { pushDispatcher.dispatch(capture(command), any()) } returns PushDispatchResult(1L, 1, 1, 0, 0)
        every { memberDeviceRepository.findPushTargets(MemberDevice.OsType.IOS) } returns allTargets
        every { memberDeviceRepository.findPushTargetsNotCompleted(MemberDevice.OsType.IOS, 7L) } returns notCompletedTargets
    }

    @Test
    fun `09시 - 알림 허용 iOS 전원에게 오늘의 문장을 보낸다`() {
        val quote = mockk<DailyQuoteResponse> {
            every { korQuote } returns "삶이 있는 한 희망은 있다"
            every { korAuthor } returns "키케로"
        }
        every { quoteService.getDailyQuote(any()) } returns quote

        sut.sendDailyQuotePush()

        verify { pushDispatcher.dispatch(any(), allTargets) }
        assertThat(command.captured.pushType).isEqualTo(PushHistory.PushType.DAILY_QUOTE)
        assertThat(command.captured.title).isEqualTo("오늘의 필사 문장")
        assertThat(command.captured.body).isEqualTo("삶이 있는 한 희망은 있다 - 키케로")
    }

    @Test
    fun `09시 - 오늘 배정 명언이 없으면 보내지 않는다`() {
        every { quoteService.getDailyQuote(any()) } throws BusinessException(ErrorCode.NOT_FOUND)

        sut.sendDailyQuotePush()

        verify(exactly = 0) { pushDispatcher.dispatch(any(), any()) }
    }

    @Test
    fun `21시 - 오늘 필사를 완료하지 않은 회원에게만 재알림을 보낸다`() {
        every { dailyQuoteRepository.findByQuoteDate(any()) } returns mockk<DailyQuote> { every { dailyQuoteSeq } returns 7L }

        sut.sendDailyReminderPush()

        verify { pushDispatcher.dispatch(any(), notCompletedTargets) }
        verify(exactly = 0) { memberDeviceRepository.findPushTargets(any()) }
        assertThat(command.captured.pushType).isEqualTo(PushHistory.PushType.DAILY_REMINDER)
        assertThat(command.captured.title).isEqualTo("오늘의 필사 문장")
        assertThat(command.captured.body).isEqualTo("아직 오늘의 문장을 필사하지 않았어요. 하루를 마무리하며 필사해 보세요 ✍️")
    }

    @Test
    fun `21시 - 오늘 배정 명언이 없으면 보내지 않는다`() {
        every { dailyQuoteRepository.findByQuoteDate(any()) } returns null

        sut.sendDailyReminderPush()

        verify(exactly = 0) { pushDispatcher.dispatch(any(), any()) }
    }

    @Test
    fun `FCM 미설정이면 두 발송 모두 아무것도 하지 않는다`() {
        every { pushDispatcher.isEnabled() } returns false

        sut.sendDailyQuotePush()
        sut.sendDailyReminderPush()

        verify(exactly = 0) { pushDispatcher.dispatch(any(), any()) }
    }

    @Test
    fun `본문은 안드로이드 로컬 알림과 동일하게 '문장 - 작가' 포맷이다`() {
        assertThat(DailyQuotePushScheduler.buildBody("삶이 있는 한 희망은 있다", "키케로"))
            .isEqualTo("삶이 있는 한 희망은 있다 - 키케로")
    }

    @Test
    fun `작가가 없으면 문장만 보낸다`() {
        assertThat(DailyQuotePushScheduler.buildBody("삶이 있는 한 희망은 있다", null))
            .isEqualTo("삶이 있는 한 희망은 있다")
        assertThat(DailyQuotePushScheduler.buildBody("삶이 있는 한 희망은 있다", "  "))
            .isEqualTo("삶이 있는 한 희망은 있다")
    }

    @Test
    fun `문장이 없으면 기본 문구를 보낸다`() {
        assertThat(DailyQuotePushScheduler.buildBody(null, "키케로"))
            .isEqualTo("오늘의 명언이 도착했어요")
        assertThat(DailyQuotePushScheduler.buildBody("", "키케로"))
            .isEqualTo("오늘의 명언이 도착했어요")
    }
}
