package com.fillsa.app.service.push

import com.fillsa.app.service.quote.QuoteService
import com.fillsa.service.member.MemberDevice
import com.fillsa.service.member.MemberDeviceRepository
import com.fillsa.service.push.PushCommand
import com.fillsa.service.push.PushDispatcher
import com.fillsa.service.push.PushHistory
import com.fillsa.service.quote.DailyQuoteRepository
import mu.KotlinLogging
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate

/**
 * 일별 명언 푸시 스케줄러 — iOS 만 서버 발송(안드로이드는 앱 로컬 알림 유지).
 *
 * - 09:00 KST: 알림 허용한 iOS 회원 전원에게 오늘의 문장
 * - 21:00 KST: 그중 오늘의 문장 필사를 완료하지 않은 회원에게 재알림
 *
 * 대상 조건(활성·허용·토큰·미탈퇴)은 MemberDeviceRepository, 토큰 중복 제거·이력 기록은 PushDispatcher 가 맡는다.
 * VM 1대 · 컨테이너 1개 구성이라 분산락 없이 @Scheduled 로 충분하다.
 */
@Component
class DailyQuotePushScheduler(
    private val pushDispatcher: PushDispatcher,
    private val quoteService: QuoteService,
    private val dailyQuoteRepository: DailyQuoteRepository,
    private val memberDeviceRepository: MemberDeviceRepository,
) {
    private val log = KotlinLogging.logger { }

    @Scheduled(cron = "\${fillsa.push.daily-cron:0 0 9 * * *}", zone = "Asia/Seoul")
    @Transactional
    fun sendDailyQuotePush() {
        if (!pushDispatcher.isEnabled()) return

        val today = LocalDate.now()
        val quote = runCatching { quoteService.getDailyQuote(today) }.getOrNull()
        if (quote == null) {
            log.warn { "오늘($today) 배정 명언 없음 — 일별 명언 푸시 스킵" }
            return
        }

        pushDispatcher.dispatch(
            command = PushCommand(
                pushType = PushHistory.PushType.DAILY_QUOTE,
                targetType = PushHistory.PushTargetType.ALL,
                title = PUSH_TITLE,
                body = buildBody(quote.korQuote, quote.korAuthor),
            ),
            devices = memberDeviceRepository.findPushTargets(MemberDevice.OsType.IOS),
        )
    }

    @Scheduled(cron = "\${fillsa.push.reminder-cron:0 0 21 * * *}", zone = "Asia/Seoul")
    @Transactional
    fun sendDailyReminderPush() {
        if (!pushDispatcher.isEnabled()) return

        val today = LocalDate.now()
        val dailyQuote = dailyQuoteRepository.findByQuoteDate(today)
        if (dailyQuote == null) {
            log.warn { "오늘($today) 배정 명언 없음 — 필사 재알림 푸시 스킵" }
            return
        }

        pushDispatcher.dispatch(
            command = PushCommand(
                pushType = PushHistory.PushType.DAILY_REMINDER,
                targetType = PushHistory.PushTargetType.ALL,
                title = PUSH_TITLE,
                body = REMINDER_BODY,
            ),
            devices = memberDeviceRepository.findPushTargetsNotCompleted(
                MemberDevice.OsType.IOS,
                dailyQuote.dailyQuoteSeq,
            ),
        )
    }

    companion object {
        // 안드로이드 로컬 알림(DailyNotificationWorker)과 동일 포맷: 제목 "오늘의 필사 문장", 본문 "{korQuote} - {korAuthor}"
        const val PUSH_TITLE = "오늘의 필사 문장"
        const val REMINDER_BODY = "아직 오늘의 문장을 필사하지 않았어요. 하루를 마무리하며 필사해 보세요 ✍️"
        private const val PUSH_BODY_FALLBACK = "오늘의 명언이 도착했어요"

        internal fun buildBody(korQuote: String?, korAuthor: String?): String {
            val quote = korQuote?.takeIf { it.isNotBlank() } ?: return PUSH_BODY_FALLBACK
            val author = korAuthor?.takeIf { it.isNotBlank() } ?: return quote
            return "$quote - $author"
        }
    }
}
