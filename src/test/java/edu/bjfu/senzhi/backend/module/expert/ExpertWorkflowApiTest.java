package edu.bjfu.senzhi.backend.module.expert;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.bjfu.senzhi.backend.config.AuthInterceptor;
import edu.bjfu.senzhi.backend.module.auth.service.UserQueryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.support.TestPropertySourceUtils;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.web.context.WebApplicationContext;

import javax.sql.DataSource;
import java.util.Map;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;

@SpringJUnitConfig
@ContextConfiguration(locations = {"classpath:spring/applicationContext.xml", "classpath:spring/spring-mvc.xml"},
        initializers = ExpertWorkflowApiTest.IsolatedJdbc.class)
@WebAppConfiguration
@EnabledIfSystemProperty(named = "m6.test.instance", matches = "m6phase1_[a-f0-9]{32}")
@Transactional
class ExpertWorkflowApiTest {
    private static final String Q = "/api/expert/questions";
    private static final String V = "/api/expert/verifications";
    @Autowired private WebApplicationContext context;
    @Autowired private UserQueryService users;
    @Autowired private DataSource source;
    @Autowired private ObjectMapper json;
    private JdbcTemplate jdbc;
    private MockMvc mvc;

    public static class IsolatedJdbc implements ApplicationContextInitializer<ConfigurableApplicationContext> {
        @Override public void initialize(ConfigurableApplicationContext context) {
            int port = Integer.getInteger("m6.test.port", 0);
            String instance = System.getProperty("m6.test.instance", "");
            String password = System.getenv("M6_TEST_DB_PASSWORD");
            if (!instance.matches("m6phase1_[a-f0-9]{32}") || port < 49152 || port > 65535
                    || password == null || password.isEmpty()) {
                throw new IllegalStateException("Select the disposable M6 schema and login");
            }
            TestPropertySourceUtils.addInlinedPropertiesToEnvironment(context,
                    "jdbc.url=jdbc:mysql://127.0.0.1:" + port + "/senzhi_db?sslMode=DISABLED&allowPublicKeyRetrieval=true",
                    "jdbc.username=" + System.getProperty("m6.test.user", "m6_test"),
                    "jdbc.password=" + password);
        }
    }

    @BeforeEach void setup() {
        jdbc = new JdbcTemplate(source);
        String directory = jdbc.queryForObject("SELECT @@datadir", String.class);
        assertTrue(directory.replace('\\', '/').endsWith("/" + System.getProperty("m6.test.instance") + "/data/"));
        assertEquals("127.0.0.1", jdbc.queryForObject("SELECT @@bind_address", String.class));
        assertEquals(1, jdbc.queryForObject("SELECT @@foreign_key_checks", Integer.class));
        mvc = webAppContextSetup(context).build();
    }

    @Test void questionFlowWithAuthenticationAndPublication() throws Exception {
        MockHttpSession owner = session("user_demo"), admin = session("sysadmin");
        MockHttpSession botany = session("expert_botany"), zoology = session("expert_zoology");
        long first = expert("expert_botany"), second = expert("expert_zoology");
        call(get(Q + "/mine"), null, 401);
        long id = send(post(Q), owner, "{\"title\":\"Private case\",\"body\":\"Do not expose secret draft\"}", 200).asLong();
        String path = Q + "/" + id;
        call(get(path), zoology, 404);
        send(post(path + "/close"), owner, version(0), 409);
        send(post(path + "/assign"), admin, assignment(0, first), 200);
        send(post(path + "/assign"), admin, assignment(0, second), 409);
        JsonNode offered = call(get(path), botany, 200);
        assertTrue(offered.path("body").isNull());
        send(post(path + "/accept"), zoology, version(1), 404);
        send(post(path + "/decline"), botany, "{\"version\":1,\"reason\":\"Outside specialty\"}", 200);
        send(post(path + "/assign"), admin, assignment(2, second), 200);
        send(post(path + "/accept"), zoology, version(3), 200);
        send(post(path + "/answer"), botany, content(4, "Unauthorized"), 404);
        send(post(path + "/request-supplement"), zoology, content(4, "Provide details"), 200);
        send(post(path + "/supplement"), owner, content(5, "Supplement"), 200);
        send(post(path + "/answer"), zoology, content(6, "Private answer"), 200);
        send(post(path + "/close"), owner, version(7), 200);
        assertEquals("CLOSED", call(get(path), owner, 200).path("status").asText());
        call(get(Q + "/public/" + id), null, 404);
        send(put(path + "/publication"), owner, "{\"version\":8,\"visibility\":\"PUBLIC\","
                + "\"title\":\"Public case\",\"question\":\"A safe summary\",\"answer\":\"A safe answer\"}", 200);
        JsonNode published = call(get(Q + "/public/" + id), null, 200);
        assertEquals("A safe answer", published.path("answerBody").asText());
        assertFalse(published.has("files"));
        assertFalse(published.toString().contains("secret draft"));
        assertEquals(1, call(get(Q + "/public").param("keyword", "Public case"), null, 200).path("total").asInt());
        assertEquals(6, jdbc.queryForObject("SELECT COUNT(*) FROM sys_notification WHERE biz_type='EXPERT_Q' AND biz_id=?",
                Integer.class, id));
        send(post(path + "/archive"), owner, version(9), 200);
        call(get(Q + "/public/" + id), null, 404);
    }

    @Test void certificationRejectsAndReappliesWhileMissingM1GrantFailsClosed() throws Exception {
        MockHttpSession owner = session("user_demo"), admin = session("sysadmin");
        long applicant = user("user_demo");
        long id = call(get("/api/expert/applications/me"), owner, 200).path("id").asLong();
        String review = "/api/expert/admin/applications/" + id + "/review";
        String approve = "{\"decision\":\"APPROVED\"}";
        send(post(review), owner, approve, 403);
        send(post(review), admin, approve, 409);
        assertEquals("PENDING_REVIEW", call(get("/api/expert/applications/" + id), owner, 200).path("status").asText());
        assertFalse(users.findRoleCodes(applicant).contains("EXPERT"));
        send(post(review), admin, "{\"decision\":\"REJECTED\",\"note\":\"More evidence required\"}", 200);
        jdbc.update("INSERT INTO sys_file (original_name,stored_name,storage_path,file_ext,mime_type,media_category,file_size,access_scope,uploader_id)"
                + " VALUES ('Proof.pdf','m6-phase2-test-proof','isolated/proof.pdf','pdf','application/pdf','DOC',1,'PRIVATE',?)", applicant);
        long fileId = jdbc.queryForObject("SELECT id FROM sys_file WHERE stored_name='m6-phase2-test-proof'", Long.class);
        String application = "{\"specialty\":\"Botany\",\"bio\":\"Study record\",\"fileIds\":[" + fileId + "]}";
        long newId = send(post("/api/expert/applications"), owner, application, 200).asLong();
        assertNotEquals(id, newId);
        assertEquals(1, call(get("/api/expert/applications/" + newId), owner, 200).path("files").size());
        send(post("/api/expert/applications"), owner, application, 409);
    }

    @Test void transferChecksM3OwnershipAndDoesNotDuplicate() throws Exception {
        MockHttpSession owner = session("user_demo");
        jdbc.update("INSERT INTO qa_chat_session(user_id,title) VALUES (?,'phase2-transfer')", user("user_demo"));
        long sessionId = jdbc.queryForObject("SELECT id FROM qa_chat_session WHERE title='phase2-transfer'", Long.class);
        jdbc.update("INSERT INTO qa_chat_message(session_id,role,content) VALUES (?,'USER','Original plant question'),"
                + "(?,'ASSISTANT','Original AI answer')", sessionId, sessionId);
        long message = jdbc.queryForObject("SELECT id FROM qa_chat_message WHERE session_id=? AND role='ASSISTANT'",
                Long.class, sessionId);
        String command = "{\"sessionId\":" + sessionId + ",\"messageId\":" + message + ",\"background\":\"Additional context\"}";
        send(post(Q + "/ai-transfer"), session("expert_botany"), command, 404);
        long id = send(post(Q + "/ai-transfer"), owner, command, 200).asLong();
        assertEquals(id, send(post(Q + "/ai-transfer"), owner, command, 200).asLong());
        JsonNode detail = call(get(Q + "/" + id), owner, 200);
        assertEquals(message, detail.path("chatMessageId").asLong());
        assertTrue(detail.path("body").asText().contains("Original plant question"));
        assertEquals("Original AI answer", jdbc.queryForObject("SELECT content FROM qa_chat_message WHERE id=?", String.class, message));
    }

    @Test void verificationUsesRealIdentificationHistoryAndSpecies() throws Exception {
        MockHttpSession owner = session("superadmin"), admin = session("sysadmin"), expert = session("expert_botany");
        long ownerId = user("superadmin");
        Map<String,Object> candidate = jdbc.queryForMap("SELECT r.id resultId,t.id taskId FROM ai_identify_result r"
                + " JOIN ai_identify_task t ON t.id=r.task_id AND t.status='SUCCESS' WHERE t.user_id=?"
                + " AND r.is_deleted=0 AND NOT EXISTS (SELECT 1 FROM exp_verification_request v WHERE v.requester_user_id=t.user_id"
                + " AND v.identify_result_id=r.id AND v.status<>'COMPLETED') ORDER BY r.id LIMIT 1", ownerId);
        long result = ((Number) candidate.get("resultId")).longValue();
        String originalSql = "SELECT * FROM ai_identify_result WHERE id=?";
        Map<String,Object> original = jdbc.queryForMap(originalSql, result);
        String command = "{\"identifyTaskId\":" + candidate.get("taskId") + ",\"identifyResultId\":" + result + ",\"note\":\"Review candidate\"}";
        long id = send(post(V), owner, command, 200).asLong();
        send(post(V), owner, command, 409);
        String path = V + "/" + id;
        call(get(path), session("user_demo"), 404);
        assertEquals(result, call(get(path + "/source"), owner, 200).path("id").asLong());
        send(post(path + "/assign"), admin, assignment(0, expert("expert_botany")), 200);
        send(post(path + "/decisions"), session("expert_zoology"), "{\"version\":1,\"conclusion\":\"INCONCLUSIVE\",\"opinion\":\"not assigned\"}", 404);
        send(post(path + "/decisions"), expert, "{\"version\":1,\"conclusion\":\"NEEDS_SUPPLEMENT\",\"opinion\":\"Need context\"}", 200);
        send(post(path + "/supplement"), owner, content(2, "Evidence context"), 200);
        send(post(path + "/decisions"), expert, "{\"version\":3,\"conclusion\":\"CONFIRMED\",\"speciesId\":99999999,\"opinion\":\"Invalid\"}", 400);
        long species = jdbc.queryForObject("SELECT MIN(id) FROM bio_species WHERE status=1 AND is_deleted=0", Long.class);
        send(post(path + "/decisions"), expert, "{\"version\":3,\"conclusion\":\"CONFIRMED\",\"speciesId\":" + species
                + ",\"opinion\":\"Confirmed by evidence\"}", 200);
        JsonNode rounds = call(get(path + "/history"), owner, 200);
        assertEquals(2, rounds.size());
        assertEquals("Evidence context", rounds.get(0).path("supplement").asText());
        assertEquals(species, rounds.get(1).path("speciesId").asLong());
        assertEquals(original, jdbc.queryForMap(originalSql, result));
    }

    @Test void observationReviewRequiresTheActualOwnerAndUnit() throws Exception {
        Map<String, Object> task = jdbc.queryForMap("SELECT t.id taskId,t.org_id unitId,t.executor_id executorId,u.username"
                + " FROM field_task t JOIN sys_user u ON u.id=t.executor_id JOIN org_member m"
                + " ON m.user_id=u.id AND m.org_id=t.org_id WHERE m.status='ACTIVE' AND m.is_deleted=0"
                + " AND u.status=1 AND u.is_deleted=0 ORDER BY t.id LIMIT 1");
        long unit = ((Number) task.get("unitId")).longValue();
        jdbc.update("INSERT INTO field_observation(task_id,executor_id,unit_id,observe_at,status,remark)"
                + " VALUES (?,?,?,CURRENT_TIMESTAMP,'SUBMITTED','m6-phase2-observation')",
                task.get("taskId"), task.get("executorId"), unit);
        long observation = jdbc.queryForObject("SELECT id FROM field_observation WHERE remark='m6-phase2-observation'", Long.class);
        MockHttpSession owner = session((String) task.get("username"));
        String payload = "{\"observationId\":" + observation + ",\"observationUnitId\":" + unit + ",\"note\":\"Review observation\"}";
        send(post(V), session("user_demo"), payload, 403);
        long id = send(post(V), owner, payload, 200).asLong();
        assertEquals(observation, call(get(V + "/" + id + "/source").param("unitId", Long.toString(unit)),
                owner, 200).path("id").asLong());
        assertEquals(1, call(get(V + "/by-observation/" + observation), owner, 200).size());
        assertEquals(0, call(get(V + "/by-observation/" + observation), session("user_demo"), 200).size());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void simultaneousAssignmentsAndPartialBatchArchiveUseIndependentTransactions() throws Exception {
        MockHttpSession owner = session("user_demo");
        long id = send(post(Q), owner, "{\"title\":\"Phase 2 race probe\",\"body\":\"Test concurrency\"}", 200).asLong();
        String path = Q + "/" + id;
        MockHttpSession firstAdmin = session("sysadmin"), secondAdmin = session("sysadmin");
        long botany = expert("expert_botany"), zoology = expert("expert_zoology");
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService threads = Executors.newFixedThreadPool(2);
        int first;
        int second;
        try {
            Future<Integer> a = threads.submit(() -> raceAssignment(start, path, firstAdmin, botany));
            Future<Integer> b = threads.submit(() -> raceAssignment(start, path, secondAdmin, zoology));
            start.countDown();
            first = a.get(15, TimeUnit.SECONDS);
            second = b.get(15, TimeUnit.SECONDS);
        } finally {
            threads.shutdownNow();
        }
        assertTrue((first == 200 && second == 409) || (first == 409 && second == 200));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM exp_assignment WHERE active_question_id=?",
                Integer.class, id));
        MockHttpSession expert = session(first == 200 ? "expert_botany" : "expert_zoology");
        send(post(path + "/accept"), expert, version(1), 200);
        send(post(path + "/answer"), expert, content(2, "Verified"), 200);
        send(post(path + "/close"), owner, version(3), 200);
        JsonNode batch = send(post(Q + "/batch-archive"), owner, "{\"items\":[{\"id\":" + id
                + ",\"version\":4},{\"id\":" + id + ",\"version\":4}]}", 200);
        assertEquals(1, batch.path("successCount").asInt());
        assertEquals(1, batch.path("failCount").asInt());
        call(get(path), owner, 404);
    }

    private int raceAssignment(CountDownLatch start, String path, MockHttpSession admin, long expertId) throws Exception {
        assertTrue(start.await(5, TimeUnit.SECONDS));
        return mvc.perform(post(path + "/assign").session(admin).contentType(MediaType.APPLICATION_JSON)
                .content(assignment(0, expertId))).andReturn().getResponse().getStatus();
    }

    private long user(String name) { return jdbc.queryForObject("SELECT id FROM sys_user WHERE username=?", Long.class, name); }
    private long expert(String name) {
        return jdbc.queryForObject("SELECT id FROM exp_profile WHERE user_id=?", Long.class, user(name));
    }
    private MockHttpSession session(String name) {
        MockHttpSession session = new MockHttpSession(context.getServletContext());
        session.setAttribute(AuthInterceptor.SESSION_USER_KEY, users.getLoginUser(user(name)));
        return session;
    }
    private String version(int version) { return "{\"version\":" + version + "}"; }
    private String assignment(int version, long expertId) {
        return "{\"version\":" + version + ",\"expertId\":" + expertId + "}";
    }
    private String content(int version, String text) {
        return "{\"version\":" + version + ",\"text\":\"" + text + "\"}";
    }
    private JsonNode send(MockHttpServletRequestBuilder request, MockHttpSession session, String body, int expected)
            throws Exception {
        return call(request.contentType(MediaType.APPLICATION_JSON).content(body), session, expected);
    }
    private JsonNode call(MockHttpServletRequestBuilder request, MockHttpSession session, int expected) throws Exception {
        if (session != null) { request.session(session); }
        MvcResult result = mvc.perform(request).andReturn();
        String response = result.getResponse().getContentAsString();
        assertEquals(expected, result.getResponse().getStatus(), response);
        return json.readTree(response).path("data");
    }
}
