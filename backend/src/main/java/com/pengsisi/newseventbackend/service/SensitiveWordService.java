package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.common.BizException;
import com.pengsisi.newseventbackend.entity.SensitiveWord;
import com.pengsisi.newseventbackend.mapper.SensitiveWordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SensitiveWordService {

    private final SensitiveWordMapper sensitiveWordMapper;

    public List<SensitiveWord> listActive() {
        return sensitiveWordMapper.selectList(
                new LambdaQueryWrapper<SensitiveWord>()
                        .eq(SensitiveWord::getStatus, 1)
                        .orderByDesc(SensitiveWord::getLevel)
                        .orderByAsc(SensitiveWord::getId)
        );
    }

    public List<SensitiveWord> listAll() {
        return sensitiveWordMapper.selectList(
                new LambdaQueryWrapper<SensitiveWord>().orderByDesc(SensitiveWord::getId)
        );
    }

    public List<SensitiveWord> match(String text) {
        if (!StringUtils.hasText(text)) {
            return List.of();
        }
        String content = text.toLowerCase();
        return listActive().stream()
                .filter(word -> StringUtils.hasText(word.getWord())
                        && content.contains(word.getWord().toLowerCase()))
                .toList();
    }

    public void checkText(String text) {
        List<SensitiveWord> matched = match(text);
        if (!matched.isEmpty()) {
            String words = matched.stream().map(SensitiveWord::getWord).distinct().reduce((a, b) -> a + "、" + b).orElse("");
            throw new BizException(400, "内容包含敏感词：" + words + "，请修改后再提交");
        }
    }

    public SensitiveWord save(SensitiveWord word) {
        if (!StringUtils.hasText(word.getWord())) {
            throw new BizException(400, "敏感词不能为空");
        }
        word.setWord(word.getWord().trim());
        if (word.getId() == null) {
            sensitiveWordMapper.insert(word);
        } else {
            sensitiveWordMapper.updateById(word);
        }
        return word;
    }

    public void delete(Long id) {
        sensitiveWordMapper.deleteById(id);
    }
}
