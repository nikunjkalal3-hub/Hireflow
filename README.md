# HireFlow

A backend REST API built with Java and Spring Boot to help users manage and track their job applications.

## Tech Stack

- **Language:** Java
- **Framework:** Spring Boot
- **Database:** PostgreSQL
- **ORM:** Spring Data JPA / Hibernate
- **Security:** Spring Security, JWT Authentication
- **Password Hashing:** BCrypt
- **Build Tool:** Maven
- **API Testing:** Postman
- **Testing:** JUnit, Mockito, MockMvc

## Features

- User registration and login
- Secure password hashing with BCrypt
- JWT-based authentication
- Refresh token rotation and revocation
- Logout and logout from all sessions
- Create, read, update, and delete job applications
- Filter applications by status and location
- Search by company name and job title
- Pagination and dynamic sorting
- User-specific application access
- Centralized exception handling
- Automated tests

## Application Statuses

- APPLIED
- INTERVIEW
- OFFERED
- REJECTED
- WITHDRAWN

## Configuration

The application uses environment variables for sensitive configuration.

Set these environment variables before running:

- `DB_PASSWORD` — PostgreSQL password
- `JWT_SECRET` — JWT signing secret

Configure your PostgreSQL database:

```sql
CREATE DATABASE hireflow;
```

The default database connection is:

`jdbc:postgresql://localhost:5432/hireflow`

## Running the Application

Clone the repository:

```bash
git clone YOUR_REPOSITORY_URL
cd HireFlow
```

Run the application on Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

The API runs at:

`http://localhost:8021`

## Running Tests

Set the required environment variables, then execute:

```powershell
.\mvnw.cmd clean test
```

## API Overview

Base URL: `http://localhost:8021`

### Authentication

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/auth/register` | Register a user |
| POST | `/api/auth/login` | Login |
| POST | `/api/auth/refresh` | Refresh tokens |
| POST | `/api/auth/logout` | Logout |
| POST | `/api/auth/logout-all` | Revoke all sessions |

### Job Applications

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/applications` | Create application |
| GET | `/api/applications` | Get all applications |
| GET | `/api/applications/{id}` | Get application by ID |
| PUT | `/api/applications/{id}` | Update application |
| DELETE | `/api/applications/{id}` | Delete application |
| GET | `/api/applications/filter` | Filter applications |
| GET | `/api/applications/page` | Paginate and sort |
| GET | `/api/applications/search/company` | Search by company |
| GET | `/api/applications/search/job-title` | Search by job title |

Protected endpoints require a valid access token in the Authorization header:

`Authorization: Bearer YOUR_ACCESS_TOKEN`

## Testing

The project includes automated tests using JUnit and Spring Boot testing tools.

Latest verified test result: **43 tests passed, 0 failures, 0 errors.**

## Project Status

This project is being developed as a backend portfolio project, with a focus on REST API design, authentication, database operations, and testing.