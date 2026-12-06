-- 오늘의 질문 답변 최대 길이 200 → 1000자
-- VARCHAR 길이 확장은 TiDB 에서 메타데이터만 바뀌는 무손실 변경(데이터 재작성 없음)이다.
-- 배경: docs/migration/2026-12-member-quotes-answer-1000.md
ALTER TABLE member_quotes
    MODIFY COLUMN answer VARCHAR(1000) NULL COMMENT '오늘의 질문 답변';
