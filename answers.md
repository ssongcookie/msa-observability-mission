# MSA 모니터링 실습 과제 제출물

**제출자**: 송국희
**제출일**: 2026-08-21

---

## 📊 Mission 1: Tracing으로 병목 구간 파악

### 1-1. Zipkin Trace 스크린샷
![Zipkin Trace](./mission1_tracing.png)

### 1-2. 분석 결과

**병목이 발생한 서비스명**:
```
payment-service
```

**병목이 발생한 메서드/구간**:
```
POST /api/payments/process (PaymentController)
```

**평균 소요 시간**:
```
3,005ms (해당 Trace 기준 - 전체 3,024ms 중 payment 구간이 차지)
```

**TraceId**:
```
6a8716bf7dba5b15b28550280a28076a
```

**추가 관찰 사항**:
```
- payment 실패 시 흐름이 멈춰 inventory-service까지 도달하지 못함 (Trace: Services 2, Spans 3)
- payment 스팬이 전체 Trace 시간의 대부분(3,005 / 3,024ms)을 차지
- 3초 지연은 약 30% 확률로 간헐적 발생
  (Trace 1건으로는 비율을 알 수 없어 코드 확인으로 도출:
   PaymentController.java:34 `random.nextInt(100) < 30`)
```

---

## 📈 Mission 2: 메트릭으로 시스템 상태 시각화

### 2-1. Grafana 대시보드 스크린샷
![Grafana Dashboard](./mission2_grafana.png)

### 2-2. 관찰 결과

**정상 상태에서의 평균 RPS**:
```
약 0.8 req/s (0.5초 간격 부하 기준)
```

**P95 응답 시간**:
```
지연 발생 시 약 3,100ms
```

**에러율**:
```
최대 약 12%, 평균 5~8% (심어진 에러 확률 10%와 일치)
```

**대시보드 구성 내용**:
```
패널 1: 초당 요청 수 (RPS)
- Query: sum by (application) (rate(http_server_requests_seconds_count[1m]))

패널 2: 응답 시간 (P95)
- Query: histogram_quantile(0.95, sum by (le, application) (rate(http_server_requests_seconds_bucket[1m])))

패널 3: 에러율 (%)
- Query: sum(rate(http_server_requests_seconds_count{status=~"5.."}[1m])) / sum(rate(http_server_requests_seconds_count[1m])) * 100
```

---

## 🔍 Mission 3: 로그로 에러의 근본 원인 찾기

### 3-1. 에러 정보

**TraceId**:
```
6a8716bf7dba5b15b28550280a28076a
```

**에러 발생 서비스**:
```
payment-service
```

### 3-2. 에러 메시지 전문

```
2026-08-20 15:01:19 INFO  [6a8716.../b28550280a28076a] OrderController - Order received - OrderId: 1628f38b...
2026-08-20 15:01:19 INFO  [6a8716.../b28550280a28076a] OrderController - Calling Payment Service
2026-08-20 15:01:19 INFO  [6a8716.../228142edb75c239f] PaymentController - Payment processing started
2026-08-20 15:01:19 WARN  [6a8716.../228142edb75c239f] PaymentController - SLOW PAYMENT PROCESSING - Sleeping 3 seconds...
2026-08-20 15:01:22 ERROR [6a8716.../228142edb75c239f] PaymentController - PAYMENT GATEWAY TIMEOUT
2026-08-20 15:01:22 ERROR [6a8716.../228142edb75c239f] PaymentController - Payment failed - Error: Payment gateway timeout - External payment API not responding
2026-08-20 15:01:22 ERROR [6a8716.../b28550280a28076a] OrderController - Order failed - Error: 500 Internal Server Error
```

### 3-3. 근본 원인 분석 (300자 이내)

```
payment-service의 PaymentController에서 외부 결제 게이트웨이 API를 호출할 때 응답이 없어서 3초를 대기한 뒤 타임아웃이 발생했다. 
로그를 보면 INFO(결제 시작) → WARN(3초 지연) → ERROR(게이트웨이 타임아웃) → ERROR(결제 실패) 순으로 찍혔고, 같은 TraceId로 order → payment 로그가 하나로 이어진다. 
payment에서 500이 발생해 inventory 단계까지는 도달하지 못했다. 지연은 약 30%, 에러는 약 10% 확률로 간헐적으로 발생했다.
```

---

## 🏆 Mission 4: 장애 보고서

# 장애 보고서

**보고일시**: 2026-08-20
**작성자**: 송국희
**심각도**: Critical

---

## 1. 장애 개요

**발생 시각**:
```
2026-08-20 15:01
```

**영향 범위**:
```
- 주문 결제가 실패 (500 에러)
- 영향받은 서비스: order-service, payment-service
- payment 실패로 inventory-service까지는 도달하지 못함
```

**장애 등급**:
```
Critical (결제 실패로 핵심 거래 기능 중단)
```

---

## 2. 장애 원인

### 2-1. 근본 원인 (Root Cause)
```
payment-service가 외부 결제 게이트웨이 API를 호출할 때 응답이 없어서 3초 대기 후 타임아웃이 발생했고, 500 에러로 실패했다.
```

### 2-2. 상세 분석
```
1. 지연 문제 (약 30% 발생)
   - payment-service POST /api/payments/process 구간에서 약 3초 블로킹
   - 원인: 외부 API 응답 지연 (로그의 "SLOW PAYMENT PROCESSING - Sleeping 3 seconds")

2. 에러 문제 (약 10% 발생)
   - 게이트웨이 타임아웃으로 RuntimeException 발생 → 500
   - 에러 메시지: "Payment gateway timeout - External payment API not responding"
```

---

## 3. 모니터링 데이터 분석

### 3-1. Metrics (Prometheus/Grafana)
```
- payment p95 응답시간: 지연 발생 시 약 3,100ms
- 에러율: 최대 약 12% (평균 5~8%)
- 평균 RPS: 약 0.8 req/s
```

### 3-2. Tracing (Zipkin)
```
- 병목 구간: payment-service POST /api/payments/process
- 소요 시간: 약 3,000ms (전체 3,024ms 중 3,005ms)
- TraceId: 6a8716bf7dba5b15b28550280a28076a
```

### 3-3. Logging
```
- 같은 TraceId로 order → payment 로그가 하나로 이어짐
- payment 로그: INFO(시작) → WARN(3초 지연) → ERROR(게이트웨이 타임아웃) → ERROR(결제 실패)
- payment에서 실패해 inventory 로그는 남지 않음
```

---

## 4. 재발 방지 대책

### 대책 1:
```
재시도 + 회로 차단기(Circuit Breaker)
- 최대 3회까지 재시도 정책 도입
- 타임아웃 값을 줄이고 Circuit Breaker로 빠르게 실패 처리
```

### 대책 2:
```
외부 PG 이중화 / 대체 경로
- 외부 결제 게이트웨이를 이중화하거나 대체 경로를 두어
  사용자가 장애를 느끼지 못하게 한다
```

### 대책 3:
```
알람 임계치 설정
- p95 응답시간, 에러율에 임계치를 설정해 빠르게 모니터링하고 대응
```

---

## 5. 학습한 점

```
Metrics로 이상을 감지하고, Traces로 어느 구간인지 좁히고, Logs로 원인을 확정했다.
특히 TraceId 하나로 여러 서비스에 흩어진 로그가 하나의 요청으로 묶이는 것을 직접 보면서,
MSA에서 왜 이런 도구가 필요한지 이해할 수 있었다.

모니터링 도구로 빠르게 에러 현상을 찾아낼 수 있는 과정은 실무에서 정말 중요할 것 같다.
빠르게 이상을 감지하고, 어떤 서비스에서 어떤 에러가 발생했는지 원인을 파악해
신속하게 대처할 수 있을 것 같다.
```

---

## 📎 첨부 파일

- [x] `mission1_tracing.png` - Zipkin 스크린샷
- [x] `mission2_grafana.png` - Grafana 대시보드
- [x] `mission3_logs.txt` - 로그 캡처 내용
- [x] `mission4_report.md` - 장애 보고서
- [x] `answers.md` - 본 파일

---

**제출 완료 확인**: [ ]  
**제출 일시**:

---

## 튜터 피드백란

```
[튜터가 작성]
```

**점수**: ___ / 100

---
