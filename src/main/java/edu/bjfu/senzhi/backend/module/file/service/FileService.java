package edu.bjfu.senzhi.backend.module.file.service;

import edu.bjfu.senzhi.backend.module.file.vo.FileDownload;
import edu.bjfu.senzhi.backend.module.file.vo.FileVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 公共文件服务（M1 对外协作接口）。
 *
 * <p>识图/知音、社区、专家、现场采集等模块只能依赖本接口，
 * 不得直接注入 file 模块的 Mapper。</p>
 */
public interface FileService {

    /**
     * 上传文件并登记元数据。
     *
     * @param accessScope PUBLIC / ORG / PRIVATE，缺省为 PRIVATE
     * @param orgId       所属单位，仅 ORG 级别有意义
     */
    FileVO upload(MultipartFile file, String accessScope, Long orgId);

    FileVO getMeta(Long fileId);

    /**
     * 校验访问权限后返回可下载的文件句柄。
     */
    FileDownload openDownload(Long fileId);

    /**
     * 绑定文件到业务对象（同一 bizType + bizId + fileId 幂等：已存在则更新排序）。
     */
    void bindToBiz(Long fileId, String bizType, Long bizId, Integer sortOrder);

    List<FileVO> listByBiz(String bizType, Long bizId);

    /**
     * 逻辑删除；已被业务引用的文件拒绝删除（409）。
     */
    void deleteLogical(Long fileId);
}
