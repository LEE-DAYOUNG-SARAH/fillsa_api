package com.fillsa.admin.common.config

import com.fasterxml.jackson.databind.ObjectMapper
import com.fillsa.admin.service.banner.BannerSaveRequest
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import java.time.LocalDateTime

/** 2026-12-30: 어드민이 UTC(`...Z`)로 보낸 노출 기간이 9시간 밀려 저장되던 문제의 회귀 테스트 */
@SpringBootTest
@ActiveProfiles("test")
class KstDateTimeConfigTest @Autowired constructor(
    private val objectMapper: ObjectMapper,
) {
    private fun body(start: String) = """
        {"title":"배너","startDateTime":"$start","endDateTime":"2027-01-13T23:59:00"}
    """.trimIndent()

    @Test
    fun `UTC 로 보낸 시각은 한국 시간으로 바꿔 받는다`() {
        val req = objectMapper.readValue(body("2026-12-30T15:00:00.000Z"), BannerSaveRequest::class.java)
        assertThat(req.startDateTime).isEqualTo(LocalDateTime.of(2026, 12, 31, 0, 0))
    }

    @Test
    fun `오프셋이 붙은 시각도 한국 시간으로 맞춘다`() {
        val req = objectMapper.readValue(body("2026-12-31T00:00:00+09:00"), BannerSaveRequest::class.java)
        assertThat(req.startDateTime).isEqualTo(LocalDateTime.of(2026, 12, 31, 0, 0))
    }

    @Test
    fun `시간대 없는 시각은 그대로 한국 시간으로 받는다`() {
        val req = objectMapper.readValue(body("2026-12-31T00:00:00"), BannerSaveRequest::class.java)
        assertThat(req.startDateTime).isEqualTo(LocalDateTime.of(2026, 12, 31, 0, 0))
        assertThat(req.endDateTime).isEqualTo(LocalDateTime.of(2027, 1, 13, 23, 59))
    }
}
