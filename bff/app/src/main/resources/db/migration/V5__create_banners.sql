-- 앱 홈 상단 배너. 앱에는 노출 기간 안의 활성 배너 중 가장 최근 등록된 1건만 나간다.
-- 신규 테이블 추가만 하는 무손실 변경. 구버전 코드는 이 테이블을 읽지 않으므로 배포 순서와 무관하다.
CREATE TABLE banners (
    BANNER_SEQ      BIGINT       NOT NULL AUTO_INCREMENT COMMENT '배너 일련번호',
    TITLE           VARCHAR(50)  NOT NULL COMMENT '배너 제목',
    IMAGE_URL       VARCHAR(500) NULL COMMENT '썸네일 이미지 URL',
    LINK_TYPE       VARCHAR(20)  NOT NULL DEFAULT 'NONE' COMMENT '탭 이동 종류(NONE, DEEPLINK, EXTERNAL)',
    LINK_URL        VARCHAR(500) NULL COMMENT '탭 이동 주소(딥링크 URI 또는 https URL)',
    START_DATE_TIME DATETIME(6)  NOT NULL COMMENT '노출 시작(한국 시간)',
    END_DATE_TIME   DATETIME(6)  NOT NULL COMMENT '노출 종료(한국 시간)',
    IS_ACTIVE       TINYINT(1)   NOT NULL DEFAULT 1 COMMENT '노출 여부',
    CREATED_AT      DATETIME(6)  NOT NULL COMMENT '등록 일시',
    UPDATED_AT      DATETIME(6)  NOT NULL COMMENT '수정 일시',
    PRIMARY KEY (BANNER_SEQ),
    KEY IDX_BANNERS_ACTIVE_PERIOD (IS_ACTIVE, START_DATE_TIME, END_DATE_TIME)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '앱 홈 배너';
