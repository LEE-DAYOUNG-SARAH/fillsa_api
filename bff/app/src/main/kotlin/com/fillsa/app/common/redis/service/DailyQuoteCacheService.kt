package com.fillsa.app.common.redis.service

import com.fasterxml.jackson.core.JacksonException
import com.fasterxml.jackson.databind.ObjectMapper
import mu.KotlinLogging
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Service
import com.fillsa.util.exception.BusinessException
import com.fillsa.util.exception.ErrorCode
import com.fillsa.app.common.redis.dto.DailyQuoteCacheRequest
import com.fillsa.app.common.redis.dto.DailyQuoteCacheResponse
import com.fillsa.app.common.redis.entity.DailyQuoteCache
import com.fillsa.service.quote.DailyQuote
import com.fillsa.service.quote.DailyQuoteRepository
import java.time.LocalDate

@Service
class DailyQuoteCacheService(
    private val redisTemplate: StringRedisTemplate,
    private val dailyQuoteRepository: DailyQuoteRepository,
    private val objectMapper: ObjectMapper
) {
    private val log = KotlinLogging.logger { }
    private val SORTED_SET_KEY = "daily_quotes_sorted"

    /**
     * 캐시 항목 1건을 읽는다. 형식이 깨진 항목은 캐시 미스로 취급하고 ZSET 에서 제거한다 —
     * 캐시 손상이 API 500 이나 09시 푸시 스킵으로 번지지 않게 하고, 다음 조회 때 DB 에서 다시 채운다.
     */
    private fun readOrEvict(jsonData: String): DailyQuote? = try {
        DailyQuoteCache.toDailyQuote(objectMapper.readValue(jsonData, DailyQuoteCache::class.java))
    } catch (e: JacksonException) {
        log.warn { "일별 명언 캐시 항목 역직렬화 실패 — 제거 후 DB 조회로 대체: ${e.originalMessage}" }
        redisTemplate.opsForZSet().remove(SORTED_SET_KEY, jsonData)
        null
    }
    
    private fun dateToScore(date: LocalDate): Double {
        return date.toEpochDay().toDouble()
    }
    
    private fun scoreToDate(score: Double): LocalDate {
        return LocalDate.ofEpochDay(score.toLong())
    }

    fun getDailyQuote(date: LocalDate): DailyQuote? {
        val score = dateToScore(date)
        val jsonData = redisTemplate.opsForZSet().rangeByScore(SORTED_SET_KEY, score, score)?.firstOrNull()
        return jsonData?.let { readOrEvict(it) }
    }

    fun cacheDailyQuote(quote: DailyQuote): DailyQuoteCache {
        val cacheEntity = DailyQuoteCache.from(quote)
        val score = dateToScore(quote.quoteDate)
        val jsonData = objectMapper.writeValueAsString(cacheEntity)

        // 같은 날짜(score)의 기존 항목을 먼저 지운다. createdAt 이 매번 달라 JSON 이 달라지므로
        // 그냥 add 하면 같은 날짜 항목이 중복으로 쌓인다.
        redisTemplate.opsForZSet().removeRangeByScore(SORTED_SET_KEY, score, score)
        redisTemplate.opsForZSet().add(SORTED_SET_KEY, jsonData, score)
        return cacheEntity
    }

    fun getMonthlyQuotes(startDate: LocalDate, endDate: LocalDate): List<DailyQuote> {
        val startScore = dateToScore(startDate)
        val endScore = dateToScore(endDate)
        
        val jsonDataList = redisTemplate.opsForZSet().rangeByScore(SORTED_SET_KEY, startScore, endScore)
        if (jsonDataList.isNullOrEmpty()) return emptyList()
        val quotes = jsonDataList.map { readOrEvict(it) }
        // 하나라도 깨졌으면 부분 결과 대신 캐시 미스로 돌려 호출부가 DB 에서 기간 전체를 다시 채우게 한다.
        return if (quotes.any { it == null }) emptyList() else quotes.filterNotNull()
    }

    fun cacheMonthlyQuotes(quotes: List<DailyQuote>) {
        quotes.forEach { quote ->
            cacheDailyQuote(quote)
        }
    }

    fun refreshQuote(date: LocalDate): DailyQuoteCacheResponse {
        val dailyQuote = dailyQuoteRepository.findByQuoteDate(date)
            ?: throw BusinessException(ErrorCode.NOT_FOUND, "해당 날짜의 DailyQuote 데이터가 없습니다.")

        // 기존 캐시 삭제
        val score = dateToScore(date)
        redisTemplate.opsForZSet().removeRangeByScore(SORTED_SET_KEY, score, score)

        // 새로운 캐시 추가
        val cache = cacheDailyQuote(dailyQuote)
        return DailyQuoteCacheResponse.from(cache)
    }

    fun reloadQuotes(request: DailyQuoteCacheRequest): List<DailyQuoteCacheResponse> {
        // Delete existing caches in the date range
        deleteQuotesByDateRange(request.startDate, request.endDate)
        
        val quotes = dailyQuoteRepository.findAllByQuoteDateBetween(request.startDate, request.endDate)
        
        val cacheEntities = quotes.map { quote ->
            cacheDailyQuote(quote)
        }

        return cacheEntities.map { DailyQuoteCacheResponse.from(it) }
    }

    fun getQuotes(request: DailyQuoteCacheRequest): List<DailyQuoteCacheResponse> {
        val startScore = dateToScore(request.startDate)
        val endScore = dateToScore(request.endDate)
        
        val jsonDataList = redisTemplate.opsForZSet().rangeByScore(SORTED_SET_KEY, startScore, endScore)
        return jsonDataList?.map { jsonData ->
            val cache = objectMapper.readValue(jsonData, DailyQuoteCache::class.java)
            DailyQuoteCacheResponse.from(cache)
        } ?: emptyList()
    }

    fun deleteQuotes(request: DailyQuoteCacheRequest) {
        deleteQuotesByDateRange(request.startDate, request.endDate)
    }
    
    private fun deleteQuotesByDateRange(startDate: LocalDate, endDate: LocalDate) {
        val startScore = dateToScore(startDate)
        val endScore = dateToScore(endDate)
        redisTemplate.opsForZSet().removeRangeByScore(SORTED_SET_KEY, startScore, endScore)
    }
}