# Frontend

The frontend is the existing vanilla HTML, CSS, and JavaScript application, hosted independently from the backend. Page entry points are `index.html`, `login.html`, `register.html`, `games.html`, and `history.html`. Shared static scripts and styles live under `public/js` and `public/css`. The development server and build use Node.js built-in modules; no frontend packages need to be installed.

## Development

```sh
npm run dev
```

The app is served at `http://127.0.0.1:5173`. Its local API URL defaults to the same host on port `8080`, matching the session cookie's site. API requests include the session cookie; the backend must allow the frontend origin through CORS.

## Production build

```sh
npm run build
npm run preview
```

Deploy the generated `dist/` directory to any static host. Set `VITE_API_BASE_URL` in the environment at build time to the deployed backend URL. The backend's allowed-origin list and session-cookie settings must match the deployed frontend/backend domains and HTTPS setup.
