package edu.bjfu.senzhi.backend.module.auth;

import com.zaxxer.hikari.HikariDataSource;
import edu.bjfu.senzhi.backend.module.auth.dto.UserPageQuery;
import edu.bjfu.senzhi.backend.module.auth.entity.SysRole;
import edu.bjfu.senzhi.backend.module.auth.entity.SysUser;
import edu.bjfu.senzhi.backend.module.auth.mapper.SysRoleMapper;
import edu.bjfu.senzhi.backend.module.auth.mapper.SysUserMapper;
import edu.bjfu.senzhi.backend.module.auth.mapper.SysUserRoleMapper;
import org.apache.ibatis.session.SqlSessionFactory;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.core.env.Environment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * M1 认证 Mapper 的真实数据库集成测试。
 *
 * <p>前置条件：本地 MySQL 已执行 {@code sql/00_create_db.sql}、
 * {@code sql/01_schema.sql} 与 {@code sql/data/01_auth_seed.sql}。
 * 测试整体运行在事务中并回滚，不会污染种子数据。</p>
 */
@SpringJUnitConfig(AuthMapperIntegrationTest.Config.class)
@Transactional
class AuthMapperIntegrationTest {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;

    @Autowired
    AuthMapperIntegrationTest(SysUserMapper userMapper,
                              SysRoleMapper roleMapper,
                              SysUserRoleMapper userRoleMapper) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
    }

    @Configuration
    @PropertySource("classpath:db.properties")
    @EnableTransactionManagement
    @MapperScan("edu.bjfu.senzhi.backend.module.auth.mapper")
    static class Config {

        @Bean(destroyMethod = "close")
        public HikariDataSource dataSource(Environment env) {
            HikariDataSource dataSource = new HikariDataSource();
            dataSource.setDriverClassName(env.getProperty("jdbc.driver"));
            dataSource.setJdbcUrl(env.getProperty("jdbc.url"));
            dataSource.setUsername(env.getProperty("jdbc.username"));
            dataSource.setPassword(env.getProperty("jdbc.password"));
            dataSource.setMaximumPoolSize(4);
            return dataSource;
        }

        @Bean
        public SqlSessionFactory sqlSessionFactory(DataSource dataSource) throws Exception {
            SqlSessionFactoryBean factoryBean = new SqlSessionFactoryBean();
            factoryBean.setDataSource(dataSource);
            factoryBean.setConfigLocation(new ClassPathResource("spring/mybatis-config.xml"));
            factoryBean.setMapperLocations(new PathMatchingResourcePatternResolver()
                    .getResources("classpath*:mapper/auth/*.xml"));
            return factoryBean.getObject();
        }

        @Bean
        public DataSourceTransactionManager transactionManager(DataSource dataSource) {
            return new DataSourceTransactionManager(dataSource);
        }
    }

    @Test
    void seedUsersAreQueryable() {
        SysUser superAdmin = userMapper.selectById(1L);
        assertNotNull(superAdmin, "种子超管账号必须可查");
        assertEquals("superadmin", superAdmin.getUsername());
        assertTrue(superAdmin.getPasswordHash().startsWith("pbkdf2_sha256$"),
                "种子口令必须是 PBKDF2 摘要，禁止明文");
        assertEquals(Integer.valueOf(1), superAdmin.getStatus());

        SysUser demo = userMapper.selectByUsername("user_demo");
        assertNotNull(demo);
        assertEquals("林小知（普通用户）", demo.getRealName());

        SysUser byEmail = userMapper.selectByEmail("user_demo@senzhi.edu.cn");
        assertNotNull(byEmail);
        assertEquals(9L, byEmail.getId());
    }

    @Test
    void allSixRolesAreSeeded() {
        List<String> codes = roleMapper.selectAll().stream()
                .map(SysRole::getRoleCode)
                .collect(Collectors.toList());

        assertEquals(6, codes.size());
        assertTrue(codes.containsAll(Arrays.asList("SUPER_ADMIN", "SYS_ADMIN", "ORG_ADMIN",
                "FIELD_WORKER", "EXPERT", "USER")));
    }

    @Test
    void superAdminRoleIsFlagged() {
        List<SysRole> superRoles = roleMapper.selectByUserId(1L);
        assertEquals(1, superRoles.size());
        assertTrue(superRoles.get(0).isSuperAdminRole());

        List<SysRole> expertRoles = roleMapper.selectByUserId(7L);
        assertEquals(1, expertRoles.size());
        assertEquals("EXPERT", expertRoles.get(0).getRoleCode());
        assertFalse(expertRoles.get(0).isSuperAdminRole());
    }

    @Test
    void userRoleIdsMatchSeed() {
        assertEquals(Collections.singletonList(5L), userRoleMapper.selectRoleIdsByUserId(7L));
        assertEquals(Collections.singletonList(6L), userRoleMapper.selectRoleIdsByUserId(9L));
    }

    @Test
    void onlyOneActiveSuperAdminExistsInSeed() {
        assertEquals(1L, userMapper.countActiveSuperAdmins(null));
        assertEquals(0L, userMapper.countActiveSuperAdmins(1L),
                "排除唯一超管后有效超管数必须为 0，这是最后超管保护的判定依据");
        assertEquals(Collections.singletonList(1L), userMapper.selectActiveSuperAdminIdsForUpdate());
    }

    @Test
    void pageFiltersByRoleCodeAndStatus() {
        UserPageQuery byUserRole = new UserPageQuery();
        byUserRole.setRoleCode("USER");
        List<SysUser> userRoleUsers = userMapper.selectPage(byUserRole);
        assertEquals(1, userRoleUsers.size());
        assertEquals("user_demo", userRoleUsers.get(0).getUsername());
        assertEquals(1L, userMapper.countPage(byUserRole));

        UserPageQuery disabledOnly = new UserPageQuery();
        disabledOnly.setStatus(0);
        assertEquals(0L, userMapper.countPage(disabledOnly));

        UserPageQuery all = new UserPageQuery();
        assertEquals(9L, userMapper.countPage(all), "种子共 9 个账号");
        assertEquals(5, userMapper.selectPage(pageSized(all, 5)).size());
    }

    @Test
    void insertThenLogicDeleteHidesUser() {
        SysUser user = new SysUser();
        user.setUsername("ut_temp_user");
        user.setPasswordHash("pbkdf2_sha256$65536$aabbccddeeff00112233445566778899$"
                + "00112233445566778899aabbccddeeff00112233445566778899aabbccddeeff");
        user.setRealName("集成测试用户");
        user.setStatus(1);
        user.setIsDeleted(0);

        assertEquals(1, userMapper.insert(user));
        assertNotNull(user.getId(), "自增主键必须回填");
        assertNotNull(userMapper.selectByUsername("ut_temp_user"));

        assertEquals(1, userMapper.logicDelete(user.getId()));
        assertNull(userMapper.selectById(user.getId()), "逻辑删除后不得再被查询到");
        assertNull(userMapper.selectByUsername("ut_temp_user"));
    }

    private static UserPageQuery pageSized(UserPageQuery query, int pageSize) {
        query.setPageSize(pageSize);
        return query;
    }
}
