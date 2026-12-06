package edu.bjfu.senzhi.backend.module.file;

import com.zaxxer.hikari.HikariDataSource;
import edu.bjfu.senzhi.backend.module.file.entity.SysFile;
import edu.bjfu.senzhi.backend.module.file.entity.SysFileRelation;
import edu.bjfu.senzhi.backend.module.file.mapper.SysFileMapper;
import edu.bjfu.senzhi.backend.module.file.mapper.SysFileRelationMapper;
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
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 文件 Mapper 的真实数据库集成测试。
 *
 * <p>前置条件同 {@code AuthMapperIntegrationTest}：已导入建库、建表与 M1 种子脚本。
 * 测试运行在事务中并回滚。</p>
 */
@SpringJUnitConfig(FileMapperIntegrationTest.Config.class)
@Transactional
class FileMapperIntegrationTest {

    private final SysFileMapper fileMapper;
    private final SysFileRelationMapper relationMapper;

    @Autowired
    FileMapperIntegrationTest(SysFileMapper fileMapper, SysFileRelationMapper relationMapper) {
        this.fileMapper = fileMapper;
        this.relationMapper = relationMapper;
    }

    @Configuration
    @PropertySource("classpath:db.properties")
    @EnableTransactionManagement
    @MapperScan("edu.bjfu.senzhi.backend.module.file.mapper")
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
                    .getResources("classpath*:mapper/file/*.xml"));
            return factoryBean.getObject();
        }

        @Bean
        public DataSourceTransactionManager transactionManager(DataSource dataSource) {
            return new DataSourceTransactionManager(dataSource);
        }
    }

    @Test
    void seededFilesAreQueryable() {
        SysFile avatar = fileMapper.selectById(1L);
        assertNotNull(avatar);
        assertEquals("default_avatar.png", avatar.getOriginalName());
        assertEquals("PUBLIC", avatar.getAccessScope());
        assertEquals("IMAGE", avatar.getMediaCategory());
        assertEquals(Integer.valueOf(0), avatar.getIsDeleted());

        SysFile guide = fileMapper.selectById(2L);
        assertNotNull(guide);
        assertEquals("DOC", guide.getMediaCategory());
    }

    @Test
    void relationsResolveFilesByBusinessObject() {
        List<SysFileRelation> relations = relationMapper.selectByFileId(1L);
        assertEquals(1, relations.size());
        assertEquals("USER_AVATAR", relations.get(0).getBizType());

        List<SysFile> files = fileMapper.selectByBiz("USER_AVATAR", 1L);
        assertEquals(1, files.size());
        assertEquals("default_avatar.png", files.get(0).getOriginalName());
    }

    @Test
    void selectByBizReturnsEmptyForUnknownBusinessObject() {
        assertTrue(fileMapper.selectByBiz("SPECIES", 999999L).isEmpty());
    }

    @Test
    void insertBindAndLogicDeleteAreConsistent() {
        SysFile file = new SysFile();
        file.setOriginalName("it-photo.png");
        file.setStoredName("it_photo_" + System.nanoTime() + ".png");
        file.setStoragePath("2026/12/" + file.getStoredName());
        file.setFileExt("png");
        file.setMimeType("image/png");
        file.setMediaCategory("IMAGE");
        file.setFileSize(1024L);
        file.setSha256Hash(String.join("", Collections.nCopies(64, "a")));
        file.setAccessScope("PRIVATE");
        file.setUploaderId(9L);
        file.setIsDeleted(0);

        assertEquals(1, fileMapper.insert(file));
        assertNotNull(file.getId(), "自增主键必须回填");

        relationMapper.insert(relation(file.getId(), "SPECIES", 500L, 2));
        assertEquals(1, fileMapper.selectByBiz("SPECIES", 500L).size());
        assertEquals(1, relationMapper.selectByFileId(file.getId()).size());

        SysFileRelation existing = relationMapper.selectByBizAndFile("SPECIES", 500L, file.getId());
        assertNotNull(existing);
        assertEquals(1, relationMapper.updateSortOrder(existing.getId(), 9));
        assertEquals(9, relationMapper.selectByBizAndFile("SPECIES", 500L, file.getId()).getSortOrder());

        assertEquals(1, fileMapper.logicDelete(file.getId()));
        assertNull(fileMapper.selectById(file.getId()), "逻辑删除后按 ID 查询不到");
        assertTrue(fileMapper.selectByBiz("SPECIES", 500L).isEmpty(), "逻辑删除后不再出现在业务列表中");
    }

    private static SysFileRelation relation(long fileId, String bizType, long bizId, int sortOrder) {
        SysFileRelation relation = new SysFileRelation();
        relation.setFileId(fileId);
        relation.setBizType(bizType);
        relation.setBizId(bizId);
        relation.setSortOrder(sortOrder);
        relation.setCreatedBy(9L);
        return relation;
    }
}
