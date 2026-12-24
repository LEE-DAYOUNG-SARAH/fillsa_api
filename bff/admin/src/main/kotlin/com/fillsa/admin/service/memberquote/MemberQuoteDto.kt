package com.fillsa.admin.service.memberquote

import com.fillsa.admin.service.quote.QuoteResponse
import com.fillsa.service.member.MemberQuote
import java.time.LocalDate

data class MemberQuoteListItem(
    val memberQuoteSeq: Long,
    val memberSeq: Long,
    val nickname: String?,
    val quoteDate: LocalDate,
    val korQuote: String?,
    val typingYn: String,
    val imageYn: String,
    val likeYn: String,
    /** 오늘의 질문 답변 여부. 답변 내용은 어드민에 노출하지 않는다. */
    val answerYn: String,
    val completed: Boolean,
    val todayCompleted: Boolean,
) {
    companion object {
        fun from(memberQuote: MemberQuote): MemberQuoteListItem {
            val dailyQuote = memberQuote.dailyQuote
            return MemberQuoteListItem(
                memberQuoteSeq = memberQuote.memberQuoteSeq,
                memberSeq = memberQuote.member.memberSeq,
                nickname = memberQuote.member.nickname,
                quoteDate = dailyQuote.quoteDate,
                korQuote = dailyQuote.quote.korQuote,
                typingYn = memberQuote.getTypingYn(),
                imageYn = if (!memberQuote.imagePath.isNullOrEmpty()) "Y" else "N",
                likeYn = memberQuote.likeYn,
                answerYn = if (!memberQuote.answer.isNullOrBlank()) "Y" else "N",
                completed = memberQuote.completed,
                todayCompleted = memberQuote.todayCompleted,
            )
        }
    }
}

data class MemberQuoteDetailResponse(
    val memberQuoteSeq: Long,
    val memberSeq: Long,
    val nickname: String?,
    val quoteDate: LocalDate,
    val korQuote: String?,
    val typingYn: String,
    val imageYn: String,
    val likeYn: String,
    /** 오늘의 질문 답변 여부. 답변 내용은 어드민에 노출하지 않는다. */
    val answerYn: String,
    val completed: Boolean,
    val todayCompleted: Boolean,
    val typingKorQuote: String?,
    val typingEngQuote: String?,
    val memo: String?,
    val imagePath: String?,
    val quote: QuoteResponse,
) {
    companion object {
        fun from(memberQuote: MemberQuote, assignedCount: Int): MemberQuoteDetailResponse {
            val listItem = MemberQuoteListItem.from(memberQuote)
            return MemberQuoteDetailResponse(
                memberQuoteSeq = listItem.memberQuoteSeq,
                memberSeq = listItem.memberSeq,
                nickname = listItem.nickname,
                quoteDate = listItem.quoteDate,
                korQuote = listItem.korQuote,
                typingYn = listItem.typingYn,
                imageYn = listItem.imageYn,
                likeYn = listItem.likeYn,
                answerYn = listItem.answerYn,
                completed = listItem.completed,
                todayCompleted = listItem.todayCompleted,
                typingKorQuote = memberQuote.typingKorQuote,
                typingEngQuote = memberQuote.typingEngQuote,
                memo = memberQuote.memo,
                imagePath = memberQuote.imagePath,
                quote = QuoteResponse.from(memberQuote.dailyQuote.quote, assignedCount),
            )
        }
    }
}

/** 필사 기록 화면 상단 요약 — 해당 날짜에 필사 완료한 회원 수 / 오늘의 질문에 답변한 회원 수. */
data class MemberQuoteSummaryResponse(
    val date: LocalDate,
    val completedMemberCount: Long,
    val answeredMemberCount: Long,
) {
    companion object {
        fun of(date: LocalDate, completedMemberCount: Long, answeredMemberCount: Long) =
            MemberQuoteSummaryResponse(date, completedMemberCount, answeredMemberCount)
    }
}
