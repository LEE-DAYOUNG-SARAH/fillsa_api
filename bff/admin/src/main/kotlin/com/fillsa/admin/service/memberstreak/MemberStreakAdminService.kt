package com.fillsa.admin.service.memberstreak

import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import com.fillsa.admin.common.dto.PageEnvelope
import java.time.LocalDate

@Service
class MemberStreakAdminService(
    private val memberStreakAdminRepository: MemberStreakAdminQueryRepository,
) {

    @Transactional(readOnly = true)
    fun list(pageable: Pageable, keyword: String?): PageEnvelope<MemberStreakListItem> {
        val today = LocalDate.now()
        val normalizedKeyword = keyword?.takeIf { it.isNotBlank() }
        val page = if (isCurrentStreakSort(pageable)) {
            // 기본 정렬 · currentStreak 정렬은 화면 표시값(보정치) 기준 → 동률이면 마지막 작성일 최신순
            memberStreakAdminRepository.searchOrderByCurrentStreak(
                keyword = normalizedKeyword,
                today = today,
                yesterday = today.minusDays(1),
                pageable = PageRequest.of(pageable.pageNumber, pageable.pageSize),
            )
        } else {
            memberStreakAdminRepository.search(keyword = normalizedKeyword, pageable = pageable)
        }

        return PageEnvelope.from(page) { memberStreak -> MemberStreakListItem.from(memberStreak, today) }
    }

    @Transactional(readOnly = true)
    fun summary(): StreakSummaryResponse {
        val today = LocalDate.now()
        val yesterday = today.minusDays(1)

        return StreakSummaryResponse.from(
            maxStreak = memberStreakAdminRepository.findMaxStreak(),
            avgCurrentStreak = memberStreakAdminRepository.findAvgCurrentStreak(today, yesterday),
            todayWrittenCount = memberStreakAdminRepository.countByLastWrittenDate(today),
            over30Count = memberStreakAdminRepository.countOver30(today, yesterday),
        )
    }

    /** 정렬 미지정(기본) 이거나 currentStreak 로 정렬을 요청한 경우. */
    private fun isCurrentStreakSort(pageable: Pageable): Boolean =
        pageable.sort.isUnsorted || pageable.sort.getOrderFor("currentStreak") != null
}
