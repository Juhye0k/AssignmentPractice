# 결제 API curl 명령어

## 1. 결제 승인

```bash
curl -X POST http://localhost:8080/api/v1/payments/approve \
  -H "Content-Type: application/json" \
  -d '{
    "orderId": "order_20240101_001",
    "merchantId": "merchant_001",
    "payMethod": "CARD",
    "amount": 50000,
    "idempotencyKey": "idk_approve_001"
  }'
```

## 2. 결제 조회

```bash
curl http://localhost:8080/api/v1/payments/{paymentKey}
```

## 3. 결제 전체 취소

```bash
curl -X POST http://localhost:8080/api/v1/payments/{paymentKey}/cancel \
  -H "Content-Type: application/json" \
  -d '{
    "cancelReason": "고객 변심",
    "cancelAmount": 50000,
    "idempotencyKey": "idk_cancel_001"
  }'
```

## 4. 결제 부분 취소

```bash
curl -X POST http://localhost:8080/api/v1/payments/{paymentKey}/cancel \
  -H "Content-Type: application/json" \
  -d '{
    "cancelReason": "일부 상품 반품",
    "cancelAmount": 20000,
    "idempotencyKey": "idk_cancel_002"
  }'
```

## 5. 멱등성 테스트 (같은 idempotencyKey로 재요청)

```bash
# 동일한 idempotencyKey로 다시 승인 요청 -> 기존 결과 반환되어야 함
curl -X POST http://localhost:8080/api/v1/payments/approve \
  -H "Content-Type: application/json" \
  -d '{
    "orderId": "order_20240101_001",
    "merchantId": "merchant_001",
    "payMethod": "CARD",
    "amount": 50000,
    "idempotencyKey": "idk_approve_001"
  }'
```
