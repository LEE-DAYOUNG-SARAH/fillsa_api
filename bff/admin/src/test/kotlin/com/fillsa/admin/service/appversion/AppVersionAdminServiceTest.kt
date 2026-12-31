package com.fillsa.admin.service.appversion

import com.fillsa.admin.fixture.AdminFixtures
import com.fillsa.service.appversion.AppVersion.OsType
import com.fillsa.util.exception.BusinessException
import com.fillsa.util.exception.ErrorCode
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import org.springframework.transaction.annotation.Transactional

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AppVersionAdminServiceTest @Autowired constructor(
    private val sut: AppVersionAdminService,
    private val adminFixtures: AdminFixtures,
) {

    private fun seedAll() {
        adminFixtures.appVersion(osType = OsType.IOS, minVersion = "1.0.13", nowVersion = "1.0.15")
        adminFixtures.appVersion(osType = OsType.ANDROID, minVersion = "1.0.30", nowVersion = "1.0.38")
        adminFixtures.appVersion(osType = OsType.LEGACY, minVersion = "1.0.13", nowVersion = "1.0.15")
    }

    @Test
    fun `조회 - OS 별 버전 정보를 반환한다`() {
        seedAll()

        val result = sut.get()

        assertThat(result.ios.minVersion).isEqualTo("1.0.13")
        assertThat(result.android.minVersion).isEqualTo("1.0.30")
        assertThat(result.android.nowVersion).isEqualTo("1.0.38")
        assertThat(result.legacy.osType).isEqualTo(OsType.LEGACY)
    }

    @Test
    fun `조회 - OS 행이 하나라도 없으면 404(NOT_FOUND)`() {
        adminFixtures.appVersion(osType = OsType.LEGACY)

        assertThatThrownBy { sut.get() }
            .isInstanceOf(BusinessException::class.java)
            .hasFieldOrPropertyWithValue("errorCode", ErrorCode.NOT_FOUND)
    }

    @Test
    fun `수정 - 지정한 OS 만 갱신한다`() {
        seedAll()

        val result = sut.update(OsType.ANDROID, AppVersionModifyRequest(minVersion = "1.0.39", nowVersion = "1.0.40"))

        assertThat(result.osType).isEqualTo(OsType.ANDROID)
        assertThat(result.minVersion).isEqualTo("1.0.39")
        val all = sut.get()
        assertThat(all.android.nowVersion).isEqualTo("1.0.40")
        assertThat(all.ios.minVersion).isEqualTo("1.0.13")
        assertThat(all.legacy.minVersion).isEqualTo("1.0.13")
    }

    @Test
    fun `수정 - blank 또는 null 값은 무시된다`() {
        seedAll()

        val result = sut.update(OsType.IOS, AppVersionModifyRequest(minVersion = "", nowVersion = null))

        assertThat(result.minVersion).isEqualTo("1.0.13")
        assertThat(result.nowVersion).isEqualTo("1.0.15")
    }

    @Test
    fun `수정 - 해당 OS 데이터가 없으면 404(NOT_FOUND)`() {
        assertThatThrownBy { sut.update(OsType.IOS, AppVersionModifyRequest(minVersion = "1.1.0")) }
            .isInstanceOf(BusinessException::class.java)
            .hasFieldOrPropertyWithValue("errorCode", ErrorCode.NOT_FOUND)
    }
}
