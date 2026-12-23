package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.dto.EditorStatsVO;
import com.pengsisi.newseventbackend.dto.EditorWorksVO;
import com.pengsisi.newseventbackend.dto.NewsImportRecordVO;
import com.pengsisi.newseventbackend.dto.NewsImportReportVO;
import com.pengsisi.newseventbackend.service.NewsImportService;
import com.pengsisi.newseventbackend.service.NewsService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/editor/news")
@RequiredArgsConstructor
public class EditorController {

    private final NewsService newsService;
    private final NewsImportService newsImportService;

    @GetMapping("/stats")
    public Result<EditorStatsVO> stats(HttpServletRequest request) {
        Long editorId = (Long) request.getAttribute("currentUserId");
        return Result.success(newsService.editorStats(editorId));
    }

    @GetMapping("/works")
    public Result<EditorWorksVO> works(HttpServletRequest request) {
        Long editorId = (Long) request.getAttribute("currentUserId");
        return Result.success(newsService.editorWorks(editorId));
    }

    @GetMapping("/import/records")
    public Result<List<NewsImportRecordVO>> importRecords(HttpServletRequest request) {
        Long editorId = (Long) request.getAttribute("currentUserId");
        return Result.success(newsImportService.records(editorId));
    }

    @GetMapping("/import/template")
    public ResponseEntity<byte[]> template() {
        byte[] bytes = newsImportService.template();
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename("新闻批量导入模板.csv", StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(bytes);
    }

    @PostMapping("/import/preview")
    public Result<NewsImportReportVO> preview(@RequestParam("file") MultipartFile file) {
        return Result.success(newsImportService.preview(file));
    }

    @PostMapping("/import/commit")
    public Result<NewsImportReportVO> commit(
            @RequestParam("file") MultipartFile file,
            HttpServletRequest request
    ) {
        Long editorId = (Long) request.getAttribute("currentUserId");
        return Result.success(newsImportService.commit(file, editorId));
    }
}
