# 문제 1: 결제 승인/취소 API

## 배경


가맹점의 결제 요청을 처리하는 PG(Payment Gateway) 서비스입니다.
결제 시스템에서 가장 중요한 것은 **데이터 정합성**과 **멱등성**입니다.

- 정합성: 동시에 여러 취소 요청이 들어와도 잔액이 음수가 되거나 초과 취소가 발생하면 안 됩니다.
- 멱등성: 네트워크 오류 등으로 같은 요청이 재전송될 수 있으므로, 동일한 요청은 한 번만 처리되어야 합니다.
- INSERT-ONLY 원장: 결제 승인/취소 이력은 `PaymentEvent` 테이블에 INSERT로만 기록합니다. UPDATE로 이력을 덮어쓰지 않습니다.

## 구현할 내용

아래 `// TODO` 4개를 구현합니다.

### TODO 1-1: `Payment.approve()`

파일: `payment/entity/Payment.java`

- `READY` 상태에서만 `APPROVED`로 전이합니다.
- 그 외 상태에서 호출되면 예외를 발생시킵니다.

### TODO 1-2: `Payment.cancel(BigDecimal cancelAmount)`

파일: `payment/entity/Payment.java`

- `APPROVED` 또는 `PARTIAL_CANCELED` 상태에서만 취소할 수 있습니다.
- `cancelAmount` 만큼 `balanceAmount`를 차감합니다.
- 차감 후 `balanceAmount`가 `0`이면 `CANCELED`, `0`보다 크면 `PARTIAL_CANCELED`로 변경합니다.
- 아래 경우에는 예외를 발생시킵니다.
  - `cancelAmount <= 0`
  - `cancelAmount > balanceAmount`
  - 취소 불가능한 상태에서 취소 시도

### TODO 1-3: `PaymentService.approve()`

파일: `payment/service/PaymentService.java`

결제 승인 흐름:

```text
1. 동일한 idempotencyKey(APPROVAL) 요청이 이미 있으면 기존 결과 반환
2. orderId + merchantId 조합이 이미 존재하면 중복 주문 예외
3. Payment 생성 (paymentKey = "pay_" + UUID)
4. Payment.approve() 호출
5. PaymentEvent(APPROVAL) INSERT
6. PaymentResponse 반환
```

멱등성 구현 포인트:

- 같은 `idempotencyKey`로 재요청이 오면 새 결제를 만들지 않고 기존 결제 결과를 반환해야 합니다.
- 동시에 같은 `idempotencyKey`가 들어와도 최종적으로 한 번만 성공해야 합니다.

### TODO 1-4: `PaymentService.cancel()`

파일: `payment/service/PaymentService.java`

결제 취소 흐름:

```text
1. paymentKey로 Payment 조회
2. 동일한 idempotencyKey(CANCEL) 요청이 이미 있으면 현재 상태 반환
3. Payment.cancel(cancelAmount) 호출
4. PaymentEvent(CANCEL) INSERT
5. PaymentResponse 반환
```

동시성 구현 포인트:

- 같은 결제에 대해 동시에 여러 취소 요청이 들어올 수 있습니다.
- `Payment` 엔티티의 `@Version`을 이용한 낙관적 락을 고려합니다.
- 낙관적 락 충돌이 발생했을 때 재시도 또는 예외 처리 전략을 결정해야 합니다.

## 평가 포인트

| 항목 | 설명 |
|------|------|
| 멱등성 | 같은 `idempotencyKey` 재요청 시 동일 결과를 반환하는가 |
| 동시성 안전성 | 동시 취소 요청에서도 잔액이 음수가 되지 않는가 |
| INSERT-ONLY 원장 | `PaymentEvent`가 INSERT로만 기록되는가 |
| 상태 전이 | `Payment` 상태가 올바르게 전이되는가 |
| 예외 처리 | 비정상 입력과 경합 상황에 대해 적절히 응답하는가 |
| 도메인 모델링 | 비즈니스 로직이 엔티티에 적절히 캡슐화되어 있는가 |

## 테스트 시나리오

1. 정상 승인: 상태가 `APPROVED`가 되고 `PaymentEvent(APPROVAL)` 1건이 기록됩니다.
2. 승인 멱등성: 같은 `idempotencyKey`로 두 번 요청해도 결과가 동일하고 이벤트는 1건만 존재합니다.
3. 전체 취소: 50,000원 결제를 50,000원 취소하면 상태가 `CANCELED`, 잔액은 `0`이 됩니다.
4. 부분 취소: 50,000원 결제를 20,000원 취소하면 상태가 `PARTIAL_CANCELED`, 잔액은 `30,000`이 됩니다.
5. 부분 취소 후 전체 취소: 잔액 30,000원을 다시 취소하면 상태가 `CANCELED`가 됩니다.
6. 초과 취소 방지: 잔액보다 큰 금액을 취소하면 예외가 발생합니다.
7. 중복 주문 방지: 같은 `orderId + merchantId`로 두 번째 승인 요청 시 예외가 발생합니다.
8. 원장 확인: H2 Console에서 `payment_event` 테이블이 INSERT-ONLY로 사용되는지 확인합니다.

## curl로 수동 테스트하기

PowerShell에서는 `curl`이 `Invoke-WebRequest` 별칭으로 잡혀 있을 수 있으므로 `curl.exe`를 사용합니다.

서버 실행:

```powershell
.\gradlew.bat bootRun
```

1. 정상 승인

```powershell
curl.exe -X POST "http://localhost:8080/api/v1/payments/approve" -H "Content-Type: application/json" -d '{"orderId":"order_q1_001","merchantId":"merchant_001","payMethod":"CARD","amount":50000,"idempotencyKey":"idk_q1_approve_001"}'
```

응답의 `paymentKey` 값을 복사해서 아래 `{paymentKey}` 자리에 넣습니다.

2. 승인 멱등성 확인

같은 `idempotencyKey`로 다시 요청하면 새 결제가 아니라 기존 결과가 반환되어야 합니다.

```powershell
curl.exe -X POST "http://localhost:8080/api/v1/payments/approve" -H "Content-Type: application/json" -d '{"orderId":"order_q1_001","merchantId":"merchant_001","payMethod":"CARD","amount":50000,"idempotencyKey":"idk_q1_approve_001"}'
```

3. 중복 주문 확인

같은 `orderId + merchantId`에 다른 `idempotencyKey`를 보내면 중복 주문 예외가 나와야 합니다.

```powershell
curl.exe -X POST "http://localhost:8080/api/v1/payments/approve" -H "Content-Type: application/json" -d '{"orderId":"order_q1_001","merchantId":"merchant_001","payMethod":"CARD","amount":50000,"idempotencyKey":"idk_q1_approve_002"}'
```

4. 결제 조회

```powershell
curl.exe "http://localhost:8080/api/v1/payments/{paymentKey}"
```

5. 부분 취소

```powershell
curl.exe -X POST "http://localhost:8080/api/v1/payments/{paymentKey}/cancel" -H "Content-Type: application/json" -d '{"cancelReason":"partial cancel","cancelAmount":20000,"idempotencyKey":"idk_q1_cancel_001"}'
```

6. 취소 멱등성 확인

같은 취소 요청을 같은 `idempotencyKey`로 다시 보내면 현재 상태를 그대로 반환해야 합니다.

```powershell
curl.exe -X POST "http://localhost:8080/api/v1/payments/{paymentKey}/cancel" -H "Content-Type: application/json" -d '{"cancelReason":"partial cancel","cancelAmount":20000,"idempotencyKey":"idk_q1_cancel_001"}'
```

7. 나머지 금액 전체 취소

```powershell
curl.exe -X POST "http://localhost:8080/api/v1/payments/{paymentKey}/cancel" -H "Content-Type: application/json" -d '{"cancelReason":"full cancel","cancelAmount":30000,"idempotencyKey":"idk_q1_cancel_002"}'
```

8. 초과 취소 방지 확인

잔액이 0이거나 잔액보다 큰 금액을 취소하면 예외가 나와야 합니다.

```powershell
curl.exe -X POST "http://localhost:8080/api/v1/payments/{paymentKey}/cancel" -H "Content-Type: application/json" -d '{"cancelReason":"over cancel","cancelAmount":1000,"idempotencyKey":"idk_q1_cancel_003"}'
```
