# VDU frontend

The frontend is a separate React, TypeScript, and Vite application.

## Requirements

- Node.js 22.12 or newer
- npm (included with Node.js)

## Setup

From the repository root:

```sh
cd frontend
npm install
cp .env.example .env
npm run dev
```

Vite prints the local development URL after it starts.

## Backend API URL

Set `VITE_API_BASE_URL` in `frontend/.env` to the backend API base URL. The
development default is `http://localhost:8080/api`, as shown in `.env.example`.
Vite exposes variables with the `VITE_` prefix to frontend code. Restart the
development server after changing the value.
