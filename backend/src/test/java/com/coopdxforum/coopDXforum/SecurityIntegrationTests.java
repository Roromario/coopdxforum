package com.coopdxforum.coopDXforum;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests d'intégration de l'authentification et des règles d'autorisation.
 * Chaque test est annulé (rollback) à la fin : la base de dev n'est pas modifiée.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SecurityIntegrationTests {

    private static final String PASSWORD = "motdepasse123";
    private static final String GAME_CODE = "SECRET42";

    @Autowired
    private MockMvc mockMvc;

    // ------------------------------------------------------------------ register

    @Test
    void registerReturnsProfileWithoutPasswordHash() throws Exception {
        String nickname = "reg" + shortId();
        String body = registerBody(nickname, nickname + "@test.fr");

        call(post("/api/auth/register"), null, body)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nickname").value(nickname))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void registerWithInvalidDataReturns400WithFieldErrors() throws Exception {
        call(post("/api/auth/register"), null, registerBody("x", "pasunmail", "court"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.nickname").exists())
                .andExpect(jsonPath("$.errors.mailAddress").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void registerWithExistingMailReturns409() throws Exception {
        TestUser existing = createUser("dup");

        call(post("/api/auth/register"), null, registerBody("autre" + shortId(), existing.mail()))
                .andExpect(status().isConflict());
    }

    // --------------------------------------------------------------------- login

    @Test
    void loginWithValidCredentialsReturnsTokens() throws Exception {
        TestUser user = createUser("login");

        login(user.mail(), PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").exists())
                .andExpect(jsonPath("$.refreshToken").exists())
                .andExpect(jsonPath("$.tokenType").value("Bearer"));
    }

    @Test
    void loginWithWrongPasswordReturns401() throws Exception {
        TestUser user = createUser("badpwd");

        login(user.mail(), "mauvaismdp1")
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Identifiants invalides."));
    }

    @Test
    void loginWithUnknownMailReturnsSame401() throws Exception {
        // Même message que pour un mauvais mot de passe : on ne révèle pas si le compte existe.
        login("inconnu" + shortId() + "@test.fr", PASSWORD)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Identifiants invalides."));
    }

    // ------------------------------------------------------------- accès sans token

    @Test
    void protectedEndpointsWithoutTokenReturn401() throws Exception {
        for (String url : new String[] {
                "/api/games", "/api/users", "/api/events", "/api/invitations", "/api/auth/me" }) {
            call(get(url), null, null).andExpect(status().isUnauthorized());
        }
        call(post("/api/games"), null, "{}").andExpect(status().isUnauthorized());
    }

    @Test
    void invalidTokenReturns401() throws Exception {
        call(get("/api/games"), "abc", null).andExpect(status().isUnauthorized());
    }

    @Test
    void meReturnsAuthenticatedUser() throws Exception {
        TestUser user = createUser("me");

        call(get("/api/auth/me"), user.accessToken(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(user.id()))
                .andExpect(jsonPath("$.mailAddress").value(user.mail()));
    }

    // ------------------------------------------------------------ refresh / logout

    @Test
    void refreshRotatesTokenAndRejectsReuse() throws Exception {
        TestUser user = createUser("refresh");
        String body = refreshBody(user.refreshToken());

        call(post("/api/auth/refresh"), null, body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").exists());
        // Le même refresh token ne peut pas servir deux fois.
        call(post("/api/auth/refresh"), null, body).andExpect(status().isUnauthorized());
    }

    @Test
    void logoutRevokesRefreshToken() throws Exception {
        TestUser user = createUser("logout");
        String body = refreshBody(user.refreshToken());

        call(post("/api/auth/logout"), user.accessToken(), body).andExpect(status().isNoContent());
        call(post("/api/auth/refresh"), null, body).andExpect(status().isUnauthorized());
    }

    // ------------------------------------------- ressources d'un autre utilisateur

    @Test
    void userCannotModifyOrDeleteAnotherUsersGame() throws Exception {
        TestUser host = createUser("host");
        TestUser other = createUser("other");
        int gameId = createGame(host);
        String update = "{\"type\":\"pirate\",\"dateStartGame\":\"2030-01-01T20:00:00\"}";

        call(put("/api/games/" + gameId), other.accessToken(), update).andExpect(status().isForbidden());
        call(delete("/api/games/" + gameId), other.accessToken(), null).andExpect(status().isForbidden());
        // L'hôte, lui, peut.
        call(put("/api/games/" + gameId), host.accessToken(), update)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("pirate"));
    }

    @Test
    void gameCodeOnlyForHostAndParticipants() throws Exception {
        TestUser host = createUser("host");
        TestUser invitee = createUser("invitee");
        TestUser stranger = createUser("stranger");
        int gameId = createGame(host);
        int eventId = createEvent(host, gameId);
        invite(host, invitee.id(), eventId);
        String url = "/api/games/" + gameId + "/code";

        call(get(url), host.accessToken(), null).andExpect(status().isOk()).andExpect(content().string(GAME_CODE));
        call(get(url), invitee.accessToken(), null).andExpect(status().isOk()).andExpect(content().string(GAME_CODE));
        call(get(url), stranger.accessToken(), null).andExpect(status().isForbidden());
    }

    @Test
    void gamesNeverExposeCodeInGenericEndpoints() throws Exception {
        TestUser host = createUser("host");
        TestUser other = createUser("other");
        int gameId = createGame(host);

        call(get("/api/games/" + gameId), other.accessToken(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").doesNotExist());
        call(get("/api/games"), other.accessToken(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].code").doesNotExist());
    }

    @Test
    void userListDoesNotExposeMailAddresses() throws Exception {
        TestUser user = createUser("list");

        call(get("/api/users"), user.accessToken(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].mailAddress").doesNotExist());
    }

    @Test
    void userCannotModifyOrDeleteAnotherProfile() throws Exception {
        TestUser victim = createUser("victim");
        TestUser attacker = createUser("attacker");
        String update = "{\"nickname\":\"hacked\",\"mailAddress\":\"hack@test.fr\"}";

        call(put("/api/users/" + victim.id()), attacker.accessToken(), update).andExpect(status().isForbidden());
        call(delete("/api/users/" + victim.id()), attacker.accessToken(), null).andExpect(status().isForbidden());
    }

    @Test
    void postUsersIsNoLongerAvailable() throws Exception {
        TestUser user = createUser("nopost");

        call(post("/api/users"), user.accessToken(), "{}").andExpect(status().isMethodNotAllowed());
    }

    @Test
    void nonHostCannotCreateEventOrInviteSelf() throws Exception {
        TestUser host = createUser("host");
        TestUser other = createUser("other");
        int gameId = createGame(host);
        int eventId = createEvent(host, gameId);

        call(post("/api/events"), other.accessToken(),
                "{\"gameId\":" + gameId + ",\"description\":\"intrus\",\"status\":0}")
                .andExpect(status().isForbidden());
        call(post("/api/invitations"), other.accessToken(),
                "{\"userId\":" + other.id() + ",\"eventId\":" + eventId + "}")
                .andExpect(status().isForbidden());
    }

    @Test
    void onlyInviteeCanUpdateJoinedStatusAndOnlyPartiesCanReadInvitation() throws Exception {
        TestUser host = createUser("host");
        TestUser invitee = createUser("invitee");
        TestUser stranger = createUser("stranger");
        int gameId = createGame(host);
        int eventId = createEvent(host, gameId);
        int invitationId = invite(host, invitee.id(), eventId);
        String url = "/api/invitations/" + invitationId;

        call(get(url), stranger.accessToken(), null).andExpect(status().isForbidden());
        call(get(url), invitee.accessToken(), null).andExpect(status().isOk());
        call(get(url), host.accessToken(), null).andExpect(status().isOk());

        String joined = "{\"joined\":false}";
        call(put(url + "/joined"), host.accessToken(), joined).andExpect(status().isForbidden());
        call(put(url + "/joined"), invitee.accessToken(), joined).andExpect(status().isOk());
    }

    // ------------------------------------------------------------------- helpers

    private record TestUser(int id, String mail, String accessToken, String refreshToken) {}

    private TestUser createUser(String prefix) throws Exception {
        String nickname = prefix + shortId();
        String mail = nickname + "@test.fr";

        MvcResult registered = call(post("/api/auth/register"), null, registerBody(nickname, mail))
                .andExpect(status().isCreated()).andReturn();
        int id = JsonPath.read(registered.getResponse().getContentAsString(), "$.id");

        MvcResult logged = login(mail, PASSWORD).andExpect(status().isOk()).andReturn();
        String tokens = logged.getResponse().getContentAsString();
        String accessToken = JsonPath.read(tokens, "$.accessToken");
        String refreshToken = JsonPath.read(tokens, "$.refreshToken");
        return new TestUser(id, mail, accessToken, refreshToken);
    }

    private int createGame(TestUser host) throws Exception {
        String body = "{\"type\":\"coop\",\"code\":\"" + GAME_CODE + "\",\"dateStartGame\":\"2030-01-01T20:00:00\"}";
        return idOf(call(post("/api/games"), host.accessToken(), body).andExpect(status().isOk()));
    }

    private int createEvent(TestUser host, int gameId) throws Exception {
        String body = "{\"gameId\":" + gameId + ",\"description\":\"soiree\",\"status\":0}";
        return idOf(call(post("/api/events"), host.accessToken(), body).andExpect(status().isOk()));
    }

    private int invite(TestUser host, int userId, int eventId) throws Exception {
        String body = "{\"userId\":" + userId + ",\"eventId\":" + eventId + "}";
        return idOf(call(post("/api/invitations"), host.accessToken(), body).andExpect(status().isOk()));
    }

    private int idOf(ResultActions actions) throws Exception {
        return JsonPath.read(actions.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private ResultActions login(String mail, String password) throws Exception {
        String body = "{\"mailAddress\":\"%s\",\"password\":\"%s\"}".formatted(mail, password);
        return call(post("/api/auth/login"), null, body);
    }

    private ResultActions call(MockHttpServletRequestBuilder request, String token, String body) throws Exception {
        if (token != null) {
            request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mockMvc.perform(request);
    }

    private static String registerBody(String nickname, String mail) {
        return registerBody(nickname, mail, PASSWORD);
    }

    private static String registerBody(String nickname, String mail, String password) {
        return "{\"nickname\":\"%s\",\"mailAddress\":\"%s\",\"password\":\"%s\"}"
                .formatted(nickname, mail, password);
    }

    private static String refreshBody(String refreshToken) {
        return "{\"refreshToken\":\"%s\"}".formatted(refreshToken);
    }

    private static String shortId() {
        return UUID.randomUUID().toString().substring(0, 8);
    }
}