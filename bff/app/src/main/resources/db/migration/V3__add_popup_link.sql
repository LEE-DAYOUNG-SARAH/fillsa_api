-- 팝업 이미지 탭 시 이동 링크 (내부 딥링크 / 외부 URL)
-- 기존 팝업은 기본값 NONE 으로 채워져 지금과 동일하게 동작한다(이동 없음).
-- 컬럼 추가만 하는 무손실 변경. 구버전 코드는 새 컬럼을 읽지 않으므로 배포 순서와 무관하다.
ALTER TABLE popups
    ADD COLUMN LINK_TYPE VARCHAR(20) NOT NULL DEFAULT 'NONE' COMMENT '팝업 탭 이동 종류(NONE, DEEPLINK, EXTERNAL)',
    ADD COLUMN LINK_URL VARCHAR(500) NULL COMMENT '팝업 탭 이동 주소(딥링크 URI 또는 https URL)';
