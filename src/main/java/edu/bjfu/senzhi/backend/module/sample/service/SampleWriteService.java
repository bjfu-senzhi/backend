package edu.bjfu.senzhi.backend.module.sample.service;

import edu.bjfu.senzhi.backend.module.sample.dto.SampleWriteCommand;

/**
 * 样本写入服务（对外接口）。
 *
 * <p>供 M8 野外作业在“保存观察记录”成功后回写样本，避免跨模块直接注入 M4 的 Mapper。
 * 一份媒体只对应一条样本：同一 fileId 重复调用返回既有样本 ID。</p>
 */
public interface SampleWriteService {

    /**
     * 按外部命令保存样本。
     *
     * @return 样本 ID（已存在则返回既有 ID）
     */
    Long saveFromObservation(SampleWriteCommand command);
}
