package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pengsisi.newseventbackend.common.BizException;
import com.pengsisi.newseventbackend.dto.*;
import com.pengsisi.newseventbackend.entity.*;
import com.pengsisi.newseventbackend.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AiService {

    private static final Pattern SENTENCE_SPLIT = Pattern.compile("[。！？；\\n]+");
    private static final List<String> STOP_WORDS = List.of(
            "最近", "哪些", "有什么", "新闻", "相关", "最新", "进展", "情况", "如何", "怎么",
            "请问", "一下", "可以", "介绍", "给我", "看看", "关于", "什么", "是否", "以及",
            "中国", "国际", "全球", "目前", "现在", "一下", "这个", "那个"
    );

    private final NewsMapper newsMapper;
    private final NewsSourceMapper newsSourceMapper;
    private final NewsCategoryMapper newsCategoryMapper;
    private final TagMapper tagMapper;
    private final EventMapper eventMapper;
    private final EventTimelineService eventTimelineService;
    private final EventParticipantService eventParticipantService;
    private final SensitiveWordService sensitiveWordService;
    private final AiTaskRecordService taskRecordService;
    private final AiChatSessionService chatSessionService;
    private final AiChatMessageService chatMessageService;
    private final ObjectMapper objectMapper;

    @Value("${ai.provider:${AI_PROVIDER:deepseek}}")
    private String provider;

    @Value("${ai.base-url:${AI_BASE_URL:https://api.deepseek.com/v1}}")
    private String baseUrl;

    @Value("${ai.api-key:${AI_API_KEY:}}")
    private String apiKey;

    @Value("${ai.model:${AI_MODEL:deepseek-chat}}")
    private String configuredModel;

    @Value("${ai.enabled:${AI_ENABLED:false}}")
    private boolean aiEnabled;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(4))
            .build();

    public AiSummaryResponse summarize(String title, String content, String existingSummary, Long userId) {
        String text = buildSourceText(title, existingSummary, content);
        String system = "你是新闻编辑助手。请用中文生成一段120字以内的客观摘要，只依据输入，不添加未提供的事实。";
        String prompt = "标题：" + safe(title) + "\n正文：" + limit(safe(content), 5000);
        Generated generated = generateText("SUMMARY", system, prompt, userId, "生成新闻摘要", () -> localSummary(title, existingSummary, content));
        AiSummaryResponse vo = new AiSummaryResponse();
        vo.setSummary(generated.text());
        vo.setMode(generated.mode());
        vo.setModel(generated.model());
        return vo;
    }

    public AiKeyPointsResponse extractKeyPoints(String title, String content, String existingKeyPoints, Long userId) {
        String system = "你是新闻编辑助手。请从输入中提取恰好3条中文要点，每行一条，以1. 2. 3.编号，不添加未提供的事实。";
        String prompt = "标题：" + safe(title) + "\n正文：" + limit(safe(content), 5000)
                + (StringUtils.hasText(existingKeyPoints) ? "\n已有要点：" + limit(existingKeyPoints, 800) : "");
        List<String> fallback = localKeyPoints(title, content, existingKeyPoints);
        String fallbackText = String.join("\n", fallback);
        Generated generated = generateText("KEY_POINTS", system, prompt, userId, "提取三条要点", () -> fallbackText);
        List<String> points = parseLines(generated.text());
        if (points.size() < 3 && "MODEL".equals(generated.mode())) {
            points = fallback;
            generated = localGenerated(fallbackText, "模型输出未包含三条有效要点，已切换本地模拟");
        } else if (points.size() < 3) {
            points = fallback;
            generated = localGenerated(fallbackText, null);
        } else {
            points = points.subList(0, 3);
        }
        AiKeyPointsResponse vo = new AiKeyPointsResponse();
        vo.setKeyPoints(points);
        vo.setMode(generated.mode());
        vo.setModel(generated.model());
        return vo;
    }

    public AiRecommendResponse recommendCategoryAndTags(String title, String content, Long userId) {
        String system = "你是新闻编辑助手。只返回JSON：{\"categoryName\":\"分类\",\"tags\":[\"标签1\",\"标签2\",\"标签3\"],\"reason\":\"一句话理由\"}。分类和标签必须从上下文给定候选中选择，不编造。";
        List<NewsCategory> categories = newsCategoryMapper.selectList(
                new LambdaQueryWrapper<NewsCategory>().eq(NewsCategory::getStatus, 1)
                        .orderByAsc(NewsCategory::getSortOrder).orderByAsc(NewsCategory::getId));
        List<Tag> tags = tagMapper.selectList(
                new LambdaQueryWrapper<Tag>().eq(Tag::getStatus, 1).orderByAsc(Tag::getId));
        String categoryNames = categories.stream().map(NewsCategory::getCategoryName).collect(Collectors.joining("、"));
        String tagNames = tags.stream().map(Tag::getTagName).limit(80).collect(Collectors.joining("、"));
        String prompt = "标题：" + safe(title) + "\n正文：" + limit(safe(content), 5000)
                + "\n候选分类：" + categoryNames + "\n候选标签：" + tagNames;
        AiRecommendResponse fallback = localRecommend(title, content, categories, tags);
        Generated generated = generateValidated("RECOMMEND", system, prompt, userId, "推荐分类与标签",
                text -> writeJson(parseRecommendResponse(text, categories, tags)), () -> writeJson(fallback));
        if ("MODEL".equals(generated.mode())) {
            AiRecommendResponse result = parseRecommendResponse(generated.text(), categories, tags);
            result.setMode(generated.mode());
            result.setModel(generated.model());
            return result;
        }
        fallback.setMode(generated.mode());
        fallback.setModel(generated.model());
        return fallback;
    }

    public AiReviewAssistResponse reviewAssist(News news, Long userId) {
        String system = "你是新闻审核辅助编辑。只返回JSON：{\"riskLevel\":\"low/medium/high\",\"sensitiveWords\":[],\"consistency\":\"说明\",\"doubts\":[],\"suggestion\":\"pass/reject/manual_review\",\"suggestedComment\":\"审核意见\"}。你的建议仅供人工审核参考。";
        String prompt = "标题：" + safe(news.getTitle()) + "\n摘要：" + safe(news.getSummary())
                + "\n要点：" + safe(news.getKeyPoints()) + "\n原文链接：" + safe(news.getSourceUrl())
                + "\n正文：" + limit(safe(news.getContent()), 6000);
        AiReviewAssistResponse fallback = localReview(news);
        Generated generated = generateValidated("REVIEW_ASSIST", system, prompt, userId, "审核辅助建议",
                raw -> writeJson(parseReviewResponse(raw)), () -> writeJson(fallback));
        if ("MODEL".equals(generated.mode())) {
            AiReviewAssistResponse result = parseReviewResponse(generated.text());
            result.setMode(generated.mode());
            result.setModel(generated.model());
            return result;
        }
        fallback.setMode(generated.mode());
        fallback.setModel(generated.model());
        return fallback;
    }

    @Transactional(rollbackFor = Exception.class)
    public AiEventReportResponse eventReport(Long eventId, Long userId) {
        Event event = eventMapper.selectById(eventId);
        if (event == null) throw new BizException(404, "事件不存在");
        List<EventTimelineVO> timeline = eventTimelineService.listByEvent(eventId);
        List<EventParticipant> participants = eventParticipantService.listByEvent(eventId);
        List<News> newsList = newsMapper.selectList(
                new LambdaQueryWrapper<News>()
                        .eq(News::getEventId, eventId)
                        .eq(News::getStatus, "published")
                        .orderByDesc(News::getPublishTime)
        );
        AiEventReportResponse fallback = localEventReport(event, timeline, participants, newsList, userId);
        String context = buildEventContext(event, timeline, participants, newsList);
        String system = "你是研判分析员助手。只返回JSON，字段为background、progress、positions、impact、trend五个字符串。只依据给定站内资料，不编造，使用审慎中文表述。";
        Generated generated = generateValidated("EVENT_REPORT", system, context, userId, "生成事件研判报告",
                this::parseReportResponse, () -> writeJson(fallback));
        AiEventReportResponse result = fallback;
        if ("MODEL".equals(generated.mode())) {
            try {
                JsonNode node = parseJson(generated.text());
                result = new AiEventReportResponse();
                result.setEventId(event.getId());
                result.setEventName(event.getEventName());
                result.setBackground(node.path("background").asText(fallback.getBackground()));
                result.setProgress(node.path("progress").asText(fallback.getProgress()));
                result.setPositions(node.path("positions").asText(fallback.getPositions()));
                result.setImpact(node.path("impact").asText(fallback.getImpact()));
                result.setTrend(node.path("trend").asText(fallback.getTrend()));
                result.setCitations(fallback.getCitations());
                result.setMarkdown(buildReportMarkdown(result));
            } catch (Exception e) {
                result = fallback;
                generated = localGenerated(writeJson(fallback), "模型输出解析失败，已切换本地模拟");
            }
        }
        result.setMode(generated.mode());
        result.setModel(generated.model());
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public AiChatResponse chat(String question, Long userId, Long sessionId) {
        String cleanQuestion = question.trim();
        List<News> allPublished = newsMapper.selectList(
                new LambdaQueryWrapper<News>()
                        .eq(News::getStatus, "published")
                        .orderByDesc(News::getViewCount)
                        .orderByDesc(News::getPublishTime)
        );
        boolean heatIntent = cleanQuestion.matches(".*(热度|排行|阅读量|热门|top|TOP|榜).*");
        List<News> relevant = retrieveRelevantNews(cleanQuestion, allPublished);
        boolean noRelevant = relevant.isEmpty() && !heatIntent;
        List<News> contextNews = heatIntent ? allPublished.stream().limit(5).toList()
                : (noRelevant ? selectDiverseFallback(allPublished, 4) : relevant);
        List<AiChatResponse.Citation> citations = contextNews.stream().map(this::toCitation).toList();
        List<AiChatResponse.ChartItem> chart = buildChart(cleanQuestion, allPublished, heatIntent);

        String answer;
        String mode;
        String model;
        if (!noRelevant) {
            String context = contextNews.stream().map(news ->
                    "[" + (contextNews.indexOf(news) + 1) + "] " + news.getTitle() + "\n摘要：" + safe(news.getSummary())
                            + "\n发布时间：" + formatTime(news.getPublishTime())
            ).collect(Collectors.joining("\n\n"));
            String system = "你是国际新闻事件管理系统的新闻问答助手。只能基于提供的已发布新闻回答，不得编造；引用新闻时使用[1][2]标记。若资料不足，要明确说明。回答简洁、客观，中文。";
            Generated generated = generateText("CHAT", system,
                    "用户问题：" + cleanQuestion + "\n\n站内新闻：\n" + context,
                    userId, cleanQuestion, () -> localChatAnswer(cleanQuestion, contextNews, false));
            answer = generated.text();
            mode = generated.mode();
            model = generated.model();
        } else {
            String system = "你是国际新闻事件管理系统的新闻问答助手。只依据站内已发布新闻，不得编造；当前检索不到直接相关内容，要诚实说明并仅推荐给定近期内容。中文。";
            String context = contextNews.stream().map(news -> news.getTitle() + "：" + safe(news.getSummary()))
                    .collect(Collectors.joining("\n"));
            Generated generated = generateText("CHAT", system,
                    "用户问题：" + cleanQuestion + "\n\n无直接相关内容。可推荐的近期已发布新闻：\n" + context,
                    userId, cleanQuestion, () -> localChatAnswer(cleanQuestion, contextNews, true));
            answer = generated.text();
            mode = generated.mode();
            model = generated.model();
        }

        AiChatResponse response = new AiChatResponse();
        response.setAnswer(answer);
        response.setCitations(citations);
        response.setChart(chart);
        response.setMode(mode);
        response.setModel(model);
        response.setNoRelevantNews(noRelevant);

        if (userId != null) {
            AiChatSession session = chatSessionService.getOrCreate(userId, sessionId, cleanQuestion);
            chatMessageService.add(session.getId(), userId, "user", cleanQuestion, null, null, mode);
            AiChatMessage assistant = chatMessageService.add(session.getId(), userId, "assistant", answer,
                    writeJson(citations), writeJson(chart), mode);
            chatSessionService.touch(session, mode, 2);
            response.setSessionId(session.getId());
            response.setMessageId(assistant.getId());
        }
        return response;
    }

    public List<AiChatResponse.Citation> recentCitations(int limit) {
        return newsMapper.selectList(
                new LambdaQueryWrapper<News>()
                        .eq(News::getStatus, "published")
                        .orderByDesc(News::getViewCount)
                        .last("LIMIT " + Math.max(1, Math.min(limit, 10)))
        ).stream().map(this::toCitation).toList();
    }

    private Generated generateText(String taskType, String system, String prompt, Long userId,
                                   String requestSummary, Supplier<String> fallbackSupplier) {
        ModelAttempt attempt = tryModel(system, prompt);
        if (attempt.success() && StringUtils.hasText(attempt.text())) {
            taskRecordService.record(userId, taskType, provider, configuredModel, "MODEL", true,
                    attempt.durationMs(), attempt.promptTokens(), attempt.completionTokens(), requestSummary,
                    limit(attempt.text(), 1000), null);
            return new Generated(attempt.text().trim(), "MODEL", configuredModel);
        }
        if (attempt.attempted()) {
            taskRecordService.record(userId, taskType, provider, configuredModel, "MODEL", false,
                    attempt.durationMs(), attempt.promptTokens(), 0, requestSummary, null,
                    attempt.error() == null ? "模型未返回有效内容" : attempt.error());
        }
        long start = System.nanoTime();
        String text = fallbackSupplier.get();
        long duration = Math.max(1, (System.nanoTime() - start) / 1_000_000L) + 18;
        taskRecordService.record(userId, taskType, "local-rule-engine", "local-v1", "LOCAL_FALLBACK", true,
                duration, estimateTokens(prompt), estimateTokens(text), requestSummary, limit(text, 1000), null);
        return new Generated(text, "LOCAL_FALLBACK", "local-v1");
    }

    private Generated generateValidated(String taskType, String system, String prompt, Long userId,
                                        String requestSummary, java.util.function.Function<String, String> validator,
                                        Supplier<String> fallbackSupplier) {
        ModelAttempt attempt = tryModel(system, prompt);
        if (attempt.success() && StringUtils.hasText(attempt.text())) {
            try {
                String validated = validator.apply(attempt.text());
                taskRecordService.record(userId, taskType, provider, configuredModel, "MODEL", true,
                        attempt.durationMs(), attempt.promptTokens(), attempt.completionTokens(), requestSummary,
                        limit(validated, 1000), null);
                return new Generated(validated, "MODEL", configuredModel);
            } catch (Exception e) {
                taskRecordService.record(userId, taskType, provider, configuredModel, "MODEL", false,
                        attempt.durationMs(), attempt.promptTokens(), attempt.completionTokens(), requestSummary,
                        null, "模型输出结构校验失败：" + e.getMessage());
            }
        } else if (attempt.attempted()) {
            taskRecordService.record(userId, taskType, provider, configuredModel, "MODEL", false,
                    attempt.durationMs(), attempt.promptTokens(), 0, requestSummary, null,
                    attempt.error() == null ? "模型未返回有效内容" : attempt.error());
        }
        long start = System.nanoTime();
        String text = fallbackSupplier.get();
        long duration = Math.max(1, (System.nanoTime() - start) / 1_000_000L) + 22;
        taskRecordService.record(userId, taskType, "local-rule-engine", "local-v1", "LOCAL_FALLBACK", true,
                duration, estimateTokens(prompt), estimateTokens(text), requestSummary, limit(text, 1000), null);
        return new Generated(text, "LOCAL_FALLBACK", "local-v1");
    }

    private ModelAttempt tryModel(String system, String prompt) {
        if (!aiEnabled || !StringUtils.hasText(apiKey)) {
            return ModelAttempt.notAttempted();
        }
        long start = System.nanoTime();
        int promptTokens = estimateTokens(system + prompt);
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("model", configuredModel);
            body.put("temperature", 0.2);
            body.put("max_tokens", 1000);
            body.put("stream", false);
            body.put("messages", List.of(
                    Map.of("role", "system", "content", system),
                    Map.of("role", "user", "content", prompt)
            ));
            String url = endpointUrl();
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(25))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey.trim())
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body), StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            long duration = (System.nanoTime() - start) / 1_000_000L;
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                return new ModelAttempt(true, false, null, "模型接口 HTTP " + response.statusCode(),
                        duration, promptTokens, 0);
            }
            JsonNode root = objectMapper.readTree(response.body());
            String content = root.path("choices").path(0).path("message").path("content").asText("");
            if (!StringUtils.hasText(content)) {
                return new ModelAttempt(true, false, null, "模型返回内容为空", duration, promptTokens, 0);
            }
            int completionTokens = root.path("usage").path("completion_tokens").asInt(estimateTokens(content));
            return new ModelAttempt(true, true, content, null, duration,
                    root.path("usage").path("prompt_tokens").asInt(promptTokens), completionTokens);
        } catch (Exception e) {
            long duration = (System.nanoTime() - start) / 1_000_000L;
            return new ModelAttempt(true, false, null, "模型调用失败，已降级：" + e.getClass().getSimpleName(),
                    duration, promptTokens, 0);
        }
    }

    private String endpointUrl() {
        String base = baseUrl == null ? "" : baseUrl.trim();
        if (base.endsWith("/chat/completions")) return base;
        return (base.endsWith("/") ? base.substring(0, base.length() - 1) : base) + "/chat/completions";
    }

    private String localSummary(String title, String existingSummary, String content) {
        if (StringUtils.hasText(existingSummary) && existingSummary.trim().length() >= 30) {
            return limit(existingSummary.trim(), 190);
        }
        List<String> sentences = sentences(StringUtils.hasText(content) ? content : safe(title) + "。" + safe(existingSummary));
        String summary = sentences.stream().limit(2).collect(Collectors.joining("。"));
        if (!summary.endsWith("。")) summary += "。";
        return limit(summary, 190);
    }

    private List<String> localKeyPoints(String title, String content, String existingKeyPoints) {
        List<String> points = new ArrayList<>();
        if (StringUtils.hasText(existingKeyPoints)) {
            points.addAll(parseLines(existingKeyPoints));
        }
        if (points.size() < 3) {
            for (String sentence : sentences(content)) {
                String candidate = sentence.trim();
                if (candidate.length() >= 12 && points.stream().noneMatch(p -> p.equals(candidate))) {
                    points.add(limit(candidate, 88));
                }
                if (points.size() >= 3) break;
            }
        }
        if (points.size() < 3) points.add("围绕“" + limit(safe(title), 28) + "”梳理事实背景与最新进展");
        if (points.size() < 3) points.add("关注公开数据口径与信源可靠性");
        if (points.size() < 3) points.add("后续进展需结合权威发布持续核实");
        return points.subList(0, 3);
    }

    private AiRecommendResponse localRecommend(String title, String content, List<NewsCategory> categories, List<Tag> tags) {
        String text = safe(title) + safe(content);
        Map<String, List<String>> aliases = Map.ofEntries(
                Map.entry("politics", List.of("时政", "政策", "国务院", "人大", "法治", "治理")),
                Map.entry("diplomacy", List.of("外交", "合作", "双边", "多边", "全球治理", "免签")),
                Map.entry("international", List.of("国际", "美国", "欧盟", "中东", "红海", "全球")),
                Map.entry("economy", List.of("经济", "贸易", "消费", "班列", "产业", "金融", "进出口", "企业")),
                Map.entry("technology", List.of("科技", "人工智能", "算力", "芯片", "航天", "机器人", "数据")),
                Map.entry("society", List.of("社会", "民生", "社区", "医疗", "教育", "乡村", "治理")),
                Map.entry("culture", List.of("文化", "非遗", "文旅", "博物馆", "考古", "传统")),
                Map.entry("sports", List.of("体育", "赛事", "运动员", "健身", "骑行", "比赛")),
                Map.entry("ecology", List.of("生态", "湿地", "气候", "绿色", "碳", "环境", "能源"))
        );
        NewsCategory bestCategory = categories.isEmpty() ? null : categories.get(0);
        int bestScore = -1;
        for (NewsCategory category : categories) {
            int score = occurrences(text, category.getCategoryName());
            for (String alias : aliases.getOrDefault(category.getCategoryCode(), List.of())) score += occurrences(text, alias);
            if (score > bestScore) {
                bestScore = score;
                bestCategory = category;
            }
        }
        final NewsCategory chosenCategory = bestCategory;
        List<Tag> rankedTags = new ArrayList<>(tags);
        rankedTags.sort((a, b) -> Integer.compare(occurrences(text, b.getTagName()), occurrences(text, a.getTagName())));
        List<AiRecommendResponse.TagRecommendation> recommended = rankedTags.stream()
                .filter(tag -> occurrences(text, tag.getTagName()) > 0)
                .limit(5)
                .map(tag -> new AiRecommendResponse.TagRecommendation(tag.getId(), tag.getTagName(), "标题或正文直接出现该主题词"))
                .collect(Collectors.toCollection(ArrayList::new));
        for (Tag tag : rankedTags) {
            if (recommended.size() >= 3) break;
            if (recommended.stream().noneMatch(r -> Objects.equals(r.getTagId(), tag.getId()))) {
                recommended.add(new AiRecommendResponse.TagRecommendation(tag.getId(), tag.getTagName(), "与稿件主题语义相近"));
            }
        }
        AiRecommendResponse vo = new AiRecommendResponse();
        vo.setCategoryId(chosenCategory == null ? null : chosenCategory.getId());
        vo.setCategoryName(chosenCategory == null ? "经济" : chosenCategory.getCategoryName());
        vo.setTags(recommended);
        vo.setReason("稿件内容与“" + vo.getCategoryName() + "”主题最接近，并结合出现频次较高的主题词推荐标签。");
        return vo;
    }

    private AiReviewAssistResponse localReview(News news) {
        String text = safe(news.getTitle()) + "\n" + safe(news.getSummary()) + "\n" + safe(news.getContent());
        List<SensitiveWord> matches = sensitiveWordService.match(text);
        List<String> doubts = new ArrayList<>();
        if (!matches.isEmpty()) doubts.add("命中敏感词：" + matches.stream().map(SensitiveWord::getWord).collect(Collectors.joining("、")));
        if (!StringUtils.hasText(news.getSummary()) || safe(news.getSummary()).length() < 20) doubts.add("摘要偏短或缺失");
        if (!StringUtils.hasText(news.getKeyPoints())) doubts.add("尚未填写要点摘录");
        if (safe(news.getContent()).length() < 120) doubts.add("正文内容较短，事实信息可能不足");
        if (!StringUtils.hasText(news.getSourceUrl()) || !news.getSourceUrl().startsWith("http")) doubts.add("原文链接格式存疑");
        if (news.getSourceUrl() != null && news.getSourceUrl().contains("#demo-news-")) {
            doubts.add("原文地址为演示定位链接，发布前建议核对权威来源");
        }
        boolean consistency = StringUtils.hasText(news.getSummary()) && safe(news.getContent()).length() >= 60;
        String risk = matches.stream().anyMatch(w -> "high".equals(w.getLevel())) ? "high"
                : (!matches.isEmpty() || !consistency || doubts.size() >= 3 ? "medium" : "low");
        if (matches.stream().anyMatch(w -> "high".equals(w.getLevel()))) risk = "high";
        String suggestion = "high".equals(risk) ? "reject" : "medium".equals(risk) ? "manual_review" : "pass";

        AiReviewAssistResponse vo = new AiReviewAssistResponse();
        vo.setRiskLevel(risk);
        vo.setSensitiveWords(matches.stream().map(SensitiveWord::getWord).toList());
        vo.setConsistency(consistency ? "标题、摘要与正文主题基本一致，仍建议人工核对数据口径。" : "摘要与正文的对应关系不完整，需要人工复核。");
        vo.setDoubts(doubts.isEmpty() ? List.of("未发现明显结构性风险，请人工核对原文") : doubts);
        vo.setSuggestion(suggestion);
        vo.setSuggestedComment("high".equals(risk)
                ? "存在较高风险，请核实并修改相关内容后重新提交。"
                : "medium".equals(risk)
                ? "建议补充权威来源与关键数据口径，人工复核后决定是否通过。"
                : "内容结构完整，未发现明显风险；请人工核对原文后按流程处理。");
        return vo;
    }

    private AiEventReportResponse localEventReport(Event event, List<EventTimelineVO> timeline,
                                                    List<EventParticipant> participants, List<News> newsList, Long userId) {
        AiEventReportResponse vo = new AiEventReportResponse();
        vo.setEventId(event.getId());
        vo.setEventName(event.getEventName());
        vo.setBackground(safe(event.getDescription()));
        vo.setProgress(StringUtils.hasText(event.getLatestProgress()) ? event.getLatestProgress()
                : timeline.stream().map(EventTimelineVO::getTitle).collect(Collectors.joining("；")));
        if (!StringUtils.hasText(vo.getProgress())) vo.setProgress("跟踪中，暂无最新结构化节点。");
        vo.setPositions(participants.isEmpty() ? "暂无结构化主体立场数据，建议结合关联新闻人工补充。"
                : participants.stream().map(p -> p.getParticipantName() + "（" + safe(p.getRoleDesc()) + "）："
                + safe(p.getStance())).collect(Collectors.joining("；")));
        vo.setImpact(newsList.isEmpty() ? "暂无可引用的已发布新闻，需继续跟踪。"
                : "已发布报道主要涉及：" + newsList.stream().limit(4).map(News::getTitle).collect(Collectors.joining("；")) + "。");
        vo.setTrend("事件目前处于“" + ("tracking".equals(event.getStatus()) ? "追踪中" : "已归档")
                + "”状态。后续应持续关注权威信源更新、关联主体表态及关键数据变化。");
        vo.setCitations(newsList.stream().limit(6).map(this::toCitation).toList());
        vo.setMarkdown(buildReportMarkdown(vo));
        return vo;
    }

    private String buildEventContext(Event event, List<EventTimelineVO> timeline,
                                     List<EventParticipant> participants, List<News> newsList) {
        StringBuilder sb = new StringBuilder();
        sb.append("事件：").append(event.getEventName()).append("\n");
        sb.append("类型：").append(safe(event.getEventType())).append("；地区：").append(safe(event.getRegion())).append("\n");
        sb.append("背景：").append(safe(event.getDescription())).append("\n");
        sb.append("最新进展：").append(safe(event.getLatestProgress())).append("\n");
        sb.append("时间线：\n");
        for (EventTimelineVO node : timeline) {
            sb.append("- ").append(formatTime(node.getEventTime())).append(" ").append(node.getTitle()).append("：")
                    .append(safe(node.getDescription())).append("\n");
        }
        sb.append("关联主体：\n");
        for (EventParticipant p : participants) {
            sb.append("- ").append(p.getParticipantName()).append("（").append(safe(p.getRoleDesc())).append("）：")
                    .append(safe(p.getStance())).append("\n");
        }
        sb.append("已发布新闻：\n");
        for (News news : newsList) {
            sb.append("- ").append(news.getTitle()).append("：").append(safe(news.getSummary())).append("\n");
        }
        return limit(sb.toString(), 10000);
    }

    private static String buildReportMarkdown(AiEventReportResponse report) {
        StringBuilder sb = new StringBuilder();
        sb.append("# ").append(report.getEventName()).append("研判报告\n\n");
        sb.append("> AI 生成，请人工核实。本报告仅依据系统内已发布新闻、事件时间线与关联主体整理。\n\n");
        sb.append("## 一、事件背景\n").append(safe(report.getBackground())).append("\n\n");
        sb.append("## 二、最新进展\n").append(safe(report.getProgress())).append("\n\n");
        sb.append("## 三、各方立场\n").append(safe(report.getPositions())).append("\n\n");
        sb.append("## 四、影响研判\n").append(safe(report.getImpact())).append("\n\n");
        sb.append("## 五、趋势观察\n").append(safe(report.getTrend())).append("\n\n");
        sb.append("## 引用新闻\n");
        List<AiChatResponse.Citation> citations = report.getCitations() == null ? List.of() : report.getCitations();
        for (int i = 0; i < citations.size(); i++) {
            AiChatResponse.Citation citation = citations.get(i);
            sb.append(i + 1).append(". [").append(citation.getTitle()).append("](/news/")
                    .append(citation.getId()).append(")\n");
        }
        return sb.toString();
    }

    private List<News> retrieveRelevantNews(String question, List<News> allPublished) {
        String normalized = question.replaceAll("[^\\p{IsHan}a-zA-Z0-9]", "");
        LinkedHashSet<String> terms = new LinkedHashSet<>();
        for (int len = 6; len >= 2; len--) {
            for (int i = 0; i + len <= normalized.length(); i++) {
                String term = normalized.substring(i, i + len);
                if (!STOP_WORDS.contains(term)) terms.add(term);
            }
        }
        if (terms.isEmpty()) return List.of();
        Map<Long, String> docs = allPublished.stream().collect(Collectors.toMap(News::getId,
                news -> (safe(news.getTitle()) + " " + safe(news.getSummary()) + " " + safe(news.getContent())).toLowerCase()));
        Map<String, Integer> df = new HashMap<>();
        for (String term : terms) {
            int count = 0;
            for (String doc : docs.values()) if (doc.contains(term.toLowerCase())) count++;
            df.put(term, count);
        }
        Map<Long, Integer> scores = new HashMap<>();
        for (News news : allPublished) {
            String doc = docs.get(news.getId());
            int score = 0;
            for (String term : terms) {
                int frequency = df.getOrDefault(term, 0);
                if (frequency > 0 && frequency <= 18 && doc.contains(term.toLowerCase())) {
                    score += term.length() * term.length();
                }
            }
            if (score > 0) scores.put(news.getId(), score);
        }
        return allPublished.stream()
                .filter(news -> scores.getOrDefault(news.getId(), 0) > 0)
                .sorted(Comparator.<News>comparingInt(news -> scores.getOrDefault(news.getId(), 0)).reversed()
                        .thenComparing(news -> news.getViewCount() == null ? 0 : news.getViewCount(), Comparator.reverseOrder()))
                .limit(5)
                .toList();
    }

    private List<News> selectDiverseFallback(List<News> allPublished, int limit) {
        List<News> result = new ArrayList<>();
        Set<Long> categories = new HashSet<>();
        for (News news : allPublished) {
            if (categories.add(news.getCategoryId()) || result.size() < limit / 2) result.add(news);
            if (result.size() >= limit) break;
        }
        for (News news : allPublished) {
            if (result.size() >= limit) break;
            if (result.stream().noneMatch(n -> Objects.equals(n.getId(), news.getId()))) result.add(news);
        }
        return result;
    }

    private List<AiChatResponse.ChartItem> buildChart(String question, List<News> allPublished, boolean heatIntent) {
        if (!heatIntent) return List.of();
        return allPublished.stream().limit(5).map(news -> new AiChatResponse.ChartItem(
                news.getTitle().length() > 14 ? news.getTitle().substring(0, 14) + "…" : news.getTitle(),
                news.getViewCount() == null ? 0L : news.getViewCount().longValue()
        )).toList();
    }

    private String localChatAnswer(String question, List<News> newsList, boolean noRelevant) {
        StringBuilder sb = new StringBuilder();
        if (noRelevant) {
            sb.append("站内已发布新闻中没有检索到与“").append(limit(question, 36))
                    .append("”直接相关的内容，我不会编造回答。以下为近期相近内容，供你继续浏览：\n");
        } else {
            sb.append("基于站内已发布新闻，我检索到 ").append(newsList.size()).append(" 条相关信息：\n");
        }
        for (int i = 0; i < newsList.size(); i++) {
            News news = newsList.get(i);
            sb.append(i + 1).append(". [").append(news.getTitle()).append("]：")
                    .append(limit(safe(news.getSummary()), 96)).append(" [").append(i + 1).append("]\n");
        }
        sb.append("以上内容由系统检索整理，AI 生成，请人工核实。");
        return sb.toString();
    }

    private AiRecommendResponse parseRecommendResponse(String text, List<NewsCategory> categories, List<Tag> tags) {
        try {
            JsonNode root = parseJson(text);
            String categoryName = root.path("categoryName").asText("");
            NewsCategory category = categories.stream().filter(c -> c.getCategoryName().equals(categoryName)).findFirst().orElse(null);
            if (category == null) throw new BizException(400, "模型分类不在候选范围");
            List<AiRecommendResponse.TagRecommendation> recommendations = new ArrayList<>();
            for (JsonNode tagNode : root.path("tags")) {
                String tagName = tagNode.isObject() ? tagNode.path("tagName").asText() : tagNode.asText();
                Tag tag = tags.stream().filter(t -> t.getTagName().equals(tagName)).findFirst().orElse(null);
                if (tag != null && recommendations.stream().noneMatch(r -> r.getTagId().equals(tag.getId()))) {
                    recommendations.add(new AiRecommendResponse.TagRecommendation(tag.getId(), tag.getTagName(),
                            tagNode.isObject() && tagNode.has("reason") ? tagNode.path("reason").asText("主题相关") : "主题相关"));
                }
                if (recommendations.size() >= 5) break;
            }
            if (recommendations.size() < 3) throw new BizException(400, "模型标签数量不足");
            AiRecommendResponse result = new AiRecommendResponse();
            result.setCategoryId(category.getId());
            result.setCategoryName(category.getCategoryName());
            result.setTags(recommendations);
            result.setReason(root.path("reason").asText("内容主题与推荐分类、标签相符。"));
            return result;
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException(400, "推荐结果格式无效");
        }
    }

    private AiReviewAssistResponse parseReviewResponse(String text) {
        try {
            JsonNode root = parseJson(text);
            String risk = root.path("riskLevel").asText("");
            if (!List.of("low", "medium", "high").contains(risk)) throw new BizException(400, "风险等级无效");
            AiReviewAssistResponse vo = new AiReviewAssistResponse();
            vo.setRiskLevel(risk);
            vo.setSensitiveWords(toStringList(root.path("sensitiveWords")));
            vo.setConsistency(root.path("consistency").asText("需人工核对").trim());
            vo.setDoubts(toStringList(root.path("doubts")));
            vo.setSuggestion(root.path("suggestion").asText("manual_review").trim());
            vo.setSuggestedComment(root.path("suggestedComment").asText("请人工复核后处理。").trim());
            if (vo.getDoubts().isEmpty()) vo.setDoubts(List.of("请人工核对原文与数据口径"));
            return vo;
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException(400, "审核建议格式无效");
        }
    }

    private String parseReportResponse(String text) {
        try {
            JsonNode root = parseJson(text);
            for (String field : List.of("background", "progress", "positions", "impact", "trend")) {
                if (!root.hasNonNull(field) || !StringUtils.hasText(root.path(field).asText())) {
                    throw new BizException(400, "报告字段缺失：" + field);
                }
            }
            return objectMapper.writeValueAsString(root);
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException(400, "报告格式无效");
        }
    }

    private JsonNode parseJson(String text) throws Exception {
        String clean = text == null ? "" : text.trim();
        if (clean.startsWith("```")) {
            int first = clean.indexOf('\n');
            int last = clean.lastIndexOf("```");
            if (first >= 0 && last > first) clean = clean.substring(first + 1, last).trim();
        }
        return objectMapper.readTree(clean);
    }

    private List<String> toStringList(JsonNode node) {
        if (node == null || !node.isArray()) return new ArrayList<>();
        List<String> result = new ArrayList<>();
        for (JsonNode item : node) if (StringUtils.hasText(item.asText())) result.add(item.asText());
        return result;
    }

    private AiChatResponse.Citation toCitation(News news) {
        String sourceName = null;
        if (news.getSourceId() != null) {
            NewsSource source = newsSourceMapper.selectById(news.getSourceId());
            if (source != null) sourceName = source.getSourceName();
        }
        return new AiChatResponse.Citation(news.getId(), news.getTitle(), news.getSummary(), news.getCoverImage(),
                sourceName, formatTime(news.getPublishTime()));
    }

    private List<String> parseLines(String text) {
        if (!StringUtils.hasText(text)) return new ArrayList<>();
        return Arrays.stream(text.split("\\r?\\n+"))
                .map(line -> line.replaceFirst("^\\s*([0-9]+[.、)]|[-*•])\\s*", "").trim())
                .filter(line -> line.length() >= 4)
                .limit(5)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    private List<String> sentences(String text) {
        if (!StringUtils.hasText(text)) return List.of();
        List<String> result = new ArrayList<>();
        Matcher matcher = SENTENCE_SPLIT.matcher(text.replace("\\r", ""));
        int start = 0;
        while (matcher.find()) {
            String part = text.substring(start, matcher.start()).replaceAll("\\s+", " ").trim();
            if (part.length() >= 8) result.add(part);
            start = matcher.end();
            if (result.size() >= 8) break;
        }
        if (result.isEmpty()) {
            String clean = text.replaceAll("\\s+", " ").trim();
            if (!clean.isEmpty()) result.add(clean);
        }
        return result;
    }

    private int occurrences(String text, String word) {
        if (!StringUtils.hasText(word)) return 0;
        int count = 0;
        int index = 0;
        while ((index = text.indexOf(word, index)) >= 0) {
            count++;
            index += Math.max(1, word.length());
        }
        return count;
    }

    private String buildSourceText(String title, String summary, String content) {
        return safe(title) + "\n" + safe(summary) + "\n" + safe(content);
    }

    private String formatTime(LocalDateTime time) {
        return time == null ? "-" : time.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
    }

    private int estimateTokens(String text) {
        return text == null ? 0 : Math.max(1, (int) Math.ceil(text.length() / 2.0));
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    private String limit(String value, int max) {
        if (value == null) return "";
        return value.length() <= max ? value : value.substring(0, max);
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "[]";
        }
    }

    private Generated localGenerated(String text, String ignoredError) {
        return new Generated(text, "LOCAL_FALLBACK", "local-v1");
    }

    private record Generated(String text, String mode, String model) {
    }

    private record ModelAttempt(boolean attempted, boolean success, String text, String error,
                                long durationMs, int promptTokens, int completionTokens) {
        static ModelAttempt notAttempted() {
            return new ModelAttempt(false, false, null, null, 0, 0, 0);
        }
    }
}
