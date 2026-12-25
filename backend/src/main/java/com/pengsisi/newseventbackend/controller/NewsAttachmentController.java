package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.entity.NewsAttachment;
import com.pengsisi.newseventbackend.service.AttachmentService;
import com.pengsisi.newseventbackend.service.SysRolePermissionService;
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
@RequestMapping("/api/v14")
@RequiredArgsConstructor
public class NewsAttachmentController {
    private final AttachmentService attachmentService;
    private final SysRolePermissionService permissionService;

    @GetMapping("/news/{newsId}/attachments")
    public Result<List<NewsAttachment>> list(@PathVariable Long newsId) {
        return Result.success(attachmentService.listByNews(newsId));
    }

    @PostMapping("/news/{newsId}/attachments")
    public Result<NewsAttachment> upload(@PathVariable Long newsId, @RequestParam("file") MultipartFile file,
                                         HttpServletRequest request) {
        permissionService.require(request, "attachment:manage");
        return Result.success(attachmentService.upload(newsId, (Long) request.getAttribute("currentUserId"), file));
    }

    @DeleteMapping("/news/attachments/{id}")
    public Result<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        permissionService.require(request, "attachment:manage");
        attachmentService.delete(id);
        return Result.success();
    }

    @GetMapping("/attachments/{id}/download")
    public ResponseEntity<byte[]> download(@PathVariable Long id) {
        AttachmentService.AttachmentDownload file = attachmentService.download(id);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(file.fileName(), StandardCharsets.UTF_8).build();
        MediaType type;
        try {
            type = MediaType.parseMediaType(file.contentType());
        } catch (Exception e) {
            type = MediaType.APPLICATION_OCTET_STREAM;
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(type)
                .body(file.bytes());
    }
}
