package edu.bjfu.senzhi.backend.module.knowledge.service;

import edu.bjfu.senzhi.backend.module.knowledge.vo.GraphVO;

/**
 * 知识关系图谱服务（M3）。
 */
public interface KgGraphService {

    /**
     * 以物种（bio_species.id）为中心的一跳图谱。
     * 若该物种尚未建立知识实体，返回空图而不是报错。
     */
    GraphVO graphBySpecies(Long speciesId);

    /**
     * 任意知识实体为中心的一跳图谱，支持"点击生境节点查看关联物种"。
     */
    GraphVO graphByEntity(Long entityId);

    /**
     * 全局图谱（全部有效三元组）。
     */
    GraphVO graphGlobal();
}
