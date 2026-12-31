-- 앱 최소/현재 버전을 OS 별로 관리한다. 앱은 X-App-Os(IOS/ANDROID) 헤더로 OS 를 보낸다.
-- 헤더를 보내지 않는 구버전 앱은 LEGACY 행으로 검사한다(기존 1행을 LEGACY 로 전환).
-- 배포 직후 세 행의 최소 버전이 같으므로 차단 대상은 배포 전과 동일하다.
ALTER TABLE app_versions
    ADD COLUMN OS_TYPE VARCHAR(10) NULL COMMENT 'OS (IOS, ANDROID, LEGACY=X-App-Os 미전송 구버전)' AFTER APP_VERSION_SEQ;

UPDATE app_versions SET OS_TYPE = 'LEGACY';

INSERT INTO app_versions (OS_TYPE, MIN_VERSION, NOW_VERSION)
SELECT 'IOS', MIN_VERSION, NOW_VERSION FROM app_versions WHERE OS_TYPE = 'LEGACY' ORDER BY CREATED_AT DESC LIMIT 1;

-- Android 현재 버전은 iOS 와 체계가 달라 운영 스토어 최신(1.0.38)으로 둔다. 최소 버전은 기존 값 그대로.
INSERT INTO app_versions (OS_TYPE, MIN_VERSION, NOW_VERSION)
SELECT 'ANDROID', MIN_VERSION, '1.0.38' FROM app_versions WHERE OS_TYPE = 'LEGACY' ORDER BY CREATED_AT DESC LIMIT 1;

ALTER TABLE app_versions
    MODIFY COLUMN OS_TYPE VARCHAR(10) NOT NULL COMMENT 'OS (IOS, ANDROID, LEGACY=X-App-Os 미전송 구버전)',
    ADD UNIQUE KEY UK_APP_VERSIONS_OS_TYPE (OS_TYPE);

-- 팝업 노출 대상 OS. X-App-Os 를 보내지 않는 구버전 앱은 ALL 팝업만 받는다.
ALTER TABLE popups
    ADD COLUMN TARGET_OS VARCHAR(10) NOT NULL DEFAULT 'ALL' COMMENT '노출 대상 OS (ALL, IOS, ANDROID)' AFTER TARGET_VERSION;
