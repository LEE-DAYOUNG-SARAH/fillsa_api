# 마이그레이션: 오늘의 질문 답변 최대 길이 200 → 1000자

## 변경
`member_quotes.answer` 를 `VARCHAR(200)` → `VARCHAR(1000)` 으로 늘린다.
Flyway 스크립트 `bff/app/src/main/resources/db/migration/V2__expand_member_quote_answer_length.sql` 가 정본이다.
**Flyway 도입 후 첫 실제 마이그레이션이다.**

```sql
ALTER TABLE member_quotes
    MODIFY COLUMN answer VARCHAR(1000) NULL COMMENT '오늘의 질문 답변';
```

- TiDB 에서 VARCHAR 길이 **확장**은 lossless 변경이라 데이터 재작성 없이 메타데이터만 바뀐다.
- 기존 데이터(200자 이하)는 그대로 유효하다.

## 함께 바뀐 코드
| 대상 | 내용 |
|---|---|
| `MemberQuote.answer` | `@Column(length = 1000)` |
| `AnswerRequest.MAX_LENGTH` | `1000` (서버 검증, Swagger 설명) |
| `POST /api/v2/member-quotes/{dailyQuoteSeq}/answer` | 경로·응답 스키마 불변, 허용 길이만 확대 |

## 적용 순서
Flyway 가 기동 시 먼저 실행하므로 별도 수동 DDL 은 없다.
컬럼 확장 → 코드 순서가 자동 보장되며, 구 코드(200자 검증)와도 호환된다.

## 배포 후 확인
```sql
SELECT version, description, success FROM flyway_schema_history ORDER BY installed_rank;
-- 1 BASELINE, 2 expand member quote answer length (success=1)

SHOW CREATE TABLE member_quotes;  -- answer varchar(1000)
```

## 롤백
코드만 되돌리면 된다(컬럼이 넓은 상태는 무해). 컬럼을 줄이는 변경은
1000자 답변이 이미 있으면 실패·절단 위험이 있으므로 하지 않는다.
이미 적용된 V2 파일은 수정하지 않는다(`validate-on-migrate: true`).

## 클라이언트
iOS/AOS 입력창 글자 수 제한도 1000 으로 올려야 사용자가 체감한다.
서버는 `String.length`(UTF-16 단위)로 세므로 이모지는 2자로 계산된다.
