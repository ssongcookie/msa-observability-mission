# 장애 보고서

**보고일시**: 2026-08-20
**작성자**: 송국희
**심각도**: Critical

---

## 1. 장애 개요

- **발생 시각**: 15:01
- **영향 범위**: 주문 결제가 실패해서 재고까지 도달하지 못했다.
- **장애 등급**: Critical

---

## 2. 장애 원인

payment-service의 `POST /api/payments/process` 구간에서 외부 결제 API가 응답하지 않아 3초 대기가 발생했고, 서비스가 타임아웃되어 500이 되었다.
지연은 약 30%, 에러는 약 10% 확률로 간헐적으로 발생했다.

---

## 3. 모니터링 데이터 분석

- **Metrics**:
- payment p95가 약 3.1초로 튐, 에러율 최대 약 12%
- 근거: `mission2_grafana.png`

- **Tracing**:
- 병목 서비스 / 구간: payment-service `POST /api/payments/process`
- 소요 시간: 약 3.0초 (전체 3.024s 중 payment가 3.005s 차지)
- TraceID: `6a8716bf7dba5b15b28550280a28076a`
- 근거: `mission1_tracing.png`

- **Logging**:
- 에러 발생 서비스: payment-service
- 에러 메시지: `Payment gateway timeout - External payment API not responding`
- 같은 TraceID로 order → payment 로그가 하나로 이어지고, payment에서 실패해 inventory 로그는 남지 않았다.

```
2026-08-20 15:01:19 INFO  [6a8716.../b28550280a28076a] OrderController - Order received - OrderId: 1628f38b...
2026-08-20 15:01:19 INFO  [6a8716.../b28550280a28076a] OrderController - Calling Payment Service
2026-08-20 15:01:19 INFO  [6a8716.../228142edb75c239f] PaymentController - Payment processing started
2026-08-20 15:01:19 WARN  [6a8716.../228142edb75c239f] PaymentController - SLOW PAYMENT PROCESSING - Sleeping 3 seconds...
2026-08-20 15:01:22 ERROR [6a8716.../228142edb75c239f] PaymentController - PAYMENT GATEWAY TIMEOUT
2026-08-20 15:01:22 ERROR [6a8716.../228142edb75c239f] PaymentController - Payment failed - Error: Payment gateway timeout - External payment API not responding
2026-08-20 15:01:22 ERROR [6a8716.../b28550280a28076a] OrderController - Order failed - Error: 500 Internal Server Error
```

---

## 4. 재발 방지 대책

1. 3회까지 재시도 정책을 도입하고, 타임아웃 값을 줄여 회로 차단기(Circuit Breaker)로 빠르게 실패 처리한다.
2. 외부 PG 이중화나 대체 경로를 도입해서 사용자가 장애를 느끼지 못하게 한다.
3. 알람 임계치를 설정하여 빠르게 모니터링한다.

---

## 5. 학습한 점

Metrics로 이상을 감지하고, Traces로 어느 구간인지 좁히고, Logs로 원인을 확정했다. 
모니터링 도구로 빠르게 에러 현상을 찾아낼 수 있는 과정은 실무에서 정말 중요할 것 같다. 
빠르게 이상을 감지하고, 어떤 서비스에서 어떤 에러가 발생했는지 원인을 파악해 신속하게 대처할 수 있을 것 같다.
