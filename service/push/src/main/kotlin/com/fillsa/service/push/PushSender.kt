package com.fillsa.service.push

import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseException
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingException
import com.google.firebase.messaging.MessagingErrorCode
import com.google.firebase.messaging.MulticastMessage
import com.google.firebase.messaging.Notification
import mu.KotlinLogging
import org.springframework.stereotype.Component

/**
 * FCM 발송기. iOS 는 Firebase 프로젝트에 APNs 키가 등록돼 있어야 FCM 토큰으로 전달된다.
 * 토큰별 결과를 그대로 돌려줄 뿐, 이력 저장·무효 토큰 정리는 [PushDispatcher] 가 한다.
 */
@Component
class PushSender {
    private val log = KotlinLogging.logger { }

    fun isEnabled(): Boolean = FirebaseApp.getApps().isNotEmpty()

    /**
     * 토큰 목록에 알림 발송 (500개 단위 배치).
     * @return 입력 순서와 같은 토큰별 결과. FCM 미설정이면 전부 실패(FCM_DISABLED).
     */
    fun send(title: String, body: String, tokens: List<String>): List<PushSendResult> {
        if (tokens.isEmpty()) return emptyList()
        if (!isEnabled()) {
            log.warn { "FirebaseApp 미초기화 — 푸시 발송 스킵 (대상 ${tokens.size}건)" }
            return tokens.map { PushSendResult.failure(it, FCM_DISABLED, "FCM 서비스 계정 미설정") }
        }

        val results = tokens.chunked(FCM_BATCH_SIZE).flatMap { batch -> sendBatch(title, body, batch) }

        results.filterNot { it.success }.forEach {
            log.warn { "푸시 발송 실패 [${it.errorCode}] ${it.errorMessage} token=${it.token.take(12)}…" }
        }
        log.info { "푸시 발송 완료: 성공 ${results.count { it.success }} / 전체 ${tokens.size}, 무효 토큰 ${results.count { it.invalidToken }}건" }
        return results
    }

    private fun sendBatch(title: String, body: String, batch: List<String>): List<PushSendResult> {
        val message = MulticastMessage.builder()
            .setNotification(Notification.builder().setTitle(title).setBody(body).build())
            .addAllTokens(batch)
            .build()

        val response = try {
            FirebaseMessaging.getInstance().sendEachForMulticast(message)
        } catch (e: FirebaseMessagingException) {
            // 배치 전체 실패(인증·네트워크 등) — 토큰 각각을 같은 원인으로 실패 처리하고 다음 배치는 계속 보낸다
            log.error(e) { "푸시 배치 발송 실패 (${batch.size}건)" }
            return batch.map { PushSendResult.failure(it, errorCodeOf(e), messageOf(e)) }
        }

        return response.responses.mapIndexed { i, r ->
            val token = batch[i]
            if (r.isSuccessful) {
                PushSendResult.success(token)
            } else {
                val e = r.exception
                val messagingCode = e?.messagingErrorCode
                PushSendResult.failure(
                    token = token,
                    errorCode = e?.let { errorCodeOf(it) } ?: UNKNOWN,
                    errorMessage = e?.let { messageOf(it) },
                    invalidToken = messagingCode == MessagingErrorCode.UNREGISTERED ||
                        messagingCode == MessagingErrorCode.INVALID_ARGUMENT,
                )
            }
        }
    }

    /** FCM 전용 코드가 없으면(null) 플랫폼 공통 코드로 대체 — 기존 로그가 [null] 로만 찍히던 원인 */
    private fun errorCodeOf(e: FirebaseException): String =
        (e as? FirebaseMessagingException)?.messagingErrorCode?.name
            ?: e.errorCode?.name
            ?: UNKNOWN

    /** 예외 메시지 + 근본 원인 메시지 (APNs 인증 실패 등은 원인 쪽에 담긴다) */
    private fun messageOf(e: Throwable): String {
        val root = generateSequence(e) { it.cause }.last()
        val message = listOfNotNull(e.message, root.takeIf { it !== e }?.message).distinct().joinToString(" / ")
        return message.take(MAX_ERROR_MESSAGE_LENGTH)
    }

    companion object {
        private const val FCM_BATCH_SIZE = 500
        private const val MAX_ERROR_MESSAGE_LENGTH = 500
        const val FCM_DISABLED = "FCM_DISABLED"
        const val UNKNOWN = "UNKNOWN"
    }
}

data class PushSendResult(
    val token: String,
    val success: Boolean,
    val errorCode: String? = null,
    val errorMessage: String? = null,
    /** UNREGISTERED / INVALID_ARGUMENT — 다음 발송부터 제외하도록 토큰을 정리한다 */
    val invalidToken: Boolean = false,
) {
    companion object {
        fun success(token: String) = PushSendResult(token = token, success = true)

        fun failure(token: String, errorCode: String, errorMessage: String?, invalidToken: Boolean = false) =
            PushSendResult(token, false, errorCode, errorMessage, invalidToken)
    }
}
