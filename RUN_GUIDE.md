# Countdown Application

This is a countdown application with a Spring Boot backend and a Svelte frontend.

## Prerequisites

- Java 21
- Maven
- Node.js and npm
- PostgreSQL (configured in `src/main/resources/application.yaml`)

## How to Run

### 1. Start the Backend

Navigate to the root directory and run:

```bash
./mvnw spring-boot:run
```

The API will be available at `http://localhost:8080/api/countdowns`.

### 2. Set up the Frontend

Navigate to the `frontend` directory:

```bash
cd frontend
npm install
```

### 3. Run in Development Mode

To run the frontend with hot-reload:

```bash
npm run dev
```

The frontend will be available at `http://localhost:5173`. It is configured to communicate with the backend at `http://localhost:8080`.

### 4. Build for Production

To build the static files and serve them via Spring Boot:

```bash
npm run build
```

This will output the static files to `src/main/resources/static`. After building, restart the Spring Boot application, and the app will be served at `http://localhost:8080`.
