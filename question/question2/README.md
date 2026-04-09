# 문제 2: 정산 처리 및 데이터 정합성

## 배경

정산이란 **고객이 결제한 금액에서 수수료를 차감하고 가맹점에게 지급하는 과정**입니다.

토스페이먼츠에서 정산 시스템은 다음과 같은 특성을 가집니다:

- **개별 거래 단위 처리**: 결제 이벤트 하나하나를 개별 정산 레코드로 관리합니다. 집계(SUM)된 데이터만 저장하면 문제 발생 시 원인을 추적할 수 없습니다.
- **계약 스냅샷**: 정산 시점의 수수료율을 함께 저장합니다. 나중에 계약이 변경되어도, 당시 어떤 조건으로 정산했는지 알 수 있어야 합니다.
- **상태 기반 재처리**: 전체를 다시 처리하는 대신, 실패한 건만 선별적으로 재처리합니다.

## 구현할 내용

아래 `// TODO`가 표시된 3개 항목을 구현하세요.

### TODO 2-1: `SettlementService.processSettlement()` (정산 실행)

**파일**: `settlement/service/SettlementService.java`

미정산 PaymentEvent를 찾아 정산 데이터를 생성합니다.

```
전체 PaymentEvent 조회
    ↓
각 이벤트에 대해:
    ├─ 이미 정산됨? → 건너뜀
    ├─ 가맹점 계약 조회
    │   └─ 계약 없음? → 건너뜀 (로그 출력)
    ├─ 수수료 계산
    │   ├─ 수수료 = 거래금액 × 수수료율 (절삭)
    │   ├─ 부가세 = vatIncluded ? 수수료 × 0.1 (절삭) : 0
    │   └─ 정산금액 = 거래금액 - 수수료 - 부가세
    ├─ Settlement 저장 (COMPLETED)
    └─ 예외 발생 시 → Settlement 저장 (FAILED)
```

**수수료 계산 예시**:

| 가맹점 | 거래금액 | 수수료율 | VAT포함 | 수수료 | 부가세 | 정산금액 |
|--------|---------|---------|--------|--------|--------|---------|
| merchant_001 | 50,000원 | 3.5% | O | 1,750원 | 175원 | 48,075원 |
| merchant_003 | 30,000원 | 3.0% | X | 900원 | 0원 | 29,100원 |
| merchant_004 | 15,700원 | 4.0% | O | 628원 | 62원 | 15,010원 |

> 소수점 이하 절삭: `BigDecimal.setScale(0, RoundingMode.DOWN)`

### TODO 2-2: `SettlementService.retryFailedSettlements()` (실패 건 재처리)

**파일**: `settlement/service/SettlementService.java`

FAILED 상태인 정산 건을 찾아 재계산합니다.

```
FAILED 상태 Settlement 조회
    ↓
각 건에 대해:
    ├─ 원본 PaymentEvent 조회
    ├─ 최신 가맹점 계약으로 수수료 재계산
    ├─ Settlement 금액 업데이트 + COMPLETED로 변경
    └─ 예외 시 → FAILED 유지
```

**주의**: Settlement 엔티티에 재계산 결과를 반영하는 메서드가 없습니다. 필요하다면 엔티티에 메서드를 추가하세요.

### TODO 2-3: `SettlementService.getMerchantSummary()` (가맹점 정산 요약)

**파일**: `settlement/service/SettlementService.java`

가맹점별 기간 내 정산 내역을 집계합니다.

- COMPLETED 상태인 건만 집계에 포함합니다.
- 각 필드의 합계를 계산하여 `MerchantSettlementSummary`를 구성합니다.

## 평가 포인트

| 항목 | 설명 |
|------|------|
| 수수료 계산 정확성 | BigDecimal 연산이 정확한가, 소수점 처리가 올바른가 |
| 계약 스냅샷 | 정산 시점의 수수료율이 Settlement에 기록되는가 |
| 중복 처리 방지 | 같은 PaymentEvent가 두 번 정산되지 않는가 |
| 상태 기반 재처리 | 실패 건만 선별적으로 재처리하는가 |
| 부분 실패 허용 | 하나의 이벤트 실패가 전체 배치를 중단시키지 않는가 |
| 집계 정확성 | 가맹점 요약의 합계가 개별 건의 합과 일치하는가 |

## 테스트 시나리오

구현 후 아래 시나리오가 정상 동작하는지 확인하세요.

### 시나리오 A: 기본 정산 흐름

```
1. 결제 승인 3건 (merchant_001에 50,000 / merchant_002에 30,000 / merchant_003에 20,000)
2. POST /api/v1/settlements/process 호출
3. H2 Console에서 settlement 테이블 확인:
   - 3건의 정산 레코드가 COMPLETED 상태로 생성
   - merchant_001: 수수료 1,750 + 부가세 175 = 정산금액 48,075
   - merchant_002: 수수료 750 + 부가세 75 = 정산금액 29,175
   - merchant_003: 수수료 600 + 부가세 0 = 정산금액 19,400
```

### 시나리오 B: 중복 정산 방지

```
1. 시나리오 A 이후 다시 POST /api/v1/settlements/process 호출
2. 새로운 정산 레코드가 생성되지 않아야 함 (processedCount: 0)
```

### 시나리오 C: 취소 건 정산

```
1. merchant_001의 50,000원 결제를 20,000원 부분 취소
2. POST /api/v1/settlements/process 호출
3. 취소 이벤트에 대한 정산 레코드 확인:
   - 거래금액: 20,000 (취소 금액)
   - 수수료: 700 (20,000 × 3.5%)
   - 부가세: 70 (700 × 10%)
   - 정산금액: 19,230 (20,000 - 700 - 70)
```

### 시나리오 D: 실패 건 재처리

```
1. 계약이 없는 가맹점(merchant_999)으로 결제 승인
2. POST /api/v1/settlements/process → 해당 건은 건너뜀 (또는 FAILED)
3. merchant_contract에 merchant_999 계약 추가 (H2 Console에서 직접 INSERT)
4. POST /api/v1/settlements/retry → FAILED 건이 재처리되어 COMPLETED로 변경
```

### 시나리오 E: 정산 요약 조회

```
1. 시나리오 A~C 실행 후
2. GET /api/v1/settlements/merchants/merchant_001/summary?from=2024-01-01&to=2024-12-31
3. 응답에서 totalCount, totalSettlementAmount 등이 정확한지 확인
```

## 보너스 (선택)

시간이 남으면 다음을 추가로 고려해 보세요:

- 정산 처리 성능을 높이기 위해 Bulk 조회/저장을 적용할 수 있는가?
  - 예: 가맹점 계약을 건별로 조회하지 않고 한 번에 조회하여 Map으로 캐싱
- 취소 이벤트의 정산금액은 음수(-) 로 기록하는 것이 맞을까, 양수(+)로 기록하는 것이 맞을까?
  - 가맹점 정산 요약에서 취소 건이 어떻게 반영되어야 하는지 고민해 보세요.
