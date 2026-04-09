# 문제 1: 결제 승인/취소 API

## 배경

토스페이먼츠는 가맹점의 결제 요청을 처리하는 PG(Payment Gateway) 서비스입니다.
결제 시스템에서 가장 중요한 것은 **데이터 정합성**과 **멱등성**입니다.

- **정합성**: 동시에 여러 취소 요청이 들어와도, 잔액이 음수가 되거나 이중 취소가 발생하면 안 됩니다.
- **멱등성**: 네트워크 오류 등으로 같은 요청이 재전송될 수 있습니다. 동일한 요청은 한 번만 처리되어야 합니다.
- **INSERT-ONLY 원장**: 결제의 모든 이력(승인, 취소)은 PaymentEvent 테이블에 INSERT로만 기록합니다. UPDATE는 하지 않습니다. 이를 통해 데드락을 방지하고, 감사 추적이 가능합니다.

## 구현할 내용

아래 `// TODO` 가 표시된 4개 항목을 구현하세요.

### TODO 1-1: `Payment.approve()` (엔티티 메서드)

**파일**: `payment/entity/Payment.java`

- READY 상태에서만 APPROVED로 전환할 수 있습니다.
- 그 외 상태에서 호출하면 예외를 발생시킵니다.

### TODO 1-2: `Payment.cancel(BigDecimal cancelAmount)` (엔티티 메서드)

**파일**: `payment/entity/Payment.java`

- APPROVED 또는 PARTIAL_CANCELED 상태에서만 취소할 수 있습니다.
- `cancelAmount`만큼 `balanceAmount`를 차감합니다.
- `balanceAmount`가 0이 되면 CANCELED, 0보다 크면 PARTIAL_CANCELED로 상태를 변경합니다.
- 유효성 검증:
  - `cancelAmount`가 0 이하이면 예외
  - `cancelAmount`가 `balanceAmount`보다 크면 예외
  - 취소 불가능한 상태이면 예외

### TODO 1-3: `PaymentService.approve()` (서비스 메서드)

**파일**: `payment/service/PaymentService.java`

결제 승인 흐름:
```
1. 멱등키 중복 확인 → 이미 있으면 기존 결과 반환
2. orderId + merchantId 중복 확인 → 중복이면 예외
3. Payment 생성 (paymentKey = "pay_" + UUID)
4. Payment.approve() 호출
5. PaymentEvent(APPROVAL) 저장
6. PaymentResponse 반환
```

**멱등성 구현 포인트**:
- 동일한 `idempotencyKey`로 재요청 시, 새 결제를 만들지 않고 기존 결제를 찾아 반환합니다.
- 동시에 같은 `idempotencyKey`가 들어올 경우 하나만 성공해야 합니다.

### TODO 1-4: `PaymentService.cancel()` (서비스 메서드)

**파일**: `payment/service/PaymentService.java`

결제 취소 흐름:
```
1. paymentKey로 Payment 조회
2. 멱등키 중복 확인 → 이미 있으면 현재 상태 반환
3. Payment.cancel(cancelAmount) 호출
4. PaymentEvent(CANCEL) 저장
5. PaymentResponse 반환
```

**동시성 제어 포인트**:
- 같은 결제에 대해 동시에 취소 요청이 들어올 수 있습니다.
- Payment 엔티티에 `@Version`이 선언되어 있습니다 (낙관적 락).
- `OptimisticLockException`이 발생하면 어떻게 처리할지 고민하세요.

## 평가 포인트

| 항목 | 설명 |
|------|------|
| 멱등성 | 같은 idempotencyKey로 재요청 시 동일한 결과가 반환되는가 |
| 동시성 안전성 | 동시 취소 시 잔액이 음수가 되지 않는가 |
| INSERT-ONLY 원장 | PaymentEvent가 INSERT로만 기록되는가 |
| 상태 전이 | Payment의 상태가 올바르게 변경되는가 |
| 예외 처리 | 비정상 입력에 대해 적절한 에러 응답을 반환하는가 |
| 도메인 모델링 | 비즈니스 로직이 엔티티에 적절히 캡슐화되어 있는가 |

## 테스트 시나리오

구현 후 아래 시나리오가 정상 동작하는지 확인하세요.

1. **정상 승인**: 결제 승인 후 상태가 APPROVED, PaymentEvent APPROVAL 기록 확인
2. **멱등 승인**: 같은 idempotencyKey로 2번 요청 → 결과 동일, PaymentEvent 1건만 존재
3. **전체 취소**: 50,000원 승인 후 50,000원 취소 → 상태 CANCELED, 잔액 0
4. **부분 취소**: 50,000원 승인 → 20,000원 취소 → 상태 PARTIAL_CANCELED, 잔액 30,000
5. **부분 취소 후 나머지 취소**: 잔액 30,000 → 30,000원 취소 → 상태 CANCELED
6. **초과 취소 방지**: 잔액보다 큰 금액 취소 시도 → 에러
7. **중복 주문 방지**: 같은 orderId + merchantId로 2번 승인 시도 → 에러
8. **H2 Console에서 확인**: payment_event 테이블에 INSERT만 존재하고 UPDATE가 없는지 확인
