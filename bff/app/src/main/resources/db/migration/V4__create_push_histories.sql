-- 푸시 발송 이력 (09시 오늘의 문장 · 21시 미필사 재알림 · 어드민 수동 발송)
-- 신규 테이블 추가만 하는 무손실 변경. 구버전 코드는 이 테이블을 읽지 않으므로 배포 순서와 무관하다.
CREATE TABLE push_histories (
    PUSH_HISTORY_SEQ    BIGINT        NOT NULL AUTO_INCREMENT COMMENT '푸시 발송 이력 일련번호',
    PUSH_TYPE           VARCHAR(30)   NOT NULL COMMENT '발송 종류(DAILY_QUOTE, DAILY_REMINDER, MANUAL)',
    TARGET_TYPE         VARCHAR(20)   NOT NULL COMMENT '대상 종류(ALL, MEMBERS)',
    TITLE               VARCHAR(100)  NOT NULL COMMENT '제목',
    BODY                VARCHAR(1000) NOT NULL COMMENT '본문',
    TARGET_COUNT        INT           NOT NULL COMMENT '발송 토큰 수(중복 토큰 1회)',
    SUCCESS_COUNT       INT           NOT NULL COMMENT '성공 수',
    FAILURE_COUNT       INT           NOT NULL COMMENT '실패 수',
    INVALID_TOKEN_COUNT INT           NOT NULL COMMENT '무효 토큰으로 정리된 수',
    ADMIN_SEQ           BIGINT        NULL COMMENT '수동 발송한 관리자(스케줄 발송은 NULL)',
    CREATED_AT          DATETIME(6)   NOT NULL COMMENT '발송 일시',
    UPDATED_AT          DATETIME(6)   NOT NULL COMMENT '수정 일시',
    PRIMARY KEY (PUSH_HISTORY_SEQ),
    KEY IDX_PUSH_HISTORIES_CREATED_AT (CREATED_AT)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '푸시 발송 이력';

CREATE TABLE push_history_details (
    PUSH_HISTORY_DETAIL_SEQ BIGINT       NOT NULL AUTO_INCREMENT COMMENT '푸시 발송 결과 일련번호',
    PUSH_HISTORY_SEQ        BIGINT       NOT NULL COMMENT '푸시 발송 이력 일련번호',
    MEMBER_SEQ              BIGINT       NOT NULL COMMENT '대표 회원 일련번호(같은 토큰 중 최근 갱신 기기)',
    MEMBER_DEVICE_SEQ       BIGINT       NOT NULL COMMENT '대표 기기 일련번호',
    TOKEN_PREFIX            VARCHAR(12)  NOT NULL COMMENT '푸시 토큰 앞 12자리(원문 미저장)',
    SUCCESS_YN              CHAR(1)      NOT NULL COMMENT '발송 성공 여부',
    ERROR_CODE              VARCHAR(50)  NULL COMMENT 'FCM 에러 코드',
    ERROR_MESSAGE           VARCHAR(500) NULL COMMENT '실패 원인',
    CREATED_AT              DATETIME(6)  NOT NULL COMMENT '생성 일시',
    UPDATED_AT              DATETIME(6)  NOT NULL COMMENT '수정 일시',
    PRIMARY KEY (PUSH_HISTORY_DETAIL_SEQ),
    KEY IDX_PUSH_HISTORY_DETAILS_HISTORY (PUSH_HISTORY_SEQ)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '푸시 발송 결과(토큰별)';
