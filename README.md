# MSA 모니터링 실습 환경

## 🏗️ 프로젝트 구조

```
msa-observability-mission/
├── order-service/          # 주문 서비스
├── payment-service/        # 결제 서비스 (의도적 지연 및 에러 포함)
├── inventory-service/      # 재고 서비스
├── monitoring/
│   ├── prometheus/        # Prometheus 설정
│   ├── grafana/          # Grafana 프로비저닝
│   ├── loki/             # Loki 설정
│   └── promtail/         # Promtail 설정
└── docker-compose.yml     # 전체 시스템 실행
```

## 🚀 빠른 시작

### 1. 사전 요구사항
- Docker Desktop 설치 (4GB RAM 이상 할당)
- Git

### 2. 실행

```bash
# 전체 시스템 실행
docker-compose up -d

# 서비스 상태 확인
docker-compose ps

# 로그 확인
docker-compose logs -f
```

### 3. 접속 URL

| 서비스 | URL | 비고 |
|--------|-----|------|
| Order Service | http://localhost:8081 | 주문 서비스 |
| Payment Service | http://localhost:8082 | 결제 서비스 |
| Inventory Service | http://localhost:8083 | 재고 서비스 |
| **Grafana** | http://localhost:3000 | admin/admin |
| **Prometheus** | http://localhost:9090 | 메트릭 수집 |
| **Zipkin** | http://localhost:9411 | 분산 추적 |
| **Loki** | http://localhost:3100 | 로그 수집 |

## 📦 테스트 요청

### 주문 생성
```bash
curl -X POST http://localhost:8081/api/orders \
  -H "Content-Type: application/json" \
  -d '{
    "productId": "PROD-001",
    "quantity": 2
  }'
```

### 부하 테스트 (10회 반복)
```bash
for i in {1..10}; do
  curl -X POST http://localhost:8081/api/orders \
    -H "Content-Type: application/json" \
    -d '{"productId": "PROD-001", "quantity": 2}'
  sleep 1
done
```

### 지속적인 부하 발생
```bash
while true; do
  curl -X POST http://localhost:8081/api/orders \
    -H "Content-Type: application/json" \
    -d '{"productId": "PROD-001", "quantity": 2}'
  sleep 0.5
done
```

## ⚠️ 의도적으로 심어진 문제

### 1. Payment Service 지연 (30% 확률)
- **현상**: 간헐적으로 3초 이상 지연 발생
- **원인**: `Thread.sleep(3000)`
- **발견 방법**: Zipkin Trace 분석

### 2. Payment Service 에러 (10% 확률)
- **현상**: 500 Internal Server Error
- **원인**: Payment Gateway Timeout 시뮬레이션
- **발견 방법**: TraceId를 통한 로그 추적

## 🔍 모니터링 도구 사용법

### Prometheus
```
http://localhost:9090

주요 메트릭 쿼리:
- 초당 요청 수: rate(http_server_requests_seconds_count[1m])
- P95 응답 시간: histogram_quantile(0.95, rate(http_server_requests_seconds_bucket[1m]))
- 에러율: rate(http_server_requests_seconds_count{status=~"5.."}[1m])
```

### Zipkin
```
http://localhost:9411

1. Service Name으로 필터링
2. 지연 시간으로 정렬
3. 특정 Trace 클릭하여 Waterfall 확인
4. TraceId 복사
```

### Grafana
```
http://localhost:3000 (admin/admin)

1. Dashboard → New → Add Panel
2. Data Source: Prometheus 선택
3. Query 입력
4. Visualization 선택
```

### 로그 조회 (Docker)
```bash
# TraceId로 검색
docker logs order-service | grep "a1b2c3d4e5f6g7h8"
docker logs payment-service | grep "a1b2c3d4e5f6g7h8"
docker logs inventory-service | grep "a1b2c3d4e5f6g7h8"

# 전체 로그 실시간 확인
docker logs -f payment-service
```

## 🛠️ 문제 해결

### 서비스가 시작되지 않는 경우
```bash
# 전체 중지 및 재시작
docker-compose down
docker-compose up -d

# 특정 서비스만 재시작
docker-compose restart payment-service
```

### 완전 초기화
```bash
# 모든 컨테이너 및 볼륨 삭제
docker-compose down -v

# 이미지까지 삭제
docker-compose down --rmi all -v
```

### 메모리 부족 에러
```
Docker Desktop → Settings → Resources
RAM을 최소 4GB 이상으로 설정
```

## 📚 참고 자료

- [Spring Boot Actuator](https://docs.spring.io/spring-boot/docs/current/reference/html/actuator.html)
- [Micrometer](https://micrometer.io/docs)
- [Zipkin](https://zipkin.io/)
- [Prometheus](https://prometheus.io/docs/prometheus/latest/querying/basics/)
- [Grafana](https://grafana.com/docs/)

## ⚡ 과제 제출 전 체크리스트

- [ ] 모든 서비스가 정상 실행되는가?
- [ ] Zipkin에서 Trace가 수집되는가?
- [ ] Prometheus에서 메트릭이 수집되는가?
- [ ] Grafana 대시보드를 구성했는가?
- [ ] TraceId로 로그를 추적할 수 있는가?
- [ ] 스크린샷을 캡처했는가?
- [ ] 장애 보고서를 작성했는가?

---

**Good Luck! 🚀**
