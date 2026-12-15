# Сервис доставки еды

## ScyllaDB

Для локального запуска создайте ScyllaDB и keyspace `delivery`:

```sh
docker compose up -d scylla
docker compose run --rm scylla-init
```

ScyllaDB доступна на `127.0.0.1:9142`. После этого запустите приложение.
Liquibase применит миграции из `src/main/resources/db/changelog` при старте; первая создаёт пример таблицы `example`.
История миграций хранится в ScyllaDB.
Для удалённого кластера предварительно создайте keyspace и задайте `CASSANDRA_CONTACT_POINTS`, `CASSANDRA_LOCAL_DATACENTER` и `CASSANDRA_LIQUIBASE_URL`;
URL Liquibase должен указывать на тот же keyspace и содержать `compliancemode=Liquibase`.
Локальный keyspace рассчитан на один узел и использует фактор репликации 1.

## Нагрузочный тест журнала событий

Скрипт [delivery-load.js](scripts/delivery-load.js) выполняет по одному запросу за итерацию и поровну распределяет чтения журнала по пользователю, объекту и типу события. Используйте существующую демо-учётку с событиями. По умолчанию тест читает историю за последние 14 суток. Через `EVENT_FROM` и `EVENT_UNTIL` можно задать свой интервал в формате ISO 8601 длительностью до 31 суток.

Команды для PowerShell 7 запускают тест и отправляют метрики в VictoriaMetrics.

```powershell
$env:API_BASE_URL = 'https://delivery.k3s.dc.lysmux.dev/api'
$env:DELIVERY_TEST_EMAIL = 'demo-owner-01@example.test'
$env:DELIVERY_TEST_PASSWORD = Read-Host 'Demo account password' -MaskInput
$env:RUN_ID = 'delivery-scylla-' + [DateTime]::UtcNow.ToString('yyyyMMddTHHmmssZ')
$env:PROFILE = 'experiment'
$env:SUMMARY_FILE = Join-Path $env:TEMP "$($env:RUN_ID).json"
$env:K6_PROMETHEUS_RW_SERVER_URL = 'http://observability.dc.lysmux.dev:8428/api/v1/write'
$env:K6_PROMETHEUS_RW_TREND_STATS = 'avg,p(95)'
$env:K6_PROMETHEUS_RW_PUSH_INTERVAL = '5s'
$env:K6_PROMETHEUS_RW_STALE_MARKERS = 'true'
k6 run --new-machine-readable-summary=false --out experimental-prometheus-rw .\scripts\delivery-load.js
Remove-Item Env:DELIVERY_TEST_PASSWORD
```

Профиль `smoke` запускает 6 секунд при 1 запросе/с. Профиль `experiment` разогревает стенд 15 секунд при 5 запросах/с, затем подаёт 15, 30 и 50 запросов/с в течение 45, 45 и 60 секунд. Throughput в итогах равен числу завершённых запросов, делённому на плановую длительность ступени. Средняя задержка и p95 берутся из замеров k6. Сводка `measurement` охватывает три ступени после разогрева. k6 возвращает ненулевой код при пропущенных итерациях и сохраняет измерения.

[Результаты прогонов](docs/load-test-results.json) сохранены в репозитории. [Дашборд Grafana](https://grafana.dc.lysmux.dev/d/delivery-scylla-load/delivery-backend-metrics) показывает RPS и задержку HTTP по маршрутам, а ниже — метрики клиентов ScyllaDB, MongoDB и Riak. Для просмотра периода эксперимента выберите его интервал в Grafana. [JSON дашборда](docs/delivery-load-dashboard.json) доступен для импорта.
