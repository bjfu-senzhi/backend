package edu.bjfu.senzhi.backend.module.expert.service;

import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.module.file.service.FileService;
import edu.bjfu.senzhi.backend.module.file.vo.FileVO;
import edu.bjfu.senzhi.backend.module.expert.vo.ExpertViews.FileSummary;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;
import static edu.bjfu.senzhi.backend.module.expert.service.ExpertAccess.require;

@Component
class ExpertEvidence {
    static final String CERT = "EXPERT_CERT";
    static final String QUESTION = "EXPERT_Q";
    static final String TURN = "EXPERT_REPLY";
    static final String REVIEW = "EXPERT_VERIFY";
    static final String SUPPLEMENT = "EXPERT_VERIFY_SUPPLEMENT";
    private final FileService files;

    ExpertEvidence(FileService files) { this.files = files; }

    List<Long> validate(List<Long> ids, Long userId, boolean proofRequired) {
        if (ids == null || ids.isEmpty()) {
            require(!proofRequired, ErrorCode.BAD_REQUEST, "Upload at least one private proof file");
            return Collections.emptyList();
        }
        require(ids.size() <= 10 && new HashSet<>(ids).size() == ids.size(), ErrorCode.BAD_REQUEST,
                "Use at most ten distinct files");
        for (Long id : ids) {
            require(id != null && id > 0, ErrorCode.BAD_REQUEST, "Invalid file ID");
            FileVO file = files.getMeta(id);
            require(file != null && userId.equals(file.getUploaderId()) && "PRIVATE".equals(file.getAccessScope()),
                    ErrorCode.FORBIDDEN, "Use your own private uploads");
            if (!proofRequired) {
                require("IMAGE".equals(file.getMediaCategory()) || "AUDIO".equals(file.getMediaCategory()),
                        ErrorCode.BAD_REQUEST, "Only image or audio evidence is accepted");
            }
        }
        return ids;
    }

    void bind(String type, Long id, List<Long> evidence) {
        for (int i = 0; i < evidence.size(); i++) { files.bindToBiz(evidence.get(i), type, id, i); }
    }

    List<FileSummary> visible(String type, Long id, Long uploader, boolean uploaderOrAdmin) {
        if (!uploaderOrAdmin || uploader == null) { return Collections.emptyList(); }
        return files.listByBiz(type, id).stream()
                .filter(f -> uploader.equals(f.getUploaderId()) && "PRIVATE".equals(f.getAccessScope()))
                .map(f -> new FileSummary(f.getId(), f.getOriginalName(), f.getMimeType())).collect(Collectors.toList());
    }
}
