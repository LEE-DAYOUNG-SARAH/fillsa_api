-- 앱 최소/현재 버전을 OS 별로 관리한다. 앱은 X-App-Os(IOS/ANDROID) 헤더를 필수로 보낸다(없으면 1007).
-- ⚠️ 이 버전부터 X-App-Os 를 보내지 않는 구버전 앱은 전부 1007 — iOS·Android 새 버전 출시와 함께 배포한다.
-- 기존 1행(iOS 기준 값)은 IOS 로 전환하고, ANDROID 행을 추가한다.
ALTER TABLE app_versions
    ADD COLUMN OS_TYPE VARCHAR(10) NULL COMMENT 'OS (IOS, ANDROID)' AFTER APP_VERSION_SEQ;

UPDATE app_versions SET OS_TYPE = 'IOS';

-- Android 는 버전 체계가 달라 현재 버전을 운영 스토어 최신(1.0.38)으로 둔다. 최소 버전은 기존 값 그대로(배포 후 어드민에서 조정).
INSERT INTO app_versions (OS_TYPE, MIN_VERSION, NOW_VERSION)
SELECT 'ANDROID', MIN_VERSION, '1.0.38' FROM app_versions WHERE OS_TYPE = 'IOS' ORDER BY CREATED_AT DESC LIMIT 1;

ALTER TABLE app_versions
    MODIFY COLUMN OS_TYPE VARCHAR(10) NOT NULL COMMENT 'OS (IOS, ANDROID)',
    ADD UNIQUE KEY UK_APP_VERSIONS_OS_TYPE (OS_TYPE);

-- 팝업 노출 대상 OS. 앱의 X-App-Os 와 같거나 ALL 인 팝업만 나간다.
ALTER TABLE popups
    ADD COLUMN TARGET_OS VARCHAR(10) NOT NULL DEFAULT 'ALL' COMMENT '노출 대상 OS (ALL, IOS, ANDROID)' AFTER TARGET_VERSION;
