# 정산 API curl 명령어

## 1. 정산 실행

```bash
curl -X POST http://localhost:8080/api/v1/settlements/process
```

## 2. 실패 건 재처리

```bash
curl -X POST http://localhost:8080/api/v1/settlements/retry
```

## 3. 가맹점별 정산 요약 조회

```bash
curl "http://localhost:8080/api/v1/settlements/merchants/merchant_001/summary?from=2024-01-01&to=2024-12-31"
```
