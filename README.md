# spend-to-sales

**Ad-to-Revenue Tracker for Small Businesses**

Small businesses advertise on Facebook, Google, newsletters and more, but they can't tell
which channel brings paying customers.

spend-to-sales lets the owner upload their ad spend, sign-ups and sales as CSV files. The app cleans them,
links people across the files and shows, for each channel, whether it was worth the money.

## What it does

- **Upload:** reads messy CSV files, lets the owner match the columns and shows the rows with mistakes
- **Dashboard:** how much each channel cost, how much its customers paid and whether it was worth it
- **Advice:** which channel makes the most money and where to move the budget, explained by AI
- **Customers:** who never bought, who bought once and who keeps coming back
- **Messages:** AI writes a short message for each customer group

## Architecture

Spring Boot microservices behind an API gateway. Each service has a PostgreSQL database.


| Service             | Port | What it does                                                    |
|---------------------|------|-----------------------------------------------------------------|
| api-gateway         | 8080 | single entry point, checks the JWT, routes requests             |
| identity-service    | 8081 | register, login, issues JWT tokens                              |
| ingestion-service   | 8082 | uploads CSV files, maps columns, cleans rows, imports           |
| attribution-service | 8083 | links sales to sign-ups and channels, calculates the numbers    |
| insights-service    | 8084 | decides what to suggest, AI writes the advice and the messages  |
| frontend            | 5173 | the web page                                                    |

**Tech:** Java 25, Spring Boot 4, Spring Cloud Gateway, Spring Security (JWT), PostgreSQL 17,
Flyway, RabbitMQ, Docker Compose, Vue 3, TypeScript, Tabler, Groq

## AI and privacy

Java does the math and decides what to suggest. The AI only puts it into words, so it doesn't
calculate anything. Names, emails and phones are never sent to it, only the channel numbers,
the customer group and the owner's offer.

## Run it

You need Java 25, Node 22.18+ (or 24.12+), Docker and a free [Groq](https://console.groq.com) API key.

**1. Start PostgreSQL and RabbitMQ**

```bash
docker compose -f infra/docker-compose.yml up -d
```

**2. Start the services, each one in its own terminal**

```bash
cd services/identity-service && ./mvnw spring-boot:run
```

Do the same for `ingestion-service`, `attribution-service` and `api-gateway`.
`insights-service` also needs the API key:

```bash
export GROQ_API_KEY=your-key
cd services/insights-service && ./mvnw spring-boot:run
```

**3. Start the frontend**

```bash
cd frontend && npm install && npm run dev
```

Open http://localhost:5173 and create an account.
