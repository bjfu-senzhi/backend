package edu.bjfu.senzhi.backend.module.export.controller;

import edu.bjfu.senzhi.backend.common.api.Result;
import edu.bjfu.senzhi.backend.common.security.RequireLogin;
import edu.bjfu.senzhi.backend.module.export.dto.FieldDataset;
import edu.bjfu.senzhi.backend.module.export.dto.FieldReportQuery;
import edu.bjfu.senzhi.backend.module.export.service.FieldReportService;
import org.springframework.web.bind.annotation.*;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;

@RestController
@RequireLogin
@RequestMapping("/api/field/reports")
public class FieldReportController {
    private final FieldReportService reports;
    public FieldReportController(FieldReportService reports) { this.reports = reports; }

    @GetMapping("/summary")
    public Result<Map<String,Object>> summary(FieldReportQuery query) { return Result.ok(reports.summary(query)); }

    @GetMapping("/rows")
    public Result<Map<String,Object>> rows(@RequestParam("kind") FieldDataset kind, FieldReportQuery query) {
        return Result.ok(reports.page(kind, query));
    }

    @GetMapping("/tasks/{id}")
    public Result<Map<String,Object>> evidence(@PathVariable("id") long id) { return Result.ok(reports.evidence(id)); }

    @GetMapping("/csv")
    public void csv(@RequestParam("kind") FieldDataset kind, FieldReportQuery query, HttpServletResponse response) throws IOException {
        Path temp = Files.createTempFile("senzhi-report-", ".csv");
        try {
            try (Writer writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                reports.csv(kind, query, writer);
            }
            response.setContentType("text/csv;charset=UTF-8");
            response.setHeader("Cache-Control", "no-store");
            response.setHeader("Content-Disposition", "attachment; filename=field-" + kind.name().toLowerCase(Locale.ROOT) + ".csv");
            response.setContentLengthLong(Files.size(temp));
            Files.copy(temp, response.getOutputStream());
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
