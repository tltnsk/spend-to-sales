# spend-to-sales

**Ad-to-Revenue Tracker for Small Businesses**

Small businesses advertise on Facebook, Google, newsletters and more, but they can't tell
which channel brings paying customers. Ad spend, sign-ups and sales sit in separate
spreadsheets, and attribution tools are expensive.

spend-to-sales lets the owner upload those spreadsheets as CSV files. The app cleans them,
links people across the files and shows, for each channel, whether it was worth the money.

# Architecture

Spring Boot microservices behind an API gateway, one PostgreSQL database per service.

| Service             | Port | What it does                                            |
|---------------------|------|---------------------------------------------------------|
| api-gateway         | 8080 | single entry point, checks the JWT, routes requests     |
| identity-service    | 8081 | register, login, issues JWT tokens                      |
| ingestion-service   | 8082 | uploads CSV files, maps columns, cleans rows, imports   |
| attribution-service | 8083 | links sales to sign-ups and channels *(in progress)*    |
| insights-service    | 8084 | AI summary of the numbers *(planned)*                   |

**Tech:** Java 25, Spring Boot 4, Spring Cloud Gateway, Spring Security (JWT), PostgreSQL 17,
Flyway, RabbitMQ, Docker Compose, Vue 3 

## Status

- [x] Register and login with JWT
- [x] API gateway with JWT check
- [x] CSV upload
- [x] Column mapping and cleaning (dates, amounts, emails, phones, names)
- [x] Import of valid rows to RabbitMQ
- [ ] Attribution: link sales to channels, per-channel numbers and verdict
- [ ] Frontend
- [ ] AI summary