package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.common.BizException;
import com.pengsisi.newseventbackend.entity.EventParticipant;
import com.pengsisi.newseventbackend.mapper.EventMapper;
import com.pengsisi.newseventbackend.mapper.EventParticipantMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class EventParticipantService {
    private final EventParticipantMapper participantMapper;
    private final EventMapper eventMapper;

    public List<EventParticipant> listByEvent(Long eventId) {
        return participantMapper.selectList(
                new LambdaQueryWrapper<EventParticipant>()
                        .eq(EventParticipant::getEventId, eventId)
                        .orderByAsc(EventParticipant::getSortOrder)
                        .orderByAsc(EventParticipant::getId)
        );
    }

    public EventParticipant save(EventParticipant participant) {
        if (participant.getEventId() == null || eventMapper.selectById(participant.getEventId()) == null) {
            throw new BizException(400, "事件不存在");
        }
        if (participant.getId() == null) participantMapper.insert(participant);
        else participantMapper.updateById(participant);
        return participant;
    }

    public void delete(Long id) {
        participantMapper.deleteById(id);
    }
}
