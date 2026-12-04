package edu.bjfu.senzhi.backend.common.api;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class BatchDeleteResult implements Serializable {
    private static final long serialVersionUID = 1L;

    private int successCount;
    private int failCount;
    private List<FailureItem> failures = new ArrayList<>();

    public void addSuccess() {
        this.successCount++;
    }

    public void addFailure(Long id, String name, String reason) {
        this.failCount++;
        this.failures.add(new FailureItem(id, name, reason));
    }

    public int getSuccessCount() {
        return successCount;
    }

    public void setSuccessCount(int successCount) {
        this.successCount = successCount;
    }

    public int getFailCount() {
        return failCount;
    }

    public void setFailCount(int failCount) {
        this.failCount = failCount;
    }

    public List<FailureItem> getFailures() {
        return failures;
    }

    public void setFailures(List<FailureItem> failures) {
        this.failures = failures;
    }

    public static class FailureItem implements Serializable {
        private static final long serialVersionUID = 1L;

        private Long id;
        private String name;
        private String reason;

        public FailureItem() {
        }

        public FailureItem(Long id, String name, String reason) {
            this.id = id;
            this.name = name;
            this.reason = reason;
        }

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getReason() {
            return reason;
        }

        public void setReason(String reason) {
            this.reason = reason;
        }
    }
}
