package edu.bjfu.senzhi.backend.module.expert;

import com.zaxxer.hikari.HikariDataSource;
import edu.bjfu.senzhi.backend.common.api.PageQuery;
import edu.bjfu.senzhi.backend.module.expert.dto.ExpertQuestionQuery;
import edu.bjfu.senzhi.backend.module.expert.dto.ExpertWorkbenchRow;
import edu.bjfu.senzhi.backend.module.expert.dto.PublicExpertQuestionRow;
import edu.bjfu.senzhi.backend.module.expert.entity.ExpertApplication;
import edu.bjfu.senzhi.backend.module.expert.entity.ExpertAssignment;
import edu.bjfu.senzhi.backend.module.expert.entity.ExpertProfile;
import edu.bjfu.senzhi.backend.module.expert.entity.ExpertQuestion;
import edu.bjfu.senzhi.backend.module.expert.entity.ExpertReply;
import edu.bjfu.senzhi.backend.module.expert.entity.Verification;
import edu.bjfu.senzhi.backend.module.expert.entity.VerificationRequest;
import edu.bjfu.senzhi.backend.module.expert.enums.ExpertApplicationStatus;
import edu.bjfu.senzhi.backend.module.expert.enums.ExpertAssignmentStatus;
import edu.bjfu.senzhi.backend.module.expert.enums.ExpertQuestionStatus;
import edu.bjfu.senzhi.backend.module.expert.enums.ExpertQuestionVisibility;
import edu.bjfu.senzhi.backend.module.expert.enums.ExpertReplyType;
import edu.bjfu.senzhi.backend.module.expert.enums.VerificationConclusion;
import edu.bjfu.senzhi.backend.module.expert.enums.VerificationRequestStatus;
import edu.bjfu.senzhi.backend.module.expert.mapper.ExpertApplicationMapper;
import edu.bjfu.senzhi.backend.module.expert.mapper.ExpertAssignmentMapper;
import edu.bjfu.senzhi.backend.module.expert.mapper.ExpertProfileMapper;
import edu.bjfu.senzhi.backend.module.expert.mapper.ExpertQuestionMapper;
import edu.bjfu.senzhi.backend.module.expert.mapper.ExpertReplyMapper;
import edu.bjfu.senzhi.backend.module.expert.mapper.VerificationMapper;
import edu.bjfu.senzhi.backend.module.expert.mapper.VerificationRequestMapper;
import org.apache.ibatis.session.SqlSessionFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@SpringJUnitConfig(ExpertMapperIntegrationTest.Config.class)
@EnabledIfSystemProperty(named = "m6.test.instance", matches = "m6phase1_[a-f0-9]{32}")
@Transactional
class ExpertMapperIntegrationTest {
    @Autowired private ExpertProfileMapper profiles;
    @Autowired private ExpertApplicationMapper applications;
    @Autowired private ExpertQuestionMapper questions;
    @Autowired private ExpertAssignmentMapper assignments;
    @Autowired private ExpertReplyMapper replies;
    @Autowired private VerificationRequestMapper requests;
    @Autowired private VerificationMapper verifications;
    @Autowired private DataSource dataSource;

    @Configuration
    @EnableTransactionManagement
    @MapperScan("edu.bjfu.senzhi.backend.module.expert.mapper")
    static class Config {
        @Bean(destroyMethod = "close")
        HikariDataSource dataSource() {
            String instance = System.getProperty("m6.test.instance", "");
            int port = Integer.getInteger("m6.test.port", 0);
            if (!instance.matches("m6phase1_[a-f0-9]{32}") || port < 49152 || port > 65535) {
                throw new IllegalStateException("Select a dedicated loopback M6 test instance");
            }
            HikariDataSource source = new HikariDataSource();
            source.setJdbcUrl("jdbc:mysql://127.0.0.1:" + port + "/senzhi_db");
            source.setUsername(System.getProperty("m6.test.user", "m6_test"));
            String password = System.getenv("M6_TEST_DB_PASSWORD");
            if (password == null || password.isEmpty()) {
                throw new IllegalStateException("Set M6_TEST_DB_PASSWORD for the isolated MySQL user");
            }
            source.setPassword(password);
            source.addDataSourceProperty("sslMode", "DISABLED");
            source.addDataSourceProperty("allowPublicKeyRetrieval", "true");
            source.setMaximumPoolSize(2);
            source.setConnectionTimeout(5000);
            try {
                JdbcTemplate jdbc = new JdbcTemplate(source);
                String directory = jdbc.queryForObject("SELECT @@datadir", String.class);
                if (directory == null || !directory.replace('\\', '/').endsWith("/" + instance + "/data/")
                        || !"127.0.0.1".equals(jdbc.queryForObject("SELECT @@bind_address", String.class))
                        || !Integer.valueOf(port).equals(jdbc.queryForObject("SELECT @@port", Integer.class))
                        || !Integer.valueOf(1).equals(jdbc.queryForObject("SELECT @@foreign_key_checks", Integer.class))) {
                    throw new IllegalStateException("The selected MySQL instance must be loopback-only with FKs enabled");
                }
            } catch (RuntimeException failure) {
                source.close();
                throw failure;
            }
            return source;
        }

        @Bean
        SqlSessionFactory sqlSessionFactory(DataSource source) throws Exception {
            SqlSessionFactoryBean factory = new SqlSessionFactoryBean();
            factory.setDataSource(source);
            factory.setConfigLocation(new ClassPathResource("spring/mybatis-config.xml"));
            factory.setMapperLocations(new PathMatchingResourcePatternResolver()
                    .getResources("classpath*:mapper/expert/*.xml"));
            return factory.getObject();
        }

        @Bean
        DataSourceTransactionManager transactionManager(DataSource source) {
            return new DataSourceTransactionManager(source);
        }
    }

    @Test
    void profilesApplicationsAndPendingUniqueness() {
        ExpertProfile botany = profile("expert_botany");
        assertEquals(botany.getUserId(), profiles.selectById(botany.getId()).getUserId());
        assertNotNull(profiles.selectByIdForUpdate(botany.getId()).getUpdatedAt());
        ExpertApplication approved = applications.selectLatestApproved(botany.getId());
        assertEquals(ExpertApplicationStatus.APPROVED, approved.getStatus());
        assertNotNull(approved.getReviewedAt());
        assertNull(approved.getPendingExpertId());

        ExpertProfile demo = profile("user_demo");
        ExpertApplication pending = applications.selectPending(demo.getId());
        assertEquals(demo.getId(), pending.getPendingExpertId());
        assertNotNull(pending.getBio());
        assertEquals(2, applications.selectHistory(demo.getId()).size());
        PageQuery first = new PageQuery();
        assertEquals(applications.countReviewPage(first), applications.selectReviewPage(first).size());
        assertThrows(DuplicateKeyException.class, () -> applications.insert(application(demo.getId())));

        Long admin = userId("sysadmin");
        assertEquals(1, applications.review(pending.getId(), demo.getId(), admin,
                ExpertApplicationStatus.REJECTED, "Missing proof"));
        assertEquals(0, applications.review(pending.getId(), demo.getId(), admin,
                ExpertApplicationStatus.APPROVED, null));
        ExpertApplication retry = application(demo.getId());
        assertEquals(1, applications.insert(retry));
        assertEquals(retry.getId(), applications.selectPending(demo.getId()).getId());
        assertEquals(3, applications.selectHistory(demo.getId()).size());
    }

    @Test
    void profileArchiveExcludesRowsAndProtectsPendingWork() {
        ExpertProfile other = new ExpertProfile();
        other.setUserId(userId("sysadmin"));
        assertEquals(1, profiles.insert(other));
        assertNotNull(other.getId());
        assertEquals(1, profiles.archive(other.getId(), other.getUserId()));
        assertNull(profiles.selectById(other.getId()));
        assertNull(profiles.selectByUserId(other.getUserId()));
        assertEquals(0, profiles.archive(profile("user_demo").getId(), other.getUserId()));
        assertEquals(profiles.countActivePage(new PageQuery()),
                profiles.selectActivePage(new PageQuery()).size());
    }

    @Test
    void seededStatesPaginationAndReadProjectionsAreConsistent() {
        List<String> statuses = jdbc().queryForList(
                "SELECT status FROM exp_question WHERE is_deleted = 0 AND title LIKE 'M6 demo %'", String.class);
        assertEquals(10, statuses.size());
        assertEquals(EnumSet.allOf(ExpertQuestionStatus.class), statuses.stream()
                .map(ExpertQuestionStatus::valueOf).collect(Collectors.toSet()));
        Long owner = userId("user_demo");
        ExpertQuestionQuery filtered = new ExpertQuestionQuery();
        filtered.setKeyword("leaf");
        long count = questions.countOwnerPage(owner, filtered);
        assertTrue(count > 1);
        assertEquals(count, questions.selectOwnerPage(owner, filtered).size());
        filtered.setPageSize(1);
        filtered.setPage(2);
        assertEquals(1, questions.selectOwnerPage(owner, filtered).size());
        assertEquals(count, questions.countOwnerPage(owner, filtered));
        filtered.setKeyword("%");
        assertEquals(0, questions.countOwnerPage(owner, filtered));
        assertTrue(questions.selectOwnerPage(owner, filtered).isEmpty());

        ExpertQuestionQuery query = new ExpertQuestionQuery();
        assertEquals(2, questions.countUnassignedPage(query));
        assertEquals(2, questions.selectUnassignedPage(query).size());
        List<PublicExpertQuestionRow> publicRows = questions.selectPublicPage(query);
        assertEquals(2, questions.countPublicPage(query));
        assertEquals(2, publicRows.size());
        assertTrue(publicRows.stream().allMatch(row -> row.getAnswerBody() != null));

        Long botany = profile("expert_botany").getId();
        query.setStatus(ExpertQuestionStatus.PENDING_ACCEPTANCE);
        List<ExpertWorkbenchRow> work = questions.selectWorkbenchPage(botany, query);
        assertEquals(1, questions.countWorkbenchPage(botany, query));
        assertEquals(ExpertAssignmentStatus.OFFERED, work.get(0).getAssignmentStatus());
        assertEquals(question("03").getId(), work.get(0).getQuestionId());

        ExpertQuestion newQuestion = new ExpertQuestion();
        newQuestion.setRequesterUserId(owner);
        newQuestion.setTitle("Signed source mapping");
        newQuestion.setBody("A logical source can use the Java Long range.");
        newQuestion.setChatMessageId(9007199254740993L);
        assertEquals(1, questions.insert(newQuestion));
        assertNotNull(newQuestion.getId());
        ExpertQuestion read = questions.selectByIdForUpdate(newQuestion.getId());
        assertEquals(Long.valueOf(9007199254740993L), read.getChatMessageId());
        assertNull(read.getObservationId());
        assertEquals(ExpertQuestionVisibility.PRIVATE, read.getVisibility());
    }

    @Test
    void assignmentHistoryReplyMembershipAndQuestionVersionChecks() {
        ExpertQuestion offered = question("03");
        ExpertAssignment assignment = assignments.selectActive(offered.getId());
        assertEquals(offered.getId(), assignment.getActiveQuestionId());
        ExpertAssignment duplicate = assignment(offered.getId(), assignment.getExpertId());
        assertThrows(DuplicateKeyException.class, () -> assignments.insert(duplicate));

        assertEquals(1, assignments.decline(assignment.getId(), assignment.getExpertId(), "Out of scope"));
        assertEquals(0, assignments.accept(assignment.getId(), assignment.getExpertId()));
        assertEquals(1, questions.updateStatus(offered.getId(), offered.getStatus(),
                ExpertQuestionStatus.PENDING_ASSIGNMENT, offered.getVersion()));
        assertEquals(0, questions.updateStatus(offered.getId(), ExpertQuestionStatus.PENDING_ASSIGNMENT,
                ExpertQuestionStatus.PENDING_ACCEPTANCE, offered.getVersion()));

        ExpertAssignment reoffered = assignment(offered.getId(), profile("expert_zoology").getId());
        assertEquals(1, assignments.insert(reoffered));
        assertEquals(1, questions.updateStatus(offered.getId(), ExpertQuestionStatus.PENDING_ASSIGNMENT,
                ExpertQuestionStatus.PENDING_ACCEPTANCE, offered.getVersion() + 1));
        assertEquals(1, assignments.accept(reoffered.getId(), reoffered.getExpertId()));
        assertEquals(1, questions.updateStatus(offered.getId(), ExpertQuestionStatus.PENDING_ACCEPTANCE,
                ExpertQuestionStatus.PROCESSING, offered.getVersion() + 2));
        List<ExpertAssignment> history = assignments.selectHistory(offered.getId());
        assertEquals(2, history.size());
        assertEquals("Out of scope", history.get(0).getDeclineReason());
        assertEquals(ExpertAssignmentStatus.ACCEPTED, history.get(1).getStatus());
        assertEquals(reoffered.getId(), assignments.selectActive(offered.getId()).getId());

        ExpertReply evidence = new ExpertReply();
        evidence.setQuestionId(question("04").getId());
        evidence.setAssignmentId(reoffered.getId());
        evidence.setAuthorUserId(offered.getRequesterUserId());
        evidence.setBody("Additional context");
        evidence.setReplyType(ExpertReplyType.COMMENT);
        assertThrows(DataIntegrityViolationException.class, () -> replies.insert(evidence));
        evidence.setQuestionId(offered.getId());
        assertEquals(1, replies.insert(evidence));
        assertEquals(evidence.getId(), replies.selectHistory(offered.getId()).get(0).getId());
        List<ExpertReply> supplement = replies.selectSupplements(question("10").getId());
        assertEquals(ExpertReplyType.SUPPLEMENT_REQUEST, supplement.get(0).getReplyType());
        assertEquals(ExpertReplyType.SUPPLEMENT, supplement.get(1).getReplyType());
    }

    @Test
    void closeAndArchiveAreGuardedAndHiddenByDefault() {
        ExpertQuestion answered = question("08");
        assertEquals(0, questions.archive(answered.getId(), answered.getRequesterUserId(), answered.getVersion()));
        assertEquals(1, questions.updateVisibility(answered.getId(), answered.getRequesterUserId(),
                answered.getStatus(), ExpertQuestionVisibility.PUBLIC, answered.getVersion()));
        assertEquals(0, questions.close(answered.getId(), answered.getRequesterUserId(), answered.getVersion()));
        assertEquals(1, questions.close(answered.getId(), answered.getRequesterUserId(), answered.getVersion() + 1));
        ExpertAssignment current = assignments.selectActive(answered.getId());
        assertEquals(1, assignments.complete(current.getId(), answered.getId()));
        ExpertQuestion closed = questions.selectById(answered.getId());
        assertNotNull(closed.getClosedAt());
        assertNull(assignments.selectActive(closed.getId()));
        assertEquals(1, questions.archive(closed.getId(), closed.getRequesterUserId(), closed.getVersion()));
        assertNull(questions.selectById(closed.getId()));
        assertTrue(replies.selectHistory(closed.getId()).isEmpty());
        assertEquals(2, questions.countPublicPage(new ExpertQuestionQuery()));
    }

    @Test
    void reviewRoundsAndSupplementsLeaveOriginalMachineResultUnchanged() {
        VerificationRequest plant = seededReview("01");
        assertTrue(requests.selectByIdentifyResult(plant.getIdentifyResultId()).stream()
                .anyMatch(request -> request.getId().equals(plant.getId())));
        List<Verification> rounds = verifications.selectHistory(plant.getId());
        assertEquals(2, rounds.size());
        assertEquals(Long.valueOf(1), rounds.get(0).getRoundNo());
        assertNotNull(rounds.get(0).getSupplementedAt());
        assertEquals(VerificationConclusion.CONFIRMED, verifications.selectLatest(plant.getId()).getConclusion());

        VerificationRequest audio = seededReview("02");
        Long resultId = audio.getIdentifyResultId();
        String originalSql = "SELECT * FROM ai_identify_result WHERE id = ?";
        Map<String, Object> original = jdbc().queryForMap(originalSql, resultId);
        Verification awaiting = verifications.selectLatest(audio.getId());
        assertEquals(0, requests.assign(audio.getId(), audio.getAssignedExpertId(), audio.getVersion()));
        assertEquals(0, verifications.recordSupplement(awaiting.getId(), audio.getId(),
                audio.getRequesterUserId(), audio.getVersion() + 1, "Stale upload"));
        assertEquals(1, verifications.recordSupplement(awaiting.getId(), audio.getId(),
                audio.getRequesterUserId(), audio.getVersion(), "Audio evidence"));
        assertEquals(0, verifications.recordSupplement(awaiting.getId(), audio.getId(),
                audio.getRequesterUserId(), audio.getVersion(), "Replay"));
        assertEquals(1, requests.updateStatus(audio.getId(), VerificationRequestStatus.PENDING_SUPPLEMENT,
                VerificationRequestStatus.PENDING_REVIEW, audio.getVersion()));
        assertEquals(0, requests.updateStatus(audio.getId(), VerificationRequestStatus.PENDING_REVIEW,
                VerificationRequestStatus.COMPLETED, audio.getVersion()));

        PageQuery query = new PageQuery();
        assertEquals(requests.countExpertPendingPage(audio.getAssignedExpertId(), query),
                requests.selectExpertPendingPage(audio.getAssignedExpertId(), query).size());
        assertEquals(requests.countOwnerPage(audio.getRequesterUserId(), query),
                requests.selectOwnerPage(audio.getRequesterUserId(), query).size());
        Verification decision = new Verification();
        decision.setRequestId(audio.getId());
        decision.setRoundNo(2L);
        decision.setExpertId(audio.getAssignedExpertId());
        decision.setConclusion(VerificationConclusion.INCONCLUSIVE);
        decision.setOpinion("The source remains inconclusive.");
        assertEquals(1, verifications.insert(decision));
        assertEquals(decision.getId(), verifications.selectLatest(audio.getId()).getId());
        assertEquals("Audio evidence", verifications.selectHistory(audio.getId()).get(0).getSupplementBody());
        assertEquals(1, requests.updateStatus(audio.getId(), VerificationRequestStatus.PENDING_REVIEW,
                VerificationRequestStatus.COMPLETED, audio.getVersion() + 1));
        assertEquals(original, jdbc().queryForMap(originalSql, resultId));
        assertEquals(1, requests.archive(audio.getId(), audio.getRequesterUserId(), audio.getVersion() + 2));
        assertNull(requests.selectById(audio.getId()));
        assertTrue(verifications.selectHistory(audio.getId()).isEmpty());
    }

    @Test
    void newObservationRequestUsesAnOptionalLogicalSourceId() {
        VerificationRequest request = new VerificationRequest();
        request.setRequesterUserId(userId("user_demo"));
        // The upstream snapshot has no observation seed. The source ACL remains an M8 service concern.
        request.setObservationId(9007199254740995L);
        request.setRequestNote("Observation review fixture");
        assertEquals(1, requests.insert(request));
        VerificationRequest inserted = requests.selectByIdForUpdate(request.getId());
        assertNull(inserted.getIdentifyResultId());
        assertEquals(request.getObservationId(), inserted.getObservationId());
        assertEquals(request.getId(), requests.selectByObservation(request.getObservationId()).get(0).getId());
        Long expertId = profile("expert_botany").getId();
        assertEquals(1, requests.assign(inserted.getId(), expertId, inserted.getVersion()));
        assertEquals(0, requests.assign(inserted.getId(), expertId, inserted.getVersion()));
        assertEquals(expertId, requests.selectById(request.getId()).getAssignedExpertId());
    }

    private JdbcTemplate jdbc() { return new JdbcTemplate(dataSource); }

    private Long userId(String username) {
        return jdbc().queryForObject("SELECT id FROM sys_user WHERE username = ?", Long.class, username);
    }

    private ExpertProfile profile(String username) {
        return profiles.selectByUserId(userId(username));
    }

    private ExpertQuestion question(String number) {
        Long id = jdbc().queryForObject("SELECT id FROM exp_question WHERE title LIKE ?", Long.class,
                "M6 demo " + number + " - %");
        return questions.selectById(id);
    }

    private VerificationRequest seededReview(String number) {
        Long id = jdbc().queryForObject("SELECT id FROM exp_verification_request WHERE request_note LIKE ?", Long.class,
                "M6 demo review " + number + " - %");
        return requests.selectById(id);
    }

    private static ExpertApplication application(Long expertId) {
        ExpertApplication record = new ExpertApplication();
        record.setExpertId(expertId);
        record.setSpecialty("Botany");
        record.setBio("Additional specialist information.");
        return record;
    }

    private ExpertAssignment assignment(Long questionId, Long expertId) {
        ExpertAssignment assignment = new ExpertAssignment();
        assignment.setQuestionId(questionId);
        assignment.setExpertId(expertId);
        assignment.setAssignedByUserId(userId("sysadmin"));
        return assignment;
    }
}
