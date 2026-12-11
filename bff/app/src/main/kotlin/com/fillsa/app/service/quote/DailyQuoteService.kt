package com.fillsa.app.service.quote

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import com.fillsa.app.common.redis.service.DailyQuoteCacheService
import com.fillsa.service.quote.DailyQuote
import com.fillsa.service.quote.DailyQuoteRepository
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Service
class DailyQuoteService(
    private val dailyQuoteRepository: DailyQuoteRepository,
    private val dailyQuoteCacheService: DailyQuoteCacheService
) {
    @Transactional(readOnly = true)
    fun getDailyQuoteByDailQuoteSeq(dailyQuoteSeq: Long): DailyQuote? {
        return dailyQuoteRepository.findByDailQuoteSeq(dailyQuoteSeq)
    }

    @Transactional(readOnly = true)
    fun getDailyQuoteByQuoteDate(quoteDate: LocalDate): DailyQuote? {
        val cache = dailyQuoteCacheService.getDailyQuote(quoteDate)
        if(cache != null) return cache

        val dailyQuote = dailyQuoteRepository.findByQuoteDate(quoteDate)
        if (dailyQuote != null) {
            dailyQuoteCacheService.cacheDailyQuote(dailyQuote)
        }

        return dailyQuote
    }

    /**
     * 기간 내 일별 명언을 DB 에서 직접 조회한다 (캐시 미사용).
     *
     * getDailyQuoteByQuotMonth 는 캐시에 하나라도 있으면 그것만 반환하므로,
     * 기간 일부만 캐시된 상태에서는 빠진 날짜를 DB 에서 채우지 않는다.
     * 홈 주간 조회는 7일이 모두 정확해야 하므로 캐시를 거치지 않는다.
     */
    @Transactional(readOnly = true)
    fun getDailyQuotesInRange(startDate: LocalDate, endDate: LocalDate): List<DailyQuote> {
        return dailyQuoteRepository.findAllByQuoteDateBetween(startDate, endDate)
    }

    @Transactional(readOnly = true)
    fun getDailyQuoteByQuotMonth(startDate: LocalDate, endDate: LocalDate): List<DailyQuote> {
        // 기간의 모든 날짜가 캐시에 있을 때만 캐시를 쓴다.
        // 일부만 캐시된 상태(예: 캐시 삭제 직후 오늘 문장만 다시 캐시됨)에서 캐시를 그대로 쓰면
        // 캘린더에 그날들만 보이는 문제가 있었다 (2026-12-11).
        val expectedDays = ChronoUnit.DAYS.between(startDate, endDate) + 1
        val cache = dailyQuoteCacheService.getMonthlyQuotes(startDate, endDate)
        if (cache.map { it.quoteDate }.distinct().size.toLong() >= expectedDays) return cache.distinctBy { it.quoteDate }

        val dailyQuotes = dailyQuoteRepository.findAllByQuoteDateBetween(startDate, endDate)
        dailyQuoteCacheService.cacheMonthlyQuotes(dailyQuotes)

        return dailyQuotes
    }
}