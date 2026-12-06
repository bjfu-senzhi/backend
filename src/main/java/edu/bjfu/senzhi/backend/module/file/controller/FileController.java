package edu.bjfu.senzhi.backend.module.file.controller;

import edu.bjfu.senzhi.backend.common.api.Result;
import edu.bjfu.senzhi.backend.common.security.RequireLogin;
import edu.bjfu.senzhi.backend.module.file.dto.FileRelationRequest;
import edu.bjfu.senzhi.backend.module.file.service.FileService;
import edu.bjfu.senzhi.backend.module.file.vo.FileDownload;
import edu.bjfu.senzhi.backend.module.file.vo.FileVO;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.util.UriUtils;

import javax.validation.Valid;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 公共文件接口（/api/files/**）。
 *
 * <p>下载/预览端点不强制登录，是否可读由文件 {@code accessScope} 决定，
 * 越权返回 403，不存在或已删除返回 404。</p>
 */
@RestController
@RequestMapping("/api/files")
public class FileController {

    private static final String NOSNIFF_HEADER = "X-Content-Type-Options";

    private final FileService fileService;

    public FileController(FileService fileService) {
        this.fileService = fileService;
    }

    @PostMapping("/upload")
    @RequireLogin
    public Result<FileVO> upload(@RequestParam("file") MultipartFile file,
                                 @RequestParam(value = "accessScope", required = false) String accessScope,
                                 @RequestParam(value = "orgId", required = false) Long orgId) {
        return Result.ok("上传成功", fileService.upload(file, accessScope, orgId));
    }

    @GetMapping("/{id}")
    public Result<FileVO> meta(@PathVariable("id") Long id) {
        return Result.ok(fileService.getMeta(id));
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable("id") Long id) {
        return buildResponse(id, false);
    }

    @GetMapping("/{id}/preview")
    public ResponseEntity<Resource> preview(@PathVariable("id") Long id) {
        return buildResponse(id, true);
    }

    @DeleteMapping("/{id}")
    @RequireLogin
    public Result<Void> delete(@PathVariable("id") Long id) {
        fileService.deleteLogical(id);
        return Result.ok("文件已删除", null);
    }

    @PostMapping("/{fileId}/relations")
    @RequireLogin
    public Result<Void> bindToBiz(@PathVariable("fileId") Long fileId,
                                  @Valid @RequestBody FileRelationRequest request) {
        fileService.bindToBiz(fileId, request.getBizType(), request.getBizId(), request.getSortOrder());
        return Result.ok("关联成功", null);
    }

    @GetMapping
    @RequireLogin
    public Result<List<FileVO>> listByBiz(@RequestParam("bizType") String bizType,
                                          @RequestParam("bizId") Long bizId) {
        return Result.ok(fileService.listByBiz(bizType, bizId));
    }

    private ResponseEntity<Resource> buildResponse(Long id, boolean inline) {
        FileDownload download = fileService.openDownload(id);
        String encodedName = UriUtils.encode(download.getOriginalName(), StandardCharsets.UTF_8);
        String disposition = (inline ? "inline" : "attachment")
                + "; filename*=UTF-8''" + encodedName;

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition)
                .header(NOSNIFF_HEADER, "nosniff")
                .contentType(MediaType.parseMediaType(download.getContentType()))
                .contentLength(download.getContentLength())
                .body(new FileSystemResource(download.getPath()));
    }
}
