package edu.bjfu.senzhi.backend.module.species;

import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.api.Result;
import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.security.AuthContext;
import edu.bjfu.senzhi.backend.common.security.LoginUser;
import edu.bjfu.senzhi.backend.module.species.controller.SpeciesController;
import edu.bjfu.senzhi.backend.module.species.dto.RevisionApplyRequest;
import edu.bjfu.senzhi.backend.module.species.dto.RevisionReviewRequest;
import edu.bjfu.senzhi.backend.module.species.dto.SpeciesQuery;
import edu.bjfu.senzhi.backend.module.species.dto.SpeciesSaveRequest;
import edu.bjfu.senzhi.backend.module.species.entity.Species;
import edu.bjfu.senzhi.backend.module.species.entity.SpeciesRevision;
import edu.bjfu.senzhi.backend.module.species.entity.Taxon;
import edu.bjfu.senzhi.backend.module.species.service.SpeciesRevisionService;
import edu.bjfu.senzhi.backend.module.species.service.SpeciesService;
import edu.bjfu.senzhi.backend.module.species.service.TaxonService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * M2 可见性回归测试：游客不得读取草稿与未审核修订。
 */
class SpeciesAccessControlTest {

    private FakeSpeciesService speciesService;
    private FakeRevisionService revisionService;
    private SpeciesController controller;

    @BeforeEach
    void setUp() {
        speciesService = new FakeSpeciesService();
        revisionService = new FakeRevisionService();
        controller = new SpeciesController(speciesService, new FakeTaxonService(), revisionService);
    }

    @AfterEach
    void tearDown() {
        AuthContext.clear();
    }

    @Test
    void guestListIsForcedToPublishedStatus() {
        SpeciesQuery query = new SpeciesQuery();
        query.setStatus(0);

        controller.page(query);

        assertEquals(Integer.valueOf(1), speciesService.lastQuery.getStatus(),
                "游客传 status=0 也必须被强制为已发布");
    }

    @Test
    void expertListKeepsRequestedStatus() {
        AuthContext.set(expert());
        SpeciesQuery query = new SpeciesQuery();
        query.setStatus(0);

        controller.page(query);

        assertEquals(Integer.valueOf(0), speciesService.lastQuery.getStatus(),
                "专家应能筛选草稿");
    }

    @Test
    void guestCannotReadDraftDetail() {
        speciesService.detail = species(1L, 0);

        BizException ex = assertThrows(BizException.class, () -> controller.detail(1L));

        assertEquals(404, ex.getCode(), "草稿对游客应表现为不存在");
    }

    @Test
    void expertCanReadDraftDetail() {
        AuthContext.set(expert());
        speciesService.detail = species(1L, 0);

        Result<Species> result = controller.detail(1L);

        assertEquals(200, result.getCode());
        assertEquals(Long.valueOf(1L), result.getData().getId());
    }

    @Test
    void guestSeesOnlyApprovedRevisions() {
        revisionService.list = Arrays.asList(revision(1L, "PENDING"), revision(2L, "APPROVED"));

        Result<List<SpeciesRevision>> result = controller.revisions(1L);

        assertEquals(1, result.getData().size());
        assertEquals("APPROVED", result.getData().get(0).getStatus());
    }

    @Test
    void expertSeesAllRevisions() {
        AuthContext.set(expert());
        revisionService.list = Arrays.asList(revision(1L, "PENDING"), revision(2L, "APPROVED"));

        Result<List<SpeciesRevision>> result = controller.revisions(1L);

        assertEquals(2, result.getData().size());
    }

    private LoginUser expert() {
        return new LoginUser(7L, "expert_botany", "刘银杏",
                Collections.singleton("EXPERT"), false, Collections.<Long>emptySet());
    }

    private Species species(Long id, int status) {
        Species species = new Species();
        species.setId(id);
        species.setTaxonId(51L);
        species.setCnName("测试物种");
        species.setScientificName("Testus testus");
        species.setStatus(status);
        species.setViewCount(0);
        return species;
    }

    private SpeciesRevision revision(Long id, String status) {
        SpeciesRevision revision = new SpeciesRevision();
        revision.setId(id);
        revision.setSpeciesId(1L);
        revision.setStatus(status);
        revision.setReason("测试修订");
        revision.setChangesJson("{\"habitat\":\"测试生境\"}");
        revision.setCreatedAt(new Date());
        return revision;
    }

    private static class FakeSpeciesService implements SpeciesService {
        private SpeciesQuery lastQuery;
        private Species detail;

        @Override
        public PageResult<Species> page(SpeciesQuery query) {
            this.lastQuery = query;
            return PageResult.of(new ArrayList<Species>(), 0, query.getSafePage(), query.getSafePageSize());
        }

        @Override
        public Species getDetail(Long id, Long userId) {
            return detail;
        }

        @Override
        public Species getById(Long id) {
            return detail;
        }

        @Override
        public Long create(SpeciesSaveRequest request, Long operatorId) {
            return 1L;
        }

        @Override
        public void update(Long id, SpeciesSaveRequest request, Long operatorId) {
        }

        @Override
        public void delete(Long id) {
        }

        @Override
        public BatchDeleteResult batchDelete(List<Long> ids) {
            return new BatchDeleteResult();
        }

        @Override
        public boolean toggleFavorite(Long userId, Long speciesId) {
            return true;
        }

        @Override
        public List<Species> listFavorites(Long userId) {
            return Collections.emptyList();
        }
    }

    private static class FakeRevisionService implements SpeciesRevisionService {
        private List<SpeciesRevision> list = Collections.emptyList();

        @Override
        public void apply(RevisionApplyRequest request, Long applicantId) {
        }

        @Override
        public List<SpeciesRevision> listBySpecies(Long speciesId) {
            return list;
        }

        @Override
        public PageResult<SpeciesRevision> page(String status, int page, int pageSize) {
            return PageResult.of(new ArrayList<SpeciesRevision>(), 0, page, pageSize);
        }

        @Override
        public void review(Long revisionId, RevisionReviewRequest request, Long reviewerId) {
        }
    }

    private static class FakeTaxonService implements TaxonService {
        @Override
        public List<Taxon> getTree() {
            return Collections.emptyList();
        }

        @Override
        public List<Taxon> getFlat() {
            return Collections.emptyList();
        }

        @Override
        public List<Taxon> getGenera() {
            return Collections.emptyList();
        }

        @Override
        public List<Long> getSelfAndDescendants(Long taxonId) {
            return Collections.emptyList();
        }

        @Override
        public String getPath(Long taxonId) {
            return "";
        }

        @Override
        public Taxon getNodeWithChildren(Long id) {
            return null;
        }
    }
}
