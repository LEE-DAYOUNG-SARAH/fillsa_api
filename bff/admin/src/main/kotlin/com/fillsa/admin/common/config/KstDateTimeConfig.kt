package com.fillsa.admin.common.config

import com.fasterxml.jackson.core.JsonParser
import com.fasterxml.jackson.core.JsonToken
import com.fasterxml.jackson.databind.DeserializationContext
import com.fasterxml.jackson.databind.JsonDeserializer
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeParseException

/**
 * 어드민 요청의 LocalDateTime 을 항상 한국 시간으로 받는다.
 *
 * 팝업·배너 노출 기간은 한국 시간으로 저장하고, 앱 서버도 한국 시간(TZ=Asia/Seoul)으로 비교한다.
 * 그런데 브라우저가 `toISOString()` 으로 `2026-12-30T15:00:00.000Z`(UTC) 를 보내면, Jackson 기본 동작은
 * `Z` 만 떼고 15:00 으로 저장해 실제 노출이 9시간 앞당겨졌다(2026-12-30 확인).
 * - 오프셋 없음(`2026-12-31T00:00:00`) → 그대로 한국 시간
 * - 오프셋 있음(`...Z`, `...+09:00`) → 한국 시간으로 변환
 */
@Configuration
class KstDateTimeConfig {

    @Bean
    fun kstLocalDateTimeCustomizer() = Jackson2ObjectMapperBuilderCustomizer { builder ->
        builder.deserializerByType(LocalDateTime::class.java, KstLocalDateTimeDeserializer())
    }

    class KstLocalDateTimeDeserializer : JsonDeserializer<LocalDateTime>() {
        override fun deserialize(p: JsonParser, ctxt: DeserializationContext): LocalDateTime? {
            if (p.currentToken != JsonToken.VALUE_STRING) {
                return ctxt.handleUnexpectedToken(LocalDateTime::class.java, p) as LocalDateTime?
            }
            val text = p.text.trim()
            if (text.isEmpty()) return null
            return parse(text) ?: ctxt.handleWeirdStringValue(
                LocalDateTime::class.java, text, "날짜·시간 형식이 아닙니다 (예: 2026-12-31T00:00:00)",
            ) as LocalDateTime?
        }

        companion object {
            val KST: ZoneId = ZoneId.of("Asia/Seoul")

            fun parse(text: String): LocalDateTime? =
                try {
                    OffsetDateTime.parse(text).atZoneSameInstant(KST).toLocalDateTime()
                } catch (e: DateTimeParseException) {
                    try {
                        LocalDateTime.parse(text)
                    } catch (e2: DateTimeParseException) {
                        null
                    }
                }
        }
    }
}
