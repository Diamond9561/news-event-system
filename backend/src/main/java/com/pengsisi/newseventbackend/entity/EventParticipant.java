package com.pengsisi.newseventbackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("event_participant")
public class EventParticipant {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long eventId;
    private String participantType;
    private String participantName;
    private String roleDesc;
    private String stance;
    private String avatar;
    private Integer sortOrder;
    private LocalDateTime createTime;
}
