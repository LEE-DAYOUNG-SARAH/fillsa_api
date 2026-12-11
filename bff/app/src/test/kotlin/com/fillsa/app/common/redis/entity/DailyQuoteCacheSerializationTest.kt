package com.fillsa.app.common.redis.entity

import com.fasterxml.jackson.databind.SerializationFeature
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * daily_quotes_sorted ZSET 은 bff:app(DailyQuoteCache)과 bff:admin(DailyQuoteCacheRecord)이 함께 쓴다.
 * 2026-12-11 어드민이 쓴 createdAt(나노초 포함)을 앱이 고정 패턴으로 읽지 못해 오늘의 명언 API 500 + 09시 푸시 스킵이 났다.
 */
class DailyQuoteCacheSerializationTest {

    private val mapper = jacksonObjectMapper()
        .registerModule(JavaTimeModule())
        .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)

    private fun json(createdAt: String) = """
        {"id":"2026-12-11","quoteDate":"2026-12-11","dailyQuoteSeq":1,"quoteSeq":2,
         "korQuote":"문장","engQuote":"quote","korAuthor":"저자","engAuthor":"author",
         "category":null,"quoteDayOfWeek":"THU","createdAt":"$createdAt"}
    """.trimIndent()

    @Test
    fun `어드민이 쓴 나노초 포함 createdAt 을 읽는다`() {
        val cache = mapper.readValue<DailyQuoteCache>(json("2026-12-11T00:13:19.466580421"))
        assertThat(cache.createdAt).isEqualTo(LocalDateTime.of(2026, 12, 11, 0, 13, 19, 466_580_421))
    }

    @Test
    fun `기존 앱이 쓴 초 단위 createdAt 도 읽는다`() {
        val cache = mapper.readValue<DailyQuoteCache>(json("2026-12-11T00:13:19"))
        assertThat(cache.quoteDate).isEqualTo(LocalDate.of(2026, 12, 11))
        assertThat(cache.createdAt).isEqualTo(LocalDateTime.of(2026, 12, 11, 0, 13, 19))
    }

    @Test
    fun `앱이 쓴 값을 다시 읽을 수 있다`() {
        val written = mapper.writeValueAsString(
            DailyQuoteCache(
                id = "2026-12-11", quoteDate = LocalDate.of(2026, 12, 11), dailyQuoteSeq = 1, quoteSeq = 2,
                korQuote = "문장", engQuote = null, korAuthor = null, engAuthor = null, category = null,
                quoteDayOfWeek = "THU",
            )
        )
        assertThat(mapper.readValue<DailyQuoteCache>(written).dailyQuoteSeq).isEqualTo(1)
    }
}
