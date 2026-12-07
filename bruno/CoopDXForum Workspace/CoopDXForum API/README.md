# CoopDXForum API - Bruno

## Import

Replace the previous `CoopDXForum API` collection folder with this one, or in Bruno choose
**Workspace > Import Workspace > From ZIP File**. Select the `local` environment before sending
requests; it targets `http://localhost:8080` and defines the test password.

Start PostgreSQL and the Spring Boot backend before sending requests:

```powershell
docker compose -f .\backend\database\compose.yaml up -d
cd .\backend
.\mvnw.cmd spring-boot:run
```

## Authentication

Every route except `register`, `login` and `refresh` needs `Authorization: Bearer <access token>`.
Requests of the host use `{{accessToken}}`; requests of the invited player use `{{participantToken}}`.
Both tokens are stored automatically by the **Login** requests. Access tokens last 15 minutes: if a
request returns an unexpected `401`, run **Login host** / **Login invited user** again.
The identity always comes from the token: no `userId` is sent in a path or body.

## Suggested test order

1. **Auth / Register host** (stores `userId`) and **Register invited user** (stores `participantUserId`).
2. **Auth / Login host** and **Login invited user** (store the tokens). Then **Auth / Me** (protected call).
3. **Games / Create game** (the host is the token owner; stores `gameId`).
4. **Security / Game code before invitation** should return `403`.
5. **Events / Create event** (stores `eventId`), then **Invitations / Create invitation** (stores `invitationId`).
6. **Games / Get game code as invited user** should now return `200`.
7. **Invitations / List my upcoming invitations** and **Games / My games as invited user** (`joined: false`).
8. **Invitations / Mark invitation as joined** while the game is upcoming should return `409 Conflict`.
9. **Games / End game**, then **Mark invitation as joined** again; it should still return `409 Conflict`.
10. **Games / Update game** to move its start into the past and clear its end date, then rerun
    **Mark invitation as joined**; it should succeed (`joined: true`). Check **Get invitation**.
11. Run every request of the **Security** folder: each one has its expected status in its name.
12. **Auth / Refresh** (rotates both tokens), **Logout**, then **Refresh after logout** (`401`).
    Logout revokes the refresh token; the access token stays valid until it expires.
13. Delete test data in reverse dependency order: invitation, event, game, **Delete invited user**,
    **Delete user** (a user who still hosts a game cannot be deleted: `409`).

The register and login requests save IDs and tokens as Bruno runtime variables for the next requests.
