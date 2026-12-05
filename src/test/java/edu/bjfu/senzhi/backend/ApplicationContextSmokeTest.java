package edu.bjfu.senzhi.backend;

import edu.bjfu.senzhi.backend.module.auth.controller.AdminUserController;
import edu.bjfu.senzhi.backend.module.auth.controller.AuthController;
import edu.bjfu.senzhi.backend.module.auth.mapper.SysRoleMapper;
import edu.bjfu.senzhi.backend.module.auth.mapper.SysUserMapper;
import edu.bjfu.senzhi.backend.module.auth.mapper.SysUserRoleMapper;
import edu.bjfu.senzhi.backend.module.auth.service.AdminUserService;
import edu.bjfu.senzhi.backend.module.auth.service.AuthService;
import edu.bjfu.senzhi.backend.module.auth.service.SuperAdminGuard;
import edu.bjfu.senzhi.backend.module.auth.service.UserQueryService;
import edu.bjfu.senzhi.backend.module.file.controller.FileController;
import edu.bjfu.senzhi.backend.module.file.mapper.SysFileMapper;
import edu.bjfu.senzhi.backend.module.file.mapper.SysFileRelationMapper;
import edu.bjfu.senzhi.backend.module.file.service.FileService;
import org.apache.ibatis.session.SqlSessionFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Spring 容器装配冒烟测试。
 *
 * <p>验证 {@code applicationContext.xml} 与 {@code spring-mvc.xml} 能正确加载、
 * M1 的 Service/Mapper/Controller 均已装配，且 MyBatis 语句正确注册。
 * Hikari 延迟建连，因此容器启动本身不需要 MySQL。</p>
 */
@SpringJUnitConfig
@WebAppConfiguration
@ContextConfiguration(locations = {
        "classpath:spring/applicationContext.xml",
        "classpath:spring/spring-mvc.xml"
})
class ApplicationContextSmokeTest {

    @Autowired
    private ApplicationContext context;

    @Test
    void m1BeansAreWired() {
        assertNotNull(context.getBean(AuthService.class));
        assertNotNull(context.getBean(AdminUserService.class));
        assertNotNull(context.getBean(UserQueryService.class));
        assertNotNull(context.getBean(FileService.class));
        assertNotNull(context.getBean(SuperAdminGuard.class));
        assertNotNull(context.getBean(AuthController.class));
        assertNotNull(context.getBean(AdminUserController.class));
        assertNotNull(context.getBean(FileController.class));
    }

    @Test
    void mapperProxiesAreRegistered() {
        assertNotNull(context.getBean(SysUserMapper.class));
        assertNotNull(context.getBean(SysRoleMapper.class));
        assertNotNull(context.getBean(SysUserRoleMapper.class));
        assertNotNull(context.getBean(SysFileMapper.class));
        assertNotNull(context.getBean(SysFileRelationMapper.class));
    }

    @Test
    void infrastructureBeansExist() {
        assertTrue(context.containsBean("dataSource"));
        assertTrue(context.containsBean("sqlSessionFactory"));
        assertTrue(context.containsBean("transactionManager"));
        assertTrue(context.containsBean("multipartResolver"),
                "文件上传依赖 multipartResolver（StandardServletMultipartResolver）");
        assertTrue(context.containsBean("jacksonObjectMapper"));
        assertNotNull(context.getBean(
                "org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping"));
    }

    @Test
    void authAndFileStatementsAreLoaded() {
        SqlSessionFactory factory = context.getBean(SqlSessionFactory.class);
        String auth = "edu.bjfu.senzhi.backend.module.auth.mapper.";
        String file = "edu.bjfu.senzhi.backend.module.file.mapper.";

        assertTrue(factory.getConfiguration().hasStatement(auth + "SysUserMapper.countActiveSuperAdmins"));
        assertTrue(factory.getConfiguration().hasStatement(auth + "SysUserMapper.selectActiveSuperAdminIdsForUpdate"));
        assertTrue(factory.getConfiguration().hasStatement(auth + "SysRoleMapper.selectByUserId"));
        assertTrue(factory.getConfiguration().hasStatement(auth + "SysUserRoleMapper.insertBatch"));
        assertTrue(factory.getConfiguration().hasStatement(file + "SysFileMapper.selectByBiz"));
        assertTrue(factory.getConfiguration().hasStatement(file + "SysFileRelationMapper.selectByBizAndFile"));
    }
}
