package com.vita.agent.domain;

import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@TableName("diet_checkin_log")
public record DietCheckinLog(Long id, Long userId, LocalDate checkinDate, String mealType,
                             String foodDesc, Integer calories, BigDecimal saltG, OffsetDateTime createdAt) {}
