package edu.bjfu.senzhi.backend.module.expert;

import edu.bjfu.senzhi.backend.module.expert.mapper.ExpertApplicationMapper;
import edu.bjfu.senzhi.backend.module.expert.mapper.ExpertAssignmentMapper;
import edu.bjfu.senzhi.backend.module.expert.mapper.ExpertProfileMapper;
import edu.bjfu.senzhi.backend.module.expert.mapper.ExpertQuestionMapper;
import edu.bjfu.senzhi.backend.module.expert.mapper.ExpertReplyMapper;
import edu.bjfu.senzhi.backend.module.expert.mapper.VerificationMapper;
import edu.bjfu.senzhi.backend.module.expert.mapper.VerificationRequestMapper;
import org.apache.ibatis.session.SqlSessionFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringJUnitConfig(locations = "classpath:spring/applicationContext.xml")
@TestPropertySource(properties = "jdbc.url=jdbc:mysql://127.0.0.1:1/senzhi_m6_unreachable")
class ExpertMapperContextTest {
    @Autowired private ApplicationContext context;
    @Autowired private SqlSessionFactory factory;

    @Test
    void allMappersAndStatementsAreLoadedByTeamConfiguration() {
        Class<?>[] mappers = {ExpertProfileMapper.class, ExpertApplicationMapper.class,
                ExpertQuestionMapper.class, ExpertAssignmentMapper.class, ExpertReplyMapper.class,
                VerificationRequestMapper.class, VerificationMapper.class};
        for (Class<?> mapper : mappers) {
            assertNotNull(context.getBean(mapper));
            for (Method method : mapper.getDeclaredMethods()) {
                String statementId = mapper.getName() + "." + method.getName();
                assertTrue(factory.getConfiguration().hasStatement(statementId), statementId);
            }
        }
    }
}
