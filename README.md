# E-Wallet — mikroservis tizimi (Backend, Java/Spring Boot)

> **Diqqat:** Bu bosqichda faqat **backend (Java)** qismi qilindi. React UI keyingi bosqichda
> alohida qo'shiladi. Texnik topshiriqning barcha backend talablari (auth, wallet, notification,
> gateway, RabbitMQ, testlar, Docker Compose) shu monorepo'da amalga oshirilgan.

## 1. Arxitektura

```
                     ┌──────────────┐
                     │   (React UI  │   <-- keyingi bosqich
                     │   keyinroq)  │
                     └──────┬───────┘
                            │ HTTP (faqat gateway'ni biladi)
                     ┌──────▼───────┐
                     │ API Gateway  │  :8080  (Spring Cloud Gateway, JWT tekshiradi)
                     └──┬────┬────┬─┘
              ┌─────────┘    │    └─────────────┐
      ┌───────▼──────┐ ┌─────▼────────┐ ┌────────▼────────┐
      │ auth-service │ │wallet-service│ │notification-svc │
      │    :8081     │ │    :8082     │ │      :8083       │
      └──────┬───────┘ └─────┬────────┘ └────────▲────────┘
             │               │                    │
      ┌──────▼──────┐ ┌──────▼───────┐    ┌───────┴───────┐
      │ PostgreSQL  │ │ PostgreSQL   │    │   RabbitMQ    │
      │  (auth_db)  │ │ (wallet_db)  │◄───┤ user.events   │
      └─────────────┘ └──────┬───────┘    │ wallet.events │
                              │            └───────▲───────┘
                              └────────────────────┘
                         PostgreSQL (notification_db) — alohida
```

Har bir servisning **o'z bazasi** bor, boshqa servis bazasiga to'g'ridan-to'g'ri ulanish yo'q.
Servislar orasida:
- **Asinxron** (RabbitMQ): `user.registered`, `wallet.topup.completed`, `wallet.transfer.completed`
- **Sinxron** (RestClient): wallet-service → auth-service (email → userId topish, faqat transfer paytida)

## 2. Ishga tushirish

### A) Docker Compose bilan (eng oson)

```bash
docker compose up --build
```

Bu barcha 4 servis + 3 ta PostgreSQL + RabbitMQ'ni ko'taradi:
- API Gateway: http://localhost:8080
- auth-service (to'g'ridan-to'g'ri, Swagger uchun): http://localhost:8081/swagger-ui.html
- wallet-service: http://localhost:8082/swagger-ui.html
- notification-service: http://localhost:8083/swagger-ui.html
- RabbitMQ boshqaruv paneli: http://localhost:15672 (guest/guest)

> Auth/wallet/notification portlari (8081-8083) ataylab tashqariga ochilgan — shu bosqichda
> Swagger orqali sinash va IntelliJ'dan debug qilish qulay bo'lishi uchun. **Productionda bu
> portlar yopilishi kerak** — faqat gateway (8080) tashqi tarmoqqa ochiq bo'lishi lozim
> (pastdagi "Himoya savollariga javoblar" bo'limiga qarang).

### B) IntelliJ IDEA'da (har bir servisni alohida ishga tushirish)

1. Repo ildizidagi `pom.xml`ni IntelliJ'da **"Open as Maven Project"** qiling — 4 ta modul
   (auth-service, wallet-service, notification-service, api-gateway) avtomatik ko'rinadi.
2. Faqat infratuzilmani ko'taring (bazalar + RabbitMQ):
   ```bash
   docker compose up postgres-auth postgres-wallet postgres-notification rabbitmq
   ```
3. Har bir servisning `*Application.java` faylini IntelliJ'dan **Run** qiling
   (`AuthServiceApplication`, `WalletServiceApplication`, `NotificationServiceApplication`,
   `ApiGatewayApplication`). Standart `application.yml`dagi `localhost` manzillar allaqachon
   to'g'ri portlarga (5432/5433/5434/5672) mos qilib qo'yilgan — qo'shimcha sozlash shart emas.
4. Barcha servislar ishga tushgach, `http://localhost:8080/api/v1/...` orqali gateway'dan
   foydalaning.

### Sinov oqimi (Postman/curl)

```bash
# 1) Ro'yxatdan o'tish
curl -X POST localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"ali@example.com","password":"Parol12345"}'

# 2) Login
curl -X POST localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"ali@example.com","password":"Parol12345"}'
# -> accessToken, refreshToken qaytadi

# 3) Balansni ko'rish (accessToken kerak)
curl localhost:8080/api/v1/wallets/my -H "Authorization: Bearer <accessToken>"

# 4) To'ldirish (Idempotency-Key majburiy!)
curl -X POST localhost:8080/api/v1/wallets/my/topup \
  -H "Authorization: Bearer <accessToken>" \
  -H "Idempotency-Key: $(uuidgen)" \
  -H "Content-Type: application/json" \
  -d '{"amount": 100000}'

# 5) Transfer
curl -X POST localhost:8080/api/v1/transfers \
  -H "Authorization: Bearer <accessToken>" \
  -H "Idempotency-Key: $(uuidgen)" \
  -H "Content-Type: application/json" \
  -d '{"toEmail":"boshqa@example.com","amount": 5000}'

# 6) Bildirishnomalar
curl localhost:8080/api/v1/notifications/my -H "Authorization: Bearer <accessToken>"
```

### Testlarni ishga tushirish

```bash
mvn test -pl wallet-service        # concurrency (50 parallel) + idempotentlik testlari
mvn test -pl auth-service          # login/refresh oqimi
mvn test -pl notification-service  # duplicate event testi
```

Barcha testlar **Testcontainers** orqali haqiqiy PostgreSQL konteynerida ishlaydi (Docker ishga
tushirilgan bo'lishi kerak). RabbitMQ testlarda mock qilingan — testlar faqat shu servisning
o'z mantig'ini (parallellik, atomarlik, idempotentlik, deduplikatsiya) tekshiradi.

## 3. Qabul qilingan qarorlar va trade-off'lar

| Qaror | Sabab / trade-off |
|---|---|
| **Ro'yxatdan o'tishda hamyon ochish — asinxron (`user.registered` eventi)** | auth-service wallet-service ishlab turishiga bog'liq bo'lmaydi. Trade-off: wallet bir zumda emas, biroz kechikib yaratiladi (eventual consistency). |
| **Email → userId — sinxron (RestClient)** | Transfer so'rovi davomida natija DARHOL kerak (foydalanuvchi "mablag' yetarli emas"ni shu zumda ko'rishi kerak), shu uchun event mos emas. Trade-off: transfer paytida auth-service o'chgan bo'lsa, transfer ham amalga oshmaydi. |
| **X-User-Id header — downstream servislar JWT'ni qayta parse qilmaydi** | JWT sirini har bir servisda takrorlash o'rniga, tekshiruv markazlashtirilgan (gateway'da). Trade-off: agar kimdir gateway'ni chetlab o'tsa, header'ni qalbakilashtirishi mumkin — shuning uchun servis portlari productionda yopilishi SHART. |
| **Pessimistic locking (`SELECT ... FOR UPDATE`), optimistic emas** | 50 parallel transfer talabi — optimistic locking'da ko'p retry/conflict bo'lardi, pessimistic bilan so'rovlar DB darajasida navbatlashadi, aniqroq va sodda. |
| **Transfer'da qulflash tartibi — har doim kichikroq `userId` birinchi** | A→B va B→A bir vaqtda kelsa ham, ikkala tranzaksiya bir xil tartibda qulf so'raydi → deadlock bo'lmaydi. |
| **Idempotency-Key — DB'dagi UNIQUE constraint orqali "band qilish"** | Parallel bir xil kalitli so'rovlarda ham faqat bittasi asosiy logikani bajaradi. Chegara: agar bitta kalit bilan ikkinchi so'rov birinchisi hali tugamasdan kelsa, 409 qaytadi ("qayta ishlanmoqda") — to'liq "kutish/coalescing" qilinmagan (pastga qarang). |
| **Refresh token — DB'da saqlanadi, JWT emas** | Bekor qilish (revoke) va rotation imkoniyati uchun. Har refresh'da eski token bekor qilinadi, yangisi beriladi (refresh token rotation — bonus band amalga oshirilgan). |
| **Umumiy (shared) Java moduli ishlatilmadi** | Mikroservislar bir-biridan mustaqil bo'lishi uchun — har biri o'z event-kontraktiga ega (bir xil maydonlar bilan, lekin alohida klass). Trade-off: bir oz kod takrorlanishi. |
| **RabbitMQ manual ack + DLQ (har ikkala consumer'da)** | Buzuq/parse bo'lmaydigan xabar consumer'ni "o'ldirmaydi" — nack(requeue=false) orqali DLQ'ga (`*.dlq`) yo'naltiriladi. |

## 4. Himoya savollariga (bo'lishi mumkin) javoblar

- **Ro'yxatdan o'tishda wallet-service o'chiq bo'lsa nima bo'ladi?** Foydalanuvchi baribir
  muvaffaqiyatli ro'yxatdan o'tadi va login qila oladi (auth-service wallet-service javobini
  kutmaydi). `user.registered` eventi RabbitMQ'ning durable navbatida turadi; wallet-service
  qayta ishga tushganda uni iste'mol qilib, hamyonni yaratadi. Shu oraliqda `GET /wallets/my`
  404 qaytaradi.
- **Event RabbitMQ'ga chiqmay qolsa-chi (DB commit bo'ldi, publish yiqildi)?** Bu — "dual write"
  muammosi. Hozirgi implementatsiyada **Outbox pattern qo'llanilmagan** (bonus band, vaqt
  yetishmagani sabab qilinmadi — pastga qarang). Bu holatda foydalanuvchi yaratiladi, lekin
  eventi yo'qoladi va wallet ochilmaydi. To'g'ri yechim: eventni alohida `outbox` jadvaliga
  bitta tranzaksiyada yozish, keyin fon jarayoni uni RabbitMQ'ga chiqarish (at-least-once
  kafolat bilan).
- **Nega sinxron/asinxron usul tanlandi?** Yuqoridagi jadvalga qarang (band 3).
- **Gateway'siz servisga to'g'ridan-to'g'ri so'rov yuborsam nima bo'ladi?** Hozirgi kodda
  servislar `X-User-Id`ga ishonadi va uni o'zi tekshirmaydi — demak, agar tarmoqqa kirish
  imkoni bo'lsa, header'ni qalbakilashtirib har qanday foydalanuvchi nomidan so'rov yuborish
  mumkin. Bu — ataylab qabul qilingan (documented) zaiflik: productionda auth/wallet/notification
  portlari tashqi tarmoqqa ochilmasligi, faqat docker ichki tarmog'idan (yoki k8s'da
  NetworkPolicy bilan) kirish mumkin bo'lishi kerak.
- **Wallet-service'ni 3 nusxada ishga tushirsak, qaysi joylar buziladi?** Aslida hech narsa
  buzilmasligi kerak — wallet-service **stateless**: barcha holat (lock, idempotency, balans)
  PostgreSQL'da, JVM xotirasida emas. Pessimistic lock DB darajasida ishlaydi (nechta nusxa
  bo'lishidan qat'i nazar), idempotency UNIQUE constraint bilan himoyalangan. RabbitMQ
  consumer'lar "competing consumers" naqshi bilan ishlaydi — har bir xabar faqat bitta nusxaga
  yetib boradi. Yagona ehtiyot bo'lish kerak joy — HikariCP pool hajmi (`maximum-pool-size: 20`)
  nusxalar soniga ko'paytirilib, Postgres'ning `max_connections`idan oshib ketmasligi.

## 5. Nimani qilmadim va nega

| Band | Holat | Sabab |
|---|---|---|
| **React UI** | Qilinmadi | Foydalanuvchi so'rovi bo'yicha bu bosqichda faqat Java backend qilindi; UI keyingi bosqichda alohida qo'shiladi. |
| **Outbox pattern** (bonus) | Qilinmadi | Vaqt cheklovi tufayli asosiy talablarga ustuvorlik berildi. Yuqorida (4-band) qanday ta'sir qilishi va yechimi izohlangan. |
| **Prometheus + Grafana** (bonus) | Qilinmadi | Bonus band, asosiy 100% talablardan keyin qo'shilishi mumkin. `spring-boot-starter-actuator` allaqachon qo'shilgan — `micrometer-registry-prometheus`ni qo'shish va `/actuator/prometheus`ni ochish yetarli bo'lardi. |
| **Real-time bildirishnoma (SSE/WebSocket)** (bonus) | Qilinmadi | Hozircha faqat pollinga asoslangan `GET /notifications/my`. |
| **Kunlik transfer limiti** (bonus) | Qilinmadi | Asosiy talablarga kiritilmagan. |
| **Refresh token rotation** (bonus) | ✅ Qilindi | `AuthService.refresh()` — har chaqiruvda eski token bekor qilinadi, yangisi beriladi. |
| Idempotency: bir xil kalit bilan **parallel** (hali tugamagan) so'rov | Qisman | Hozir 409 ("qayta ishlanmoqda") qaytaradi; to'liq "kutish/coalescing" (masalan, boshqa so'rov tugashini kutib, keyin uning natijasini qaytarish) qo'llanilmagan — bu murakkabroq (polling yoki pub/sub ichki mexanizmi kerak bo'lardi). |
| Servislararo mTLS / tarmoq segmentatsiyasi | Qilinmadi | docker-compose darajasida barcha portlar ochiq (qulaylik uchun) — production uchun tarmoq siyosati kerak bo'ladi. |

## 6. Texnologiyalar

Java 17, Spring Boot 3.3.4, Spring Cloud Gateway 2023.0.3, Spring Data JPA, Flyway, RabbitMQ
(Spring AMQP), PostgreSQL 16, JWT (jjwt 0.11), Lombok, springdoc-openapi (Swagger),
Testcontainers, JUnit 5, Docker / Docker Compose.

## 7. Loyiha strukturasi

```
ewallet-monorepo/
├── pom.xml                    # parent (multi-module)
├── docker-compose.yml
├── auth-service/
├── wallet-service/
├── notification-service/
├── api-gateway/
└── README.md
```
