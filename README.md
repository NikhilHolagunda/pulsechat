# PulseChat — Real-Time Chat

Real-time chat rooms over WebSocket / STOMP, with messages persisted to PostgreSQL.

> **Stack:** React 18 + Vite + StompJS · Spring Boot 3.3 (Java 17) · Spring WebSocket · Spring Data JPA · PostgreSQL 15

## Live demo
- Frontend: `https://pulsechat-nikhil.vercel.app`
- API + WS: `https://pulsechat-api.onrender.com`

## Start here (Windows, one click)

1. Install and open [Docker Desktop](https://www.docker.com/products/docker-desktop/).
2. Double-click **`Start PulseChat.bat`**. The first start takes a few minutes.
3. Your browser opens http://localhost:5173. Pick a name and a room. Open a second browser window to
   chat with yourself in real time.
4. When you are done, double-click **`Stop PulseChat.bat`**. Your messages are kept.

## Tests

Every push and pull request runs the backend tests and the frontend build on GitHub Actions. The
backend tests start a real PostgreSQL in Docker (Testcontainers), send messages over STOMP/SockJS and
read the history over REST. To run them yourself (Docker must be running):

```bash
cd backend && mvn verify
```

---

## 1. Requirements analysis

### Problem
Plenty of chat tutorials use polling or fake data. PulseChat shows a real WebSocket pipeline with persistence and reconnection — what a working chat actually needs.

### Functional requirements
| ID | Requirement |
|----|-------------|
| FR-1 | A user picks a username and joins one of several rooms |
| FR-2 | Messages broadcast to all clients in the same room within ~100ms |
| FR-3 | Messages are persisted to PostgreSQL |
| FR-4 | Past N messages are loaded when joining a room |
| FR-5 | Active user count per room is shown and updates live |
| FR-6 | Auto-reconnect on lost connection |
| FR-7 | Typing indicators (per room, ephemeral) |

### Non-functional requirements
- Backpressure: 100+ concurrent clients per room without degradation on a single instance.
- STOMP over SockJS for browser compatibility / fallback.
- CORS limited to deployed frontend origin.
- DTOs separate from entities at the wire.

---

## 2. User stories

| ID | As a... | I want... | Acceptance criteria |
|----|---------|-----------|---------------------|
| US-1 | new user | to join a room with a chosen name | Form accepts name + room; UI navigates to room view |
| US-2 | user in a room | to see the last messages immediately | GET /api/rooms/{room}/messages returns ≥0 rows; UI renders them |
| US-3 | user in a room | to send a message and see it in everyone else's window | Publishing to /app/chat.send.{room} broadcasts to /topic/room.{room} |
| US-4 | user in a room | to see who is typing | Publishing to /app/chat.typing.{room} broadcasts ephemeral typing event |
| US-5 | user with flaky network | the client to reconnect automatically | Stomp client reconnect delay 5s |
| US-6 | user | to leave the room cleanly | Disconnect causes presence count to decrement |

---

## 3. Architecture

```
React + StompJS  ◄──── WebSocket / STOMP ────►  Spring Boot  ──── JPA ────►  PostgreSQL
   (Vercel)         (SockJS fallback)            (Render, sticky session)
                                              ▲
                                              │  in-memory broker (STOMP /topic, /queue)
                                              ▼
                                        room presence map
```

### Topics & destinations

| Direction | Destination | Payload |
|-----------|-------------|---------|
| C→S send | `/app/chat.send.{room}` | `{ user, content }` |
| S→C broadcast | `/topic/room.{room}` | `MessageDto` |
| C→S typing | `/app/chat.typing.{room}` | `{ user, isTyping }` |
| S→C typing | `/topic/typing.{room}` | `{ user, isTyping }` |
| S→C presence | `/topic/presence.{room}` | `{ count, users }` |

REST: `GET /api/rooms/{room}/messages?limit=50` returns recent history.

---

## 4. Project layout

```
pulsechat/
├── backend/
│   ├── pom.xml
│   ├── Dockerfile
│   └── src/main/
│       ├── java/com/nikhil/pulsechat/
│       │   ├── PulseChatApplication.java
│       │   ├── config/{WebSocketConfig,CorsConfig}.java
│       │   ├── controller/{ChatController,RoomController}.java
│       │   ├── model/Message.java
│       │   ├── repo/MessageRepository.java
│       │   └── dto/{MessageDto,TypingDto,PresenceDto}.java
│       └── resources/application.yml
├── frontend/
│   ├── package.json
│   └── src/{App.jsx, components/{Lobby,Room}.jsx, api/stomp.js}
├── database/schema.sql
└── README.md
```

---

## 5. Local development

```bash
# 1. Database
createdb pulsechat
psql pulsechat -f database/schema.sql

# 2. Backend
cd backend
export DATABASE_URL=jdbc:postgresql://localhost:5432/pulsechat DB_USER=postgres DB_PASS=postgres
mvn spring-boot:run                    # http://localhost:8080

# 3. Frontend
cd ../frontend
npm install
echo "VITE_API_URL=http://localhost:8080" > .env.local
npm run dev                             # http://localhost:5173
```

---

## 6. Deployment notes

- Render free tier supports WebSockets but not sticky sessions across instances; keep instance count = 1, or use a real STOMP broker (RabbitMQ/Redis) for horizontal scaling.
- Database: `render.yaml` gives the app `DB_HOST`, `DB_PORT` and `DB_NAME`, and it builds the `jdbc:` URL from them. Don't paste Render's `postgres://` connection string into `DATABASE_URL`; Spring needs one that starts with `jdbc:`.
- Vercel does not support WebSockets — only the frontend is hosted there. The frontend points to the Render WS URL.
