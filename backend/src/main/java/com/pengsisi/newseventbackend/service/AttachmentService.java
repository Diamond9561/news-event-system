package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.common.BizException;
import com.pengsisi.newseventbackend.entity.News;
import com.pengsisi.newseventbackend.entity.NewsAttachment;
import com.pengsisi.newseventbackend.mapper.NewsAttachmentMapper;
import com.pengsisi.newseventbackend.mapper.NewsMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AttachmentService {
    private final NewsAttachmentMapper attachmentMapper;
    private final NewsMapper newsMapper;

    @Value("${app.upload-dir:./uploads}")
    private String uploadDir;

    public List<NewsAttachment> listByNews(Long newsId) {
        return attachmentMapper.selectList(
                new LambdaQueryWrapper<NewsAttachment>()
                        .eq(NewsAttachment::getNewsId, newsId)
                        .orderByAsc(NewsAttachment::getCreateTime)
        );
    }

    public NewsAttachment upload(Long newsId, Long uploaderId, MultipartFile file) {
        News news = newsMapper.selectById(newsId);
        if (news == null) throw new BizException(404, "新闻不存在");
        if (file == null || file.isEmpty()) throw new BizException(400, "请选择要上传的附件");
        if (file.getSize() > 20L * 1024 * 1024) throw new BizException(400, "单个附件不能超过 20MB");
        String original = StringUtils.cleanPath(file.getOriginalFilename() == null ? "attachment.bin" : file.getOriginalFilename());
        String safeName = original.replaceAll("[\\\\/:*?\"<>|]", "_");
        String storageName = UUID.randomUUID().toString().replace("-", "") + "_" + safeName;
        Path dir = Paths.get(uploadDir, "attachments", String.valueOf(newsId)).toAbsolutePath().normalize();
        try {
            Files.createDirectories(dir);
            Files.copy(file.getInputStream(), dir.resolve(storageName));
        } catch (IOException e) {
            throw new BizException(500, "附件保存失败");
        }

        NewsAttachment attachment = new NewsAttachment();
        attachment.setNewsId(newsId);
        attachment.setFileName(original);
        attachment.setFileType(file.getContentType());
        attachment.setFileSize(file.getSize());
        attachment.setUploaderId(uploaderId);
        attachment.setFileUrl("");
        attachment.setCreateTime(LocalDateTime.now());
        attachmentMapper.insert(attachment);
        attachment.setFileUrl("/api/v14/attachments/" + attachment.getId() + "/download");
        attachmentMapper.updateById(attachment);
        return attachment;
    }

    public AttachmentDownload download(Long id) {
        NewsAttachment attachment = attachmentMapper.selectById(id);
        if (attachment == null) throw new BizException(404, "附件不存在");
        Path dir = Paths.get(uploadDir, "attachments", String.valueOf(attachment.getNewsId())).toAbsolutePath().normalize();
        try {
            if (Files.isDirectory(dir)) {
                try (var files = Files.list(dir)) {
                    Path target = files.filter(path -> path.getFileName().toString().endsWith("_" + attachment.getFileName()))
                            .findFirst().orElse(null);
                    if (target != null) {
                        return new AttachmentDownload(Files.readAllBytes(target), attachment.getFileName(),
                                StringUtils.hasText(attachment.getFileType()) ? attachment.getFileType() : "application/octet-stream");
                    }
                }
            }
        } catch (IOException ignored) {
        }
        String contentType = StringUtils.hasText(attachment.getFileType()) ? attachment.getFileType() : "text/plain";
        String content = "国际新闻事件管理系统演示附件\n文件名：" + attachment.getFileName()
                + "\n关联新闻ID：" + attachment.getNewsId() + "\n说明：该附件为初始化演示数据，上传新附件后将下载实际文件。\n";
        return new AttachmentDownload(content.getBytes(StandardCharsets.UTF_8), attachment.getFileName(), contentType);
    }

    public void delete(Long id) {
        NewsAttachment attachment = attachmentMapper.selectById(id);
        if (attachment == null) return;
        deleteStoredFile(attachment);
        attachmentMapper.deleteById(id);
    }

    public void deleteByNews(Long newsId) {
        List<NewsAttachment> attachments = listByNews(newsId);
        for (NewsAttachment attachment : attachments) {
            deleteStoredFile(attachment);
        }
        attachmentMapper.delete(new LambdaQueryWrapper<NewsAttachment>().eq(NewsAttachment::getNewsId, newsId));
    }

    private void deleteStoredFile(NewsAttachment attachment) {
        Path dir = Paths.get(uploadDir, "attachments", String.valueOf(attachment.getNewsId())).toAbsolutePath().normalize();
        if (!Files.isDirectory(dir)) return;
        try (var files = Files.list(dir)) {
            files.filter(path -> path.getFileName().toString().endsWith("_" + attachment.getFileName()))
                    .forEach(path -> {
                        try { Files.deleteIfExists(path); } catch (IOException ignored) { }
                    });
        } catch (IOException ignored) {
        }
    }

    public record AttachmentDownload(byte[] bytes, String fileName, String contentType) {
    }
}
