# 백엔드 사전과제 연습용

## 개요

본 과제는 **결제 시스템**의 핵심 도메인을 다룹니다. 두 개의 문제로 구성되어 있으며, 각각 독립적으로 구현할 수 있���니다.

| 문제 | 주제 | 핵심 키워드 |
|------|------|------------|
| 문제 1 | 결제 승인/취소 API | 멱등성, 동시성 제어, INSERT-ONLY 원장 |
| 문제 2 | 정산 처리 및 데이터 정합성 | 수수료 계산, 계약 스냅샷, 상태 기반 재처리 |

## 기술 스택

- Java 21, Spring Boot 3.4, Spring MVC, Spring Data JPA
- H2 Database (In-Memory)
- Gradle

## 서버 구동

```bash
./gradlew bootRun
```

- 서버 포트: `8080`
- H2 Web Console: http://localhost:8080/h2-console
  - JDBC URL: `jdbc:h2:mem:testdb`
  - User: `sa` / Password: `1234`

## 프로젝트 구조

```
src/main/java/.../
├── TossAssignmentPracticeApplication.java
├── payment/                    # 문제 1: 결제
│   ├── entity/                 # Payment, PaymentEvent (INSERT-ONLY 원장)
│   ├── repository/
│   ├── service/PaymentService  # ← TODO (1-3, 1-4) 구현
│   ├── controller/
│   ��── dto/
│   └── exception/
└── settlement/                 # 문제 2: 정산
    ├── entity/                 # Settlement, MerchantContract
    ├── repository/
    ├── service/SettlementService  # ← TODO (2-1, 2-2, 2-3) 구현
    ├── controller/
    └── dto/
```

## 구현할 TODO 목록

### 문제 1: 결제 승인/취소 (4개)

| TODO | 파일 | 설명 |
|------|------|------|
| 1-1 | `Payment.java` | `approve()` - 결제 승인 상태 전이 |
| 1-2 | `Payment.java` | `cancel()` - 결제 취소 + 잔액 차감 |
| 1-3 | `PaymentService.java` | `approve()` - 멱등성 보장 결제 승인 |
| 1-4 | `PaymentService.java` | `cancel()` - 동시성 안전한 결제 취소 |

### 문제 2: 정산 처리 (3��)

| TODO | 파일 | 설명 |
|------|------|------|
| 2-1 | `SettlementService.java` | `processSettlement()` - 정산 실행 |
| 2-2 | `SettlementService.java` | `retryFailedSettlements()` - 실패 건 ��처리 |
| 2-3 | `SettlementService.java` | `getMerchantSummary()` - 가맹점 정산 요약 |

## 평가 기준

- **정확성**: 요구사항대로 동작하는가
- **동시성 안전성**: 동시 요청에서 데이터 정합성이 보장되는가
- **코드 품질**: 도메인 모델링, 예외 처리, 가독성
- **설계 의도**: 왜 이렇게 구현했는지 설명할 수 있는가

## 테스트 실행

```bash
./gradlew test
```

## API 테스트

`curl/` 폴더에 API별 curl 명령어가 있습니다.

## 제한 시간

**5시간**

## 주의사항

- 컴파일되지 않거나 서버가 구동되지 않으면 0점 처리됩니다.
- `// TODO` 주석이 있는 부분을 구현하세요.
- 각 문제의 상세 요구사항은 `question/question1/README.md`, `question/question2/README.md`를 참고하세요.
- 기존에 작성된 코드(Entity, DTO, Controller 등)의 구조를 최대한 유지하세요.
- 필요하다면 클래스를 추가하거나 기존 코드를 수정할 수 있습니다.
