# FINORA — Banking Account & Transaction System

**Finance Made Simple**

## 🎥 Project Demo Video

**The FINORA project presentation video has been uploaded and is available for review in the `docs` folder.**

**[▶ Watch FINORA Project Presentation Video](./docs/FINORA_Project_Presentation.mp4)**

The video explains the project objectives, technology stack, system architecture, banking modules, technical implementation, testing and learning outcomes.

FINORA is a Java full-stack banking application that demonstrates
REST API development, relational database management, financial
transaction integrity and responsive user interface design.

## Features

- Customer registration and KYC status management
- Individual and joint account creation
- Savings, Current, NRE and NRO accounts
- Deposits and withdrawals
- Internal fund transfers
- Monthly savings interest calculation at 4% per annum
- Account balance and transaction summary
- Transaction and interest history
- Duplicate transaction and interest processing prevention
- Responsive fintech-inspired user interface

## Technology Stack

| Technology | Purpose |
|---|---|
| Java 21 | Backend programming |
| Spring Boot | REST API development |
| Spring Data JPA | Database interaction |
| Angular | Frontend development |
| TypeScript | Frontend programming |
| PostgreSQL | Database management |
| Git and GitHub | Version control |

## Project Structure

```text
banking-account-transaction-system/
├── backend/
├── frontend/
├── database/
├── .gitignore
└── README.md
```

## How to Run

### Database

Create a PostgreSQL database named `banking_system_db`.

Execute the numbered schema scripts from 01 through 07 in the database folder and configure your local database credentials in `application-local.properties` under `backend/src/main/resources/`.

### Backend

```powershell
cd backend
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

Backend: http://localhost:8080

### Frontend

Open a separate terminal from the project root.

```powershell
cd frontend
npm install
npm start
```

Frontend: http://localhost:4200

## Testing

- 73 backend automated tests passed.
- 65 frontend automated tests passed.
- 12 REST API endpoints implemented and tested.
- Full-stack integration testing completed.
- Financial balance reconciliation verified.

## Project Purpose

FINORA is a Java full-stack banking application that demonstrates REST API development, relational database management, financial transaction integrity and responsive user interface design.
This application is intended for educational purposes and is not a production banking platform. Authentication and authorization are outside its current scope.

---

**FINORA | Banking Account & Transaction System | 2026**