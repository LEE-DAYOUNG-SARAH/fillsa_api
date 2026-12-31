-- 배너 썸네일 이미지를 필수로 바꾼다. 적용 시점 운영 배너는 0건이라 기존 데이터 영향 없음.
ALTER TABLE banners
    MODIFY IMAGE_URL VARCHAR(500) NOT NULL COMMENT '썸네일 이미지 URL';
