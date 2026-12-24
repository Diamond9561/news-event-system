package com.pengsisi.newseventbackend.service;

import com.pengsisi.newseventbackend.common.BizException;
import com.pengsisi.newseventbackend.dto.NewsImportRecordVO;
import com.pengsisi.newseventbackend.dto.NewsImportReportVO;
import com.pengsisi.newseventbackend.dto.NewsImportRowVO;
import com.pengsisi.newseventbackend.dto.NewsSaveRequest;
import com.pengsisi.newseventbackend.entity.Event;
import com.pengsisi.newseventbackend.entity.News;
import com.pengsisi.newseventbackend.entity.NewsCategory;
import com.pengsisi.newseventbackend.entity.NewsImportRecord;
import com.pengsisi.newseventbackend.entity.NewsSource;
import com.pengsisi.newseventbackend.entity.Tag;
import com.pengsisi.newseventbackend.mapper.EventMapper;
import com.pengsisi.newseventbackend.mapper.NewsCategoryMapper;
import com.pengsisi.newseventbackend.mapper.NewsImportRecordMapper;
import com.pengsisi.newseventbackend.mapper.NewsMapper;
import com.pengsisi.newseventbackend.mapper.NewsSourceMapper;
import com.pengsisi.newseventbackend.mapper.SysUserMapper;
import com.pengsisi.newseventbackend.mapper.TagMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NewsImportService {

    private static final List<String> HEADERS = List.of(
            "标题", "摘要", "详细介绍", "要点摘录", "分类", "信源", "原文链接",
            "发布时间", "地区", "所属事件", "封面图", "正文配图", "图注", "图片署名", "标签"
    );

    private static final Set<String> ALLOWED_IMAGES = Set.of(
            "/images/demo/hero-aerospace.webp",
            "/images/demo/hero-high-speed-rail.webp",
            "/images/demo/hero-green-ecology.webp",
            "/images/demo/hero-tech-innovation.webp",
            "/images/demo/category-politics.webp",
            "/images/demo/category-economy.webp",
            "/images/demo/category-culture.webp",
            "/images/demo/category-rural.webp",
            "/images/demo/category-sports.webp",
            "/images/demo/category-livelihood.webp",
            "/images/demo/category-climate.webp",
            "/images/demo/category-international-shipping.webp",
            "/images/demo/fallback.svg"
    );

    private boolean allowedImage(String path) {
        return ALLOWED_IMAGES.contains(path) || path.matches("^/images/demo/news-\\d{3}\\.webp$");
    }

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final NewsMapper newsMapper;
    private final NewsSourceMapper newsSourceMapper;
    private final EventMapper eventMapper;
    private final TagMapper tagMapper;
    private final NewsCategoryMapper newsCategoryMapper;
    private final NewsService newsService;
    private final NewsImportRecordMapper newsImportRecordMapper;
    private final SysUserMapper sysUserMapper;
    private final ObjectMapper objectMapper;

    public byte[] template() {
        String[] example = {
                "示例：请在导入前修改标题",
                "示例摘要，概述新闻主要内容。",
                "第一段示例内容，说明事件背景。||第二段示例内容，介绍最新进展与关注点。",
                "要点一|要点二|要点三",
                "时政",
                "中国政府网",
                "https://www.gov.cn/#demo-import-example",
                "",
                "中国",
                "中国元首外交与全球治理",
                "/images/demo/news-001.webp",
                "/images/demo/news-002.webp",
                "新闻配图（示意图）",
                "AI 生成示意图",
                "时政|中国"
        };
        StringBuilder sb = new StringBuilder();
        sb.append('\ufeff');
        sb.append(joinCsv(HEADERS)).append("\r\n");
        sb.append(joinCsv(List.of(example))).append("\r\n");
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    public NewsImportReportVO preview(MultipartFile file) {
        return process(file, null, false);
    }

    public List<NewsImportRecordVO> records(Long editorId) {
        return newsImportRecordMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<NewsImportRecord>()
                        .eq(NewsImportRecord::getEditorId, editorId)
                        .orderByDesc(NewsImportRecord::getCreateTime)
                        .orderByDesc(NewsImportRecord::getId)
                        .last("LIMIT 30")
        ).stream().map(record -> {
            NewsImportRecordVO vo = new NewsImportRecordVO();
            vo.setId(record.getId());
            vo.setFileName(record.getFileName());
            vo.setTotalRows(record.getTotalRows());
            vo.setValidRows(record.getValidRows());
            vo.setDuplicateRows(record.getDuplicateRows());
            vo.setInvalidRows(record.getInvalidRows());
            vo.setImportedRows(record.getImportedRows());
            int duplicate = record.getDuplicateRows() == null ? 0 : record.getDuplicateRows();
            int invalid = record.getInvalidRows() == null ? 0 : record.getInvalidRows();
            vo.setFailedRows(duplicate + invalid);
            vo.setOperatorName(operatorName(record.getEditorId()));
            vo.setFailureSummary(buildFailureSummary(record));
            vo.setReportJson(record.getReportJson());
            vo.setCreateTime(record.getCreateTime());
            return vo;
        }).toList();
    }

    private String operatorName(Long editorId) {
        var user = editorId == null ? null : sysUserMapper.selectById(editorId);
        if (user == null) {
            return "-";
        }
        return StringUtils.hasText(user.getRealName()) ? user.getRealName() : user.getUsername();
    }

    private String buildFailureSummary(NewsImportRecord record) {
        if (record.getReportJson() != null && !record.getReportJson().isBlank()) {
            try {
                NewsImportReportVO report = objectMapper.readValue(record.getReportJson(), NewsImportReportVO.class);
                if (report.getRows() != null) {
                    java.util.LinkedHashSet<String> messages = new java.util.LinkedHashSet<>();
                    for (NewsImportRowVO row : report.getRows()) {
                        if (row.getStatus() != null && !"imported".equalsIgnoreCase(row.getStatus())
                                && row.getMessage() != null && !row.getMessage().isBlank()) {
                            messages.add(row.getMessage());
                        }
                    }
                    if (!messages.isEmpty()) {
                        return String.join("；", messages);
                    }
                }
            } catch (Exception ignored) {
                // 报告JSON异常时退化为数量摘要
            }
        }
        int duplicate = record.getDuplicateRows() == null ? 0 : record.getDuplicateRows();
        int invalid = record.getInvalidRows() == null ? 0 : record.getInvalidRows();
        if (duplicate + invalid == 0) {
            return "全部导入成功";
        }
        return "重复" + duplicate + "条，无效" + invalid + "条";
    }

    public NewsImportReportVO commit(MultipartFile file, Long editorId) {
        NewsImportReportVO report = process(file, editorId, true);
        NewsImportRecord record = new NewsImportRecord();
        record.setEditorId(editorId);
        record.setFileName(file.getOriginalFilename() != null ? file.getOriginalFilename() : "import.csv");
        record.setTotalRows(report.getTotalRows());
        record.setValidRows(report.getValidCount());
        record.setDuplicateRows(report.getDuplicateCount());
        record.setInvalidRows(report.getInvalidCount());
        record.setImportedRows(report.getImportedCount());
        try {
            record.setReportJson(objectMapper.writeValueAsString(report));
        } catch (Exception e) {
            record.setReportJson("{}");
        }
        newsImportRecordMapper.insert(record);
        return report;
    }

    private NewsImportReportVO process(MultipartFile file, Long editorId, boolean commit) {
        if (file == null || file.isEmpty()) {
            throw new BizException(400, "请上传 CSV 文件");
        }
        String text;
        try {
            text = new String(file.getBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new BizException(400, "CSV 文件读取失败");
        }
        if (text.startsWith("\ufeff")) {
            text = text.substring(1);
        }
        List<List<String>> records = parseCsv(text);
        if (records.isEmpty()) {
            throw new BizException(400, "CSV 文件为空");
        }
        Map<String, Integer> headerIndex = new HashMap<>();
        List<String> headerRow = records.get(0);
        for (int i = 0; i < headerRow.size(); i++) {
            headerIndex.put(headerRow.get(i).trim(), i);
        }
        List<String> missingHeaders = HEADERS.stream().filter(h -> !headerIndex.containsKey(h)).toList();
        if (!missingHeaders.isEmpty()) {
            throw new BizException(400, "CSV 缺少列：" + String.join("、", missingHeaders));
        }

        Map<String, NewsCategory> categoryByName = newsCategoryMapper.selectList(null).stream()
                .collect(Collectors.toMap(NewsCategory::getCategoryName, Function.identity()));
        Map<String, NewsCategory> categoryByCode = newsCategoryMapper.selectList(null).stream()
                .collect(Collectors.toMap(NewsCategory::getCategoryCode, Function.identity()));
        List<NewsSource> sources = newsSourceMapper.selectList(null);
        Map<String, NewsSource> sourceByName = sources.stream()
                .collect(Collectors.toMap(NewsSource::getSourceName, Function.identity()));
        Map<Long, NewsSource> sourceById = sources.stream()
                .collect(Collectors.toMap(NewsSource::getId, Function.identity()));
        List<Event> events = eventMapper.selectList(null);
        Map<String, Event> eventByName = events.stream()
                .collect(Collectors.toMap(Event::getEventName, Function.identity()));
        Map<Long, Event> eventById = events.stream()
                .collect(Collectors.toMap(Event::getId, Function.identity()));
        List<Tag> tags = tagMapper.selectList(null);
        Map<String, Tag> tagByName = tags.stream()
                .collect(Collectors.toMap(Tag::getTagName, Function.identity()));
        Map<Long, Tag> tagById = tags.stream()
                .collect(Collectors.toMap(Tag::getId, Function.identity()));
        Set<String> existingUrls = new HashSet<>(newsMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<News>()
                        .select(News::getSourceUrl)
        ).stream().map(News::getSourceUrl).toList());

        NewsImportReportVO report = new NewsImportReportVO();
        List<NewsImportRowVO> rowReports = new ArrayList<>();
        Set<String> seenUrls = new LinkedHashSet<>();
        int total = 0;
        int valid = 0;
        int duplicate = 0;
        int invalid = 0;
        int imported = 0;

        for (int r = 1; r < records.size(); r++) {
            List<String> record = records.get(r);
            boolean allBlank = record.stream().allMatch(value -> !StringUtils.hasText(value));
            if (allBlank) {
                continue;
            }
            total++;
            Map<String, String> row = new HashMap<>();
            for (String header : HEADERS) {
                int idx = headerIndex.get(header);
                row.put(header, idx < record.size() ? record.get(idx).trim() : "");
            }
            String title = row.get("标题");
            String sourceUrl = row.get("原文链接");

            List<String> errors = new ArrayList<>();
            List<String> duplicateErrors = new ArrayList<>();
            for (String required : List.of("标题", "摘要", "详细介绍", "分类", "信源", "原文链接", "地区", "封面图", "正文配图")) {
                if (!StringUtils.hasText(row.get(required))) {
                    errors.add(required + "不能为空");
                }
            }
            NewsCategory category = resolveCategory(row.get("分类"), categoryByName, categoryByCode);
            if (StringUtils.hasText(row.get("分类")) && category == null) {
                errors.add("分类不存在：" + row.get("分类"));
            }
            NewsSource source = resolveSource(row.get("信源"), sourceByName, sourceById);
            if (StringUtils.hasText(row.get("信源")) && source == null) {
                errors.add("信源不存在：" + row.get("信源"));
            }
            Event event = null;
            if (StringUtils.hasText(row.get("所属事件"))) {
                event = resolveEvent(row.get("所属事件"), eventByName, eventById);
                if (event == null) {
                    errors.add("所属事件不存在：" + row.get("所属事件"));
                }
            }
            List<Long> tagIds = new ArrayList<>();
            if (StringUtils.hasText(row.get("标签"))) {
                for (String rawTag : row.get("标签").split("\\|")) {
                    String tagText = rawTag.trim();
                    if (!StringUtils.hasText(tagText)) {
                        continue;
                    }
                    Tag tag = resolveTag(tagText, tagByName, tagById);
                    if (tag == null) {
                        errors.add("标签不存在：" + tagText);
                    } else if (!tagIds.contains(tag.getId())) {
                        tagIds.add(tag.getId());
                    }
                }
            }
            if (StringUtils.hasText(row.get("封面图")) && !allowedImage(row.get("封面图"))) {
                errors.add("封面图路径不在图片包中：" + row.get("封面图"));
            }
            if (StringUtils.hasText(row.get("正文配图")) && !allowedImage(row.get("正文配图"))) {
                errors.add("正文配图路径不在图片包中：" + row.get("正文配图"));
            }
            LocalDateTime publishTime = null;
            if (StringUtils.hasText(row.get("发布时间"))) {
                try {
                    publishTime = LocalDateTime.parse(row.get("发布时间"), TIME_FORMAT);
                } catch (Exception e) {
                    errors.add("发布时间格式应为 yyyy-MM-dd HH:mm:ss");
                }
            }
            if (StringUtils.hasText(sourceUrl)) {
                boolean dbDuplicate = existingUrls.contains(sourceUrl);
                boolean fileDuplicate = seenUrls.contains(sourceUrl);
                seenUrls.add(sourceUrl);
                if (dbDuplicate) {
                    duplicateErrors.add("原文链接在数据库中已存在");
                }
                if (fileDuplicate) {
                    duplicateErrors.add("原文链接在文件中重复");
                }
            }

            NewsImportRowVO rowVO = new NewsImportRowVO();
            rowVO.setRowNumber(r + 1);
            rowVO.setTitle(title);
            rowVO.setSourceUrl(sourceUrl);

            if (!errors.isEmpty()) {
                rowVO.setStatus("invalid");
                rowVO.setMessage(String.join("；", concat(errors, duplicateErrors)));
                invalid++;
                rowReports.add(rowVO);
                continue;
            }
            if (!duplicateErrors.isEmpty()) {
                rowVO.setStatus("duplicate");
                rowVO.setMessage(String.join("；", duplicateErrors));
                duplicate++;
                rowReports.add(rowVO);
                continue;
            }

            valid++;
            NewsSaveRequest req = new NewsSaveRequest();
            req.setTitle(title);
            req.setSummary(row.get("摘要"));
            req.setContent(row.get("详细介绍").replace("||", "\n\n"));
            req.setKeyPoints(row.get("要点摘录").replace("|", "\n"));
            req.setCategoryId(category.getId());
            req.setSourceId(source.getId());
            req.setSourceUrl(sourceUrl);
            req.setPublishTime(publishTime);
            req.setRegion(row.get("地区"));
            req.setEventId(event != null ? event.getId() : null);
            req.setCoverImage(row.get("封面图"));
            req.setContentImage(row.get("正文配图"));
            req.setImageCaption(StringUtils.hasText(row.get("图注")) ? row.get("图注") : "新闻配图（示意图）");
            req.setImageCredit(StringUtils.hasText(row.get("图片署名")) ? row.get("图片署名") : "AI 生成示意图");
            req.setTagIds(tagIds);

            if (commit) {
                try {
                    newsService.create(req, editorId);
                    rowVO.setStatus("imported");
                    rowVO.setMessage("导入成功，状态为草稿");
                    imported++;
                } catch (Exception e) {
                    rowVO.setStatus("failed");
                    rowVO.setMessage("导入失败：" + (StringUtils.hasText(e.getMessage()) ? e.getMessage() : "未知错误"));
                }
            } else {
                rowVO.setStatus("valid");
                rowVO.setMessage("校验通过");
            }
            rowReports.add(rowVO);
        }

        report.setTotalRows(total);
        report.setValidCount(valid);
        report.setDuplicateCount(duplicate);
        report.setInvalidCount(invalid);
        report.setImportedCount(imported);
        report.setRows(rowReports);
        return report;
    }

    private List<String> concat(List<String> a, List<String> b) {
        List<String> result = new ArrayList<>(a);
        result.addAll(b);
        return result;
    }

    private NewsCategory resolveCategory(String value, Map<String, NewsCategory> byName, Map<String, NewsCategory> byCode) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        if (byName.containsKey(value)) {
            return byName.get(value);
        }
        return byCode.get(value);
    }

    private NewsSource resolveSource(String value, Map<String, NewsSource> byName, Map<Long, NewsSource> byId) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        if (byName.containsKey(value)) {
            return byName.get(value);
        }
        Long id = parseLong(value);
        return id != null ? byId.get(id) : null;
    }

    private Event resolveEvent(String value, Map<String, Event> byName, Map<Long, Event> byId) {
        if (byName.containsKey(value)) {
            return byName.get(value);
        }
        Long id = parseLong(value);
        return id != null ? byId.get(id) : null;
    }

    private Tag resolveTag(String value, Map<String, Tag> byName, Map<Long, Tag> byId) {
        if (byName.containsKey(value)) {
            return byName.get(value);
        }
        Long id = parseLong(value);
        return id != null ? byId.get(id) : null;
    }

    private Long parseLong(String value) {
        try {
            return Long.parseLong(value);
        } catch (Exception e) {
            return null;
        }
    }

    private String joinCsv(List<String> values) {
        return values.stream().map(this::csvField).collect(Collectors.joining(","));
    }

    private String csvField(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private List<List<String>> parseCsv(String text) {
        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < text.length() && text.charAt(i + 1) == '"') {
                        field.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    field.append(c);
                }
            } else if (c == '"') {
                inQuotes = true;
            } else if (c == ',') {
                row.add(field.toString());
                field.setLength(0);
            } else if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n') {
                    i++;
                }
                row.add(field.toString());
                field.setLength(0);
                if (!row.isEmpty() && !(row.size() == 1 && row.get(0).isEmpty())) {
                    rows.add(new ArrayList<>(row));
                }
                row.clear();
            } else {
                field.append(c);
            }
        }
        if (field.length() > 0 || !row.isEmpty()) {
            row.add(field.toString());
            rows.add(new ArrayList<>(row));
        }
        return rows;
    }
}
