package edu.bjfu.senzhi.backend.module.species.service.impl;

import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.module.species.entity.Species;
import edu.bjfu.senzhi.backend.module.species.entity.Taxon;
import edu.bjfu.senzhi.backend.module.species.mapper.SpeciesMapper;
import edu.bjfu.senzhi.backend.module.species.mapper.TaxonMapper;
import edu.bjfu.senzhi.backend.module.species.service.TaxonService;
import edu.bjfu.senzhi.backend.module.species.vo.SpeciesBriefVO;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

/**
 * 分类树服务实现：树在 Java 侧组装，物种数沿祖先链累加。
 */
@Service
public class TaxonServiceImpl implements TaxonService {

    private final TaxonMapper taxonMapper;
    private final SpeciesMapper speciesMapper;

    public TaxonServiceImpl(TaxonMapper taxonMapper, SpeciesMapper speciesMapper) {
        this.taxonMapper = taxonMapper;
        this.speciesMapper = speciesMapper;
    }

    @Override
    public List<Taxon> getTree() {
        List<Taxon> all = taxonMapper.selectAll();
        if (all.isEmpty()) {
            return new ArrayList<Taxon>();
        }
        Map<Long, Taxon> map = new HashMap<Long, Taxon>();
        for (Taxon t : all) {
            t.setChildren(new ArrayList<Taxon>());
            t.setSpeciesList(new ArrayList<SpeciesBriefVO>());
            map.put(t.getId(), t);
        }
        List<Taxon> roots = new ArrayList<Taxon>();
        for (Taxon t : all) {
            if (t.getParentId() == null) {
                roots.add(t);
            } else {
                Taxon parent = map.get(t.getParentId());
                if (parent != null) {
                    parent.getChildren().add(t);
                }
            }
        }
        fillPath(all, map);

        for (Species s : speciesMapper.selectAllBrief()) {
            if (s.getStatus() == null || s.getStatus() != 1) {
                continue;
            }
            Taxon node = map.get(s.getTaxonId());
            if (node != null) {
                node.getSpeciesList().add(toBrief(s));
            }
            while (node != null) {
                node.setSpeciesCount(node.getSpeciesCount() + 1);
                node = node.getParentId() == null ? null : map.get(node.getParentId());
            }
        }
        sort(roots);
        return roots;
    }

    @Override
    public List<Taxon> getFlat() {
        List<Taxon> all = taxonMapper.selectAll();
        Map<Long, Taxon> map = new HashMap<Long, Taxon>();
        for (Taxon t : all) {
            map.put(t.getId(), t);
        }
        fillPath(all, map);
        return all;
    }

    @Override
    public List<Taxon> getGenera() {
        List<Taxon> result = new ArrayList<Taxon>();
        for (Taxon t : getFlat()) {
            if ("GENUS".equals(t.getTaxonRank())) {
                result.add(t);
            }
        }
        return result;
    }

    @Override
    public List<Long> getSelfAndDescendants(Long taxonId) {
        List<Long> result = new ArrayList<Long>();
        if (taxonId == null) {
            return result;
        }
        List<Taxon> all = taxonMapper.selectAll();
        Map<Long, List<Long>> childrenMap = new HashMap<Long, List<Long>>();
        for (Taxon t : all) {
            if (t.getParentId() != null) {
                List<Long> list = childrenMap.get(t.getParentId());
                if (list == null) {
                    list = new ArrayList<Long>();
                    childrenMap.put(t.getParentId(), list);
                }
                list.add(t.getId());
            }
        }
        Deque<Long> queue = new ArrayDeque<Long>();
        queue.add(taxonId);
        while (!queue.isEmpty()) {
            Long id = queue.poll();
            result.add(id);
            List<Long> children = childrenMap.get(id);
            if (children != null) {
                queue.addAll(children);
            }
        }
        return result;
    }

    @Override
    public String getPath(Long taxonId) {
        LinkedList<String> names = new LinkedList<String>();
        Taxon current = taxonId == null ? null : taxonMapper.selectById(taxonId);
        int guard = 0;
        while (current != null && guard++ < 10) {
            names.addFirst(current.getName());
            current = current.getParentId() == null ? null : taxonMapper.selectById(current.getParentId());
        }
        return String.join(" > ", names);
    }

    @Override
    public Taxon getNodeWithChildren(Long id) {
        Taxon node = taxonMapper.selectByIdWithChildren(id);
        if (node != null) {
            node.setPath(getPath(id));
            // 子节点由嵌套 select 加载，不会自动带 path，这里补齐，避免前端拿到 null
            for (Taxon child : node.getChildren()) {
                child.setPath(getPath(child.getId()));
            }
        }
        return node;
    }

    private SpeciesBriefVO toBrief(Species species) {
        SpeciesBriefVO vo = new SpeciesBriefVO();
        vo.setId(species.getId());
        vo.setTaxonId(species.getTaxonId());
        vo.setCnName(species.getCnName());
        vo.setScientificName(species.getScientificName());
        vo.setProtectedLevel(species.getProtectedLevel());
        vo.setStatus(species.getStatus());
        return vo;
    }

    private void fillPath(List<Taxon> all, Map<Long, Taxon> map) {
        for (Taxon t : all) {
            LinkedList<String> names = new LinkedList<String>();
            Taxon cur = t;
            int guard = 0;
            while (cur != null && guard++ < 10) {
                names.addFirst(cur.getName());
                cur = cur.getParentId() == null ? null : map.get(cur.getParentId());
            }
            t.setPath(String.join(" > ", names));
        }
    }

    private void sort(List<Taxon> nodes) {
        Collections.sort(nodes, new Comparator<Taxon>() {
            @Override
            public int compare(Taxon a, Taxon b) {
                int sa = a.getSortNo() == null ? 0 : a.getSortNo();
                int sb = b.getSortNo() == null ? 0 : b.getSortNo();
                if (sa != sb) {
                    return Integer.compare(sa, sb);
                }
                return Long.compare(a.getId(), b.getId());
            }
        });
        for (Taxon t : nodes) {
            if (!t.getChildren().isEmpty()) {
                sort(t.getChildren());
            }
        }
    }
}
