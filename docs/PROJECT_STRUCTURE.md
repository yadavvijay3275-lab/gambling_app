# Project structure and data flow

```text
The-Felt-Table/
├── frontend/
│   ├── index.html, login.html, register.html, games.html, history.html
│   ├── public/
│   │   ├── css/style.css
│   │   └── js/                 # Vanilla browser scripts and API URL/session helper
│   ├── src/                    # Reserved for reusable frontend modules/assets
│   ├── package.json, server.mjs, build.mjs, .env.example, README.md
├── backend/
│   ├── src/main/java/com/gamble/
│   │   ├── controller/         # HTTP API endpoints
│   │   ├── service/            # Authentication, games, refill, history rules
│   │   ├── repository/         # Spring Data persistence
│   │   ├── model/              # JPA entities
│   │   ├── dto/, config/, exception/
│   │   └── src/main/resources/ # API/database configuration (no frontend assets)
│   ├── pom.xml, .env.example, README.md
├── database/
│   ├── migrations/             # PostgreSQL migration scripts
│   └── schema/README.md
└── docs/
```

The browser loads the static pages from the Node.js development server or a static host. `public/js/api-config.js` reads the API base URL from the `api-base-url` meta tag, which the frontend build script fills from `VITE_API_BASE_URL`, and wraps API calls with `credentials: include`, so the browser sends the backend's session cookie. The backend accepts credentialed CORS requests only from configured exact origins. It authenticates requests through the session, validates game inputs, calculates outcomes, updates balances, and saves each round. The frontend never decides wins or rewards.

Registration and login create the server session. Dashboard, games, refill status, and history request authenticated API endpoints. History queries are scoped to the signed-in user. JavaScript does not store passwords or session tokens.

The app is educational and uses virtual demo credits only.
