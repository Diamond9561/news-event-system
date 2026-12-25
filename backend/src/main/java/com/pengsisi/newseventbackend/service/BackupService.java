package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pengsisi.newseventbackend.entity.DataBackupRecord;
import com.pengsisi.newseventbackend.mapper.DataBackupRecordMapper;
import com.pengsisi.newseventbackend.mapper.EventMapper;
import com.pengsisi.newseventbackend.mapper.NewsMapper;
import com.pengsisi.newseventbackend.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class BackupService {
    private final DataBackupRecordMapper backupMapper;
    private final NewsMapper newsMapper;
    private final EventMapper eventMapper;
    private final SysUserMapper userMapper;
    private final OperationLogService operationLogService;
    private final ObjectMapper objectMapper;

    @Value("${app.backup-dir:./backups}")
    private String backupDir;

    public List<DataBackupRecord> list() {
        return backupMapper.selectList(
                new LambdaQueryWrapper<DataBackupRecord>().orderByDesc(DataBackupRecord::getCreateTime)
        );
    }

    public DataBackupRecord trigger(Long operatorId, String remark) {
        LocalDateTime now = LocalDateTime.now();
        String stamp = now.format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String name = "news_event_" + stamp + ".json";
        Path dir = Paths.get(backupDir).toAbsolutePath().normalize();
        Path target = dir.resolve(name).normalize();
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("database", "news_event");
        snapshot.put("createdAt", now.toString());
        snapshot.put("newsCount", newsMapper.selectCount(null));
        snapshot.put("publishedNewsCount", newsMapper.selectCount(
                new LambdaQueryWrapper<com.pengsisi.newseventbackend.entity.News>()
                        .eq(com.pengsisi.newseventbackend.entity.News::getStatus, "published")));
        snapshot.put("eventCount", eventMapper.selectCount(null));
        snapshot.put("userCount", userMapper.selectCount(null));
        snapshot.put("note", "课程演示逻辑备份索引；生产环境请使用 mysqldump 或云数据库快照。");

        DataBackupRecord record = new DataBackupRecord();
        record.setBackupName(name);
        record.setBackupPath(target.toString());
        record.setOperatorId(operatorId);
        record.setRemark(remark);
        record.setCreateTime(now);
        try {
            Files.createDirectories(dir);
            byte[] bytes = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(snapshot).getBytes(StandardCharsets.UTF_8);
            Files.write(target, bytes);
            record.setFileSize((long) bytes.length);
            record.setStatus("success");
        } catch (IOException e) {
            record.setFileSize(0L);
            record.setStatus("failed");
            record.setRemark((remark == null ? "" : remark + "；") + "备份文件写入失败：" + e.getMessage());
        }
        record.setFinishTime(LocalDateTime.now());
        Long logId = operationLogService.logAndReturnId(operatorId, "DATA_BACKUP", "BACKUP", null, name,
                "触发数据备份，结果：" + record.getStatus());
        record.setOperationLogId(logId);
        backupMapper.insert(record);
        return record;
    }
}
