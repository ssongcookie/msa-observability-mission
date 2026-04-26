# 🔍 MSA 모니터링 실습 과제: "범인은 누구인가?"

> **강의 자료 / 구글 검색과의 정합성**  
> 옛날 예제에 나오는 **Spring Cloud Sleuth**는 **Spring Boot 2.x** 전후에서 많이 쓰였습니다. **Spring Boot 3.x**는 **Sleuth 대신 Micrometer Tracing**을 쓰는 것이 정석입니다(OTel·Jaeger·Zipkin 등은 **트레이스를 어디로 보내고 어떤 UI로 볼지**에 대한 선택). 이 실습 프로젝트는 **Boot 3 + Micrometer Tracing(Brave) + Zipkin**으로 동작합니다.

## 📌 과제 개요

당신은 e-커머스 시스템의 DevOps 엔지니어입니다. 새벽 3시, 긴급 장애 알람이 울렸습니다.

> **🚨 ALERT**: 주문 처리 시스템에서 간헐적으로 3초 이상의 지연이 발생하고 있으며, 일부 요청은 500 에러로 실패하고 있습니다.

여러 마이크로서비스로 구성된 시스템에서 **정확히 어디서, 왜 문제가 발생했는지** 찾아내는 것이 당신의 미션입니다.

---

## 🎯 학습 목표

이 과제를 통해 다음을 경험하고 이해합니다:

1. **Observability의 3대 기둥 이해**
   - Metrics (지표): 무슨 일이 일어나고 있는가?
   - Logging (로그): 왜 일어났는가?
   - Tracing (추적): 어디서 일어났는가?

2. **분산 추적의 핵심 개념**
   - TraceId와 SpanId의 역할
   - 상관관계 ID(Correlation ID)의 전파

3. **실전 문제 해결 능력**
   - 모니터링 도구를 활용한 장애 원인 파악
   - 데이터 기반 의사결정

---

## 🏗️ 시스템 아키텍처

```
[Client]
   ↓
[Order Service (주문)]
   ↓
[Payment Service (결제)]
   ↓
[Inventory Service (재고)]

모니터링 스택:
- Prometheus (메트릭 수집)
- Grafana (시각화)
- Zipkin (분산 추적)
- Loki (로그 수집)
```

---

## 🚀 Step 0: 환경 구축 (필수 선행 작업)

### 0-1. 사전 준비
- Docker & Docker Compose 설치
- Java 17 이상
- IDE (IntelliJ IDEA 또는 VS Code)

### 0-2. 프로젝트 클론 및 실행

```bash
# 프로젝트 클론 (튜터가 제공하는 저장소 URL)
git clone [저장소 URL]
cd msa-observability-mission

# 전체 시스템 실행
docker-compose up -d

# 서비스 확인
docker-compose ps
```

### 0-3. 접속 URL 확인
- Order Service: http://localhost:8081
- Payment Service: http://localhost:8082
- Inventory Service: http://localhost:8083
- **Grafana**: http://localhost:3000 (admin/admin)
- **Zipkin**: http://localhost:9411
- **Prometheus**: http://localhost:9090
- **Loki API**: http://localhost:3100 (조회는 Grafana Explore에서 수행)

---

## 🎯 Mission 1: 범인 찾기 - Tracing으로 병목 구간 파악

### 📋 과제 설명
주문 API를 여러 번 호출했을 때 간헐적으로 3초 이상 지연이 발생합니다.
**Zipkin**을 통해 어느 서비스의 어느 구간에서 병목이 발생하는지 찾아내세요.

### 🔨 실습 단계

1. **부하 발생시키기**
   ```bash
   # 주문 API 호출 (10회 반복)
   for i in {1..10}; do
     curl -X POST http://localhost:8081/api/orders \
       -H "Content-Type: application/json" \
       -d '{"productId": "PROD-001", "quantity": 2}'
     sleep 1
   done
   ```

2. **Zipkin에서 추적 데이터 확인**
   - http://localhost:9411 접속
   - Service Name 필터링
   - 3초 이상 걸린 Trace 찾기
   - Span 세부 정보 분석

### ✅ 제출 자료
1. **스크린샷**: 문제가 발생한 Trace의 전체 Waterfall 다이어그램
2. **분석 보고서** (200자 이내):
   - 병목이 발생한 서비스명: 
   - 병목이 발생한 메서드/구간: 
   - 평균 소요 시간: 
   - TraceId: 

---

## 📊 Mission 2: 메트릭으로 시스템 상태 시각화

### 📋 과제 설명
**Grafana**에서 대시보드를 구성하여 시스템의 건강 상태를 실시간으로 모니터링할 수 있도록 만드세요.

### 🔨 실습 단계

1. **Grafana 접속 및 데이터소스 설정**
   - http://localhost:3000 접속 (admin/admin)
   - **Connection → Data sources**에서 **Prometheus**가 **이미 있으면**(URL: `http://prometheus:9090`) **추가 없이** 사용하면 됩니다. 없다면 **Add new data source → Prometheus**로 추가하고, URL: `http://prometheus:9090`

2. **필수 패널 구성** (New Dashboard 생성)
   
   **Panel 1: 초당 요청 수 (RPS)**
   - Query: `rate(http_server_requests_seconds_count[1m])`
   - Visualization: Graph
   - 서비스별로 구분 (Legend: `{{application}}`)

   **Panel 2: 응답 시간 (P95, P99)**
   - Query: `histogram_quantile(0.95, rate(http_server_requests_seconds_bucket[1m]))`
   - Visualization: Graph

   **Panel 3: 에러율 (%)**
   - Query: 
     ```
     rate(http_server_requests_seconds_count{status=~"5.."}[1m]) 
     / 
     rate(http_server_requests_seconds_count[1m]) * 100
     ```

3. **부하 테스트 후 관찰**
   ```bash
   # 지속적인 부하 발생
   while true; do
     curl -X POST http://localhost:8081/api/orders \
       -H "Content-Type: application/json" \
       -d '{"productId": "PROD-001", "quantity": 2}'
     sleep 0.5
   done
   ```

### ✅ 제출 자료
1. **스크린샷**: 구성한 Grafana 대시보드 전체 화면
2. **관찰 내용**:
   - 정상 상태에서의 평균 RPS: 
   - P95 응답 시간: 
   - 에러율이 발생하는 시점이 있었나요? 있다면 몇 %: 

---

## 🔎 Mission 3: 로그로 에러의 근본 원인 찾기

### 📋 과제 설명
500 에러가 발생한 특정 요청의 **TraceId**를 이용해 전체 서비스의 로그를 추적하고, 
실제 에러 메시지와 발생 원인을 찾아내세요.

### 🔨 실습 단계

1. **에러 발생시키기**
   - 주문 API를 10~20회 호출하여 500 에러를 유도합니다.
   
2. **Zipkin에서 실패한 요청의 TraceId 확인**
   - Status: ERROR 필터 적용
   - 실패한 Trace 클릭
   - TraceId 복사 (예: `a1b2c3d4e5f6g7h8`)

3. **로그 조회**
   ```bash
   # Order Service 로그에서 TraceId 검색
   docker logs order-service | grep "a1b2c3d4e5f6g7h8"
   
   # Payment Service 로그에서 TraceId 검색
   docker logs payment-service | grep "a1b2c3d4e5f6g7h8"
   
   # Inventory Service 로그에서 TraceId 검색
   docker logs inventory-service | grep "a1b2c3d4e5f6g7h8"
   ```

4. **Loki를 통한 로그 조회 (선택)**
   - Grafana → Explore → Loki 선택
   - 이 프로젝트는 **콘솔에 TraceId(16진)가 포함**됩니다. Zipkin에서 복사한 **실제 TraceId**로 찾는 것이 확실합니다.  
     예: `{job="order-service"} |~ "여기에TraceId붙여넣기"`  
   - 로그 JSON 필드가 아니라 **한 줄에 찍힌 hex 문자열**이므로, `|= "TraceId"`처럼 **고정 문구**로는 안 잡힐 수 있습니다.

### 📘 Loki 빠른 사용법 (필수 개념)

- **Loki**: 로그를 인덱싱 최소화 방식으로 저장하는 로그 백엔드
- **Promtail**: Docker 컨테이너 로그를 수집해 Loki로 전달하는 에이전트
- **Grafana Explore**: Loki 로그를 실제로 조회/필터링하는 UI

기본 LogQL 예시:

```logql
# 3개 서비스 전체 로그
{job=~"order-service|payment-service|inventory-service"}

# 특정 서비스 에러 로그
{job="payment-service"} |= "ERROR"

# 에러 원인 키워드 찾기
{job="payment-service"} |= "PAYMENT GATEWAY TIMEOUT"

# TraceId 기반 요청 단위 추적 (가장 중요)
{job=~"order-service|payment-service|inventory-service"} |~ "a1b2c3d4e5f6g7h8"
```

실전 순서:
1. Zipkin에서 실패 Trace 클릭 → `traceId` 복사
2. Grafana Explore에서 Loki 선택
3. 위 TraceId 쿼리 실행
4. `order-service → payment-service → inventory-service` 순 로그 흐름 확인

### ✅ 제출 자료
1. **TraceId**: (실제로 에러가 발생한 요청의 TraceId)
2. **에러 발생 서비스**: 
3. **에러 메시지 전문** (로그 캡처):
   ```
   (여기에 붙여넣기)
   ```
4. **근본 원인 분석** (300자 이내):
   - 왜 이 에러가 발생했는가?
   - 어떤 조건에서 발생하는가?

---

## 🏆 Mission 4: 종합 - 장애 보고서 작성

### 📋 과제 설명
실제 장애 상황이라고 가정하고, CTO에게 보고할 **장애 보고서**를 작성하세요.

### ✅ 제출 자료: 장애 보고서 (A4 1장 분량)

```markdown
# 장애 보고서

**보고일시**: 2026-XX-XX
**작성자**: [이름]

## 1. 장애 개요
- 발생 시각: 
- 영향 범위: 
- 장애 등급: 

## 2. 장애 원인
(Mission 1~3에서 발견한 내용을 종합)

## 3. 모니터링 데이터 분석
- **Metrics**: 
- **Tracing**: 
- **Logging**: 

## 4. 재발 방지 대책
(최소 3가지 제시)

## 5. 학습한 점
(이번 과제를 통해 배운 MSA 모니터링의 중요성)
```

---

## 📝 제출 방법

1. **제출물 구성**
   - `mission1_tracing.png` (Zipkin 스크린샷)
   - `mission2_grafana.png` (Grafana 대시보드)
   - `mission3_logs.txt` (로그 내용)
   - `mission4_report.md` (장애 보고서)
   - `answers.md` (각 미션별 답변 정리)

2. **제출 기한**: [튜터가 설정]

3. **제출 방식**: [GitHub PR / 구글 드라이브 링크 / LMS 업로드]

---

## 💡 참고 자료

- [Spring Boot Actuator 공식 문서](https://docs.spring.io/spring-boot/docs/current/reference/html/actuator.html)
- [Micrometer 공식 문서](https://micrometer.io/docs)
- [OpenTelemetry with Spring(자동 계측·대안 경로; 본 실습은 Micrometer+Brave+Zipkin)](https://opentelemetry.io/docs/languages/java/automatic/)
- [Zipkin 튜토리얼](https://zipkin.io/pages/quickstart)
- [Loki 공식 문서](https://grafana.com/docs/loki/latest/)
- [Prometheus 쿼리 가이드](https://prometheus.io/docs/prometheus/latest/querying/basics/)

---

## ⚠️ 주의사항

1. **절대 금지**: 소스 코드 수정 금지 (제공된 상태 그대로 사용)
2. **시스템 리소스**: Docker가 최소 4GB RAM을 사용할 수 있어야 합니다
3. **데이터 초기화**: `docker-compose down -v` 로 완전 초기화 가능

---

## 🎓 튜터의 한마디

> "여러분, 모니터링을 구축하는 것은 '이쁜 대시보드'를 만들기 위함이 아닙니다.  
> **새벽 3시에 장애 알람을 받고 깼을 때, 노트북을 켜고 5분 안에 문제의 원인을 파악하기 위함**입니다.  
> 그 관점으로 대시보드와 로그를 구성해 보세요."

행운을 빕니다! 🚀
