package com.fillsa.app.common.redis.entity

import com.fasterxml.jackson.annotation.JsonFormat
import com.fillsa.service.quote.DailyQuote
import com.fillsa.service.quote.Quote
import java.time.LocalDate
import java.time.LocalDateTime

data class DailyQuoteCache(
    val id: String, // "{yyyy-MM-dd}" 형식

    @JsonFormat(pattern = "yyyy-MM-dd")
    val quoteDate: LocalDate,

    val dailyQuoteSeq: Long,
    val quoteSeq: Long,
    val korQuote: String?,
    val engQuote: String?,
    val korAuthor: String?,
    val engAuthor: String?,
    val category: String?,
    val quoteDayOfWeek: String,
    // 패턴을 고정하지 않는다(ISO-8601 기본). 고정 패턴(yyyy-MM-dd'T'HH:mm:ss)은 소수 초가 붙은 값을 읽지 못한다.
    // bff:admin 의 DailyQuoteCacheRecord 는 패턴 없이 나노초까지 쓰기 때문에, 같은 ZSET 을 공유하는 한 읽기 쪽이 관대해야 한다.
    val createdAt: LocalDateTime = LocalDateTime.now()
) {
    companion object {
        fun createId(date: LocalDate): String = date.toString()

        fun from(dailyQuote: DailyQuote): DailyQuoteCache {
            return DailyQuoteCache(
                id = createId(dailyQuote.quoteDate),
                quoteDate = dailyQuote.quoteDate,
                dailyQuoteSeq = dailyQuote.dailyQuoteSeq,
                quoteSeq = dailyQuote.quote.quoteSeq,
                korQuote = dailyQuote.quote.korQuote,
                engQuote = dailyQuote.quote.engQuote,
                korAuthor = dailyQuote.quote.korAuthor,
                engAuthor = dailyQuote.quote.engAuthor,
                category = dailyQuote.quote.category,
                quoteDayOfWeek = dailyQuote.quoteDayOfWeek
            )
        }

        fun toDailyQuote(cache: DailyQuoteCache): DailyQuote {
            val quote = Quote(
                korQuote = cache.korQuote,
                engQuote = cache.engQuote,
                korAuthor = cache.korAuthor,
                engAuthor = cache.engAuthor,
                category = cache.category
            )

            return DailyQuote(
                quote = quote,
                dailyQuoteSeq = cache.dailyQuoteSeq,
                quoteDate = cache.quoteDate,
                quoteDayOfWeek = cache.quoteDayOfWeek
            )
        }
    }
}
