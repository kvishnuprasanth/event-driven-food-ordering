# Food Ordering — Order Service

A real-time food order pipeline built with **Apache Kafka** and **Spring Boot**, modelled on how platforms like Swiggy and Zomato process order events. Three decoupled consumer groups handle kitchen processing, customer notifications, and live analytics — all reading from the same Kafka stream independently.

---

## Architecture

```
HTTP Client
     │
     ▼
┌─────────────────────┐
│   Order Service      │  POST /api/orders
│   (REST Producer)    │──────────────────────────────────────────────┐
└─────────────────────┘                                               │
                                                                      ▼
                                                          ┌─────────────────────┐
                                                          │   order-events       │
                                                          │   (Kafka Topic)      │
                                                          │   3 partitions       │
                                                          │   key: restaurantId  │
                                                          └──────────┬──────────┘
                                                                     │
                              ┌──────────────────────────────────────┼────────────────────────┐
                              │                                       │                        │
                              ▼                                       ▼                        ▼
                 ┌────────────────────┐               ┌────────────────────┐   ┌────────────────────┐
                 │  kitchen-group      │               │ notification-group  │   │  analytics-group   │
                 │  KitchenConsumer    │               │ OrderEventConsumer  │   │  AnalyticsConsumer │
                 │                    │               │                     │   │  (in-memory map)   │
                 │  • Idempotency check│               │  • Notify customer  │   │  • Count per       │
                 │  • Save to Postgres │               │    order placed     │   │    restaurant      │
                 │  • Publish ACCEPTED │               └────────────────────┘   └────────────────────┘
                 └────────┬───────────┘
                          │
                          ▼
             ┌─────────────────────┐
             │   order-status       │
             │   (Kafka Topic)      │
             │   key: orderId       │
             └──────────┬──────────┘
                        │
                        ▼
           ┌────────────────────────┐
           │  notification-group     │
           │  OrderStatusConsumer    │
           │  • Notify ACCEPTED /    │
           │    PREPARING / DELIVERED│
           └────────────────────────┘

 Failed messages (after retries) → order-events.DLT / order-status.DLT
                                  → DeadLetterConsumer logs + alerts
```

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.4 |
| Messaging | Apache Kafka 3.8 (KRaft, no ZooKeeper) |
| Persistence | Spring Data JPA + PostgreSQL 16 (Supabase in deployment) |
| Migrations | Flyway |
| Cache / payment keys | Redis 7 (AOF persistence) |
| Serialization | Jackson (JSON) |
| Infra | Docker Compose (local), Dockerfile (deployment) |
| Build | Maven |

---

## Project Structure

```
src/main/java/com/foodorder/
├── FoodOrderApplication.java
│
├── config/
│   ├── KafkaTopicConfig.java       # Declares all topics + DLTs as Spring beans
│   ├── KafkaProducerConfig.java    # Idempotent producer (acks=all, retries=3)
│   └── KafkaConsumerConfig.java    # Two container factories with DLT error handlers
│
├── order/
│   ├── model/
│   │   ├── OrderEvent.java         # Shared Kafka event POJO
│   │   └── OrderStatus.java        # Enum: PLACED, ACCEPTED, PREPARING, DELIVERED
│   ├── controller/OrderController.java     # POST /api/orders
│   └── service/OrderProducerService.java   # Publishes to order-events and order-status
│
├── kitchen/
│   ├── entity/KitchenOrder.java            # JPA entity
│   ├── repository/KitchenOrderRepository.java
│   ├── consumer/KitchenConsumer.java       # Listens: order-events (kitchen-group)
│   └── service/KitchenService.java         # Saves to Postgres, publishes ACCEPTED status
│
├── notification/
│   ├── consumer/
│   │   ├── OrderEventNotificationConsumer.java   # Listens: order-events (notification-group)
│   │   ├── OrderStatusNotificationConsumer.java  # Listens: order-status (notification-group)
│   │   └── DeadLetterConsumer.java               # Listens: *.DLT topics
│   └── service/NotificationService.java          # Simulates SMS/push/email
│
└── analytics/
    ├── consumer/AnalyticsConsumer.java     # Listens: order-events (analytics-group), in-memory counts
    ├── controller/AnalyticsController.java # GET /analytics/orders
    └── dto/OrderAnalyticsResponse.java
```

---

## Kafka Topics

| Topic | Partitions | Producer | Consumer Groups | Partition Key |
|---|---|---|---|---|
| `order-events` | 3 | OrderController | kitchen-group, notification-group, analytics-group | `restaurantId` |
| `order-status` | 3 | KitchenService | notification-group | `orderId` |
| `order-events.DLT` | 1 | Spring (auto) | dlt-handler-group | — |
| `order-status.DLT` | 1 | Spring (auto) | dlt-handler-group | — |

> **Why `restaurantId` as the key for `order-events`?**
> Kafka guarantees ordering within a partition. Keying by `restaurantId` ensures all orders for the same restaurant land on the same partition — so the kitchen sees them in the exact sequence they were placed.

---

## Prerequisites

- Docker + Docker Compose
- Java 21
- Maven 3.9+

---

## Getting Started

Run these from the `backend/` directory.

### 1. Configure secrets

```bash
cp .env.example .env
# then set JWT_SECRET (openssl rand -base64 32)
```

The app reads `backend/.env` automatically; in deployment the same keys come from
environment variables. It refuses to start without `JWT_SECRET` and `DB_PASSWORD`.

To use **Supabase** instead of local Postgres, switch the `DB_*` values to the
Session pooler connection (port `5432`, not the `6543` transaction pooler).

### 2. Start infrastructure

```bash
docker compose up -d
```

This starts:
- **Kafka** (KRaft) on port `9092`
- **Kafka UI** on port `8090` → http://localhost:8090
- **PostgreSQL** on port `5432`
- **Redis** on port `6379`

If another project already uses a port, override it in `.env`
(`POSTGRES_PORT`, `KAFKA_PORT`, `REDIS_PORT`) — Compose reads the same file.

### 3. Run the application

```bash
mvn spring-boot:run
```

Flyway applies the migrations in `src/main/resources/db/migration`, then Hibernate
validates the entities against the schema (`ddl-auto: validate`). Schema changes
always go in a new `V<n>__description.sql` migration.

Health check: http://localhost:8080/actuator/health

---

## API Reference

### Place an Order

```bash
POST /api/orders
```

```bash
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "cust-001",
    "restaurantId": "rest-pizza-hut",
    "items": ["Margherita Pizza", "Garlic Bread", "Coke"],
    "totalAmount": 24.99
  }'
```

**Response `202 Accepted`:**
```json
{
  "orderId": "3f2a1c9e-...",
  "status": "PLACED",
  "message": "Order received and is being processed"
}
```

### Get Live Analytics

```bash
GET /analytics/orders
```

```bash
curl http://localhost:8080/analytics/orders
```

**Response:**
```json
{
  "liveOrderCount": 5,
  "ordersPerRestaurant": {
    "rest-pizza-hut": 3,
    "rest-burger-king": 2
  },
  "liveRevenuePerRestaurant": {
    "rest-pizza-hut": 74.97,
    "rest-burger-king": 31.50
  },
  "persistedTotalOrders": 5,
  "acceptedCount": 5,
  "preparingCount": 0,
  "deliveredCount": 0,
  "persistedRevenueByRestaurant": {
    "rest-pizza-hut": 74.97,
    "rest-burger-king": 31.50
  }
}
```

> The `live*` fields come from the in-memory `analytics-group` consumer. The `persisted*` fields come from PostgreSQL via the `kitchen-group` consumer. If `liveOrderCount > persistedTotalOrders`, events are still in-flight through the kitchen pipeline — this gap is exactly what Kafka's at-least-once delivery and offset tracking are designed to handle.

---

## Expected Log Flow

After placing a single order, you'll see this sequence in the console:

```
Published order-events  | orderId=3f2a1c9e | partition=1 | offset=0

[kitchen-group]         Received | orderId=3f2a1c9e | partition=1 | offset=0
[notification-group]    Received | orderId=3f2a1c9e
[analytics-group]       Received | orderId=3f2a1c9e

[NOTIFICATION] ORDER PLACED
  Customer   : cust-001
  Order ID   : 3f2a1c9e
  Restaurant : rest-pizza-hut
  Items      : [Margherita Pizza, Garlic Bread, Coke]
  Total      : $24.99

Saved to Postgres       | orderId=3f2a1c9e | restaurant=rest-pizza-hut
Published order-status  | orderId=3f2a1c9e | status=ACCEPTED

[notification-group]    orderId=3f2a1c9e | status=ACCEPTED
[NOTIFICATION] STATUS UPDATE | Your order has been accepted by the restaurant!
```

---

## Inspecting the Data

### PostgreSQL

```bash
docker exec -it food-ordering-postgres psql -U foodordering -d foodordering
```

```sql
SELECT * FROM kitchen_orders;
SELECT * FROM kitchen_order_items;
```

Or connect via **TablePlus** / **pgAdmin**:
```
Host:     localhost
Port:     5432
Database: foodordering
User:     foodordering
Password: foodordering_local
```

### Kafka UI

Open http://localhost:8090 to:
- Browse topics and messages
- Inspect consumer group offsets
- See partition assignments
- Test the Dead Letter Topic by sending malformed JSON to `order-events`

---

## Key Design Decisions

### Idempotent producer
`ENABLE_IDEMPOTENCE_CONFIG=true` with `ACKS=all` prevents duplicate messages when the broker retries on an ACK timeout.

### Idempotency guard in KitchenService
Kafka delivers messages at-least-once — duplicates can happen. `existsById()` check before saving ensures the same order is never double-written to Postgres.

### `restaurantId` as producer key
All orders for the same restaurant land on the same partition, guaranteeing they are processed in order by the kitchen.

### Separate container factories per consumer group
`kitchen-group` and `notification-group` have independent retry/backoff policies. A notification failure never delays kitchen processing.

### Dead Letter Topics
After exhausting retries, Spring's `DeadLetterPublishingRecoverer` automatically routes failed messages to `<topic>.DLT` with headers containing the original topic, partition, offset, and exception — no manual routing needed.

### In-memory analytics consumer
`analytics-group` maintains `ConcurrentHashMap<restaurantId, AtomicLong>` counters directly from the Kafka stream — zero DB reads on the hot path. On restart, it replays from `auto.offset.reset=earliest` to rebuild counts from Kafka's retained log.

---

## Learning Exercises

Once the base project works, try these to go deeper:

**1. Partition key insight**
Change the producer key from `restaurantId` to `customerId`. Place multiple orders from the same customer vs same restaurant. Use Kafka UI to watch how messages distribute across partitions differently.

**2. Replay**
Stop the app. Place 10 orders via curl. Restart the app. Watch all 10 be processed from where Kafka left off — this is the killer feature that makes Kafka different from a message queue.

**3. Consumer lag**
Add `Thread.sleep(5000)` to `KitchenService.processIncomingOrder()`. Place 10 orders rapidly. Open Kafka UI → Consumer Groups → kitchen-group and watch the lag counter grow, then drain. Notice notification-group is completely unaffected.

**4. Dead Letter Topic**
Send a malformed payload directly via Kafka UI to the `order-events` topic. Watch the app retry 3 times (6 seconds), then route it to `order-events.DLT`. `DeadLetterConsumer` will log it.

**5. Analytics service extraction**
Move `AnalyticsConsumer` and `AnalyticsController` into a separate Spring Boot app on port `8081`. It only needs Kafka config — no Postgres dependency at all. This demonstrates true microservice decoupling.

---

## Teardown

```bash
docker compose down          # stop containers, keep Postgres volume
docker compose down -v       # stop containers AND delete all data
```
