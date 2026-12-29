package com.vita.agent.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@TableName("user_health_profile")
public record UserHealthProfile(@TableId Long userId, String nickname, Integer age, String gender,
                                BigDecimal heightCm, BigDecimal weightKg, String taboos,
                                Integer dailyCalorieTarget, BigDecimal dailySaltLimitG, OffsetDateTime updatedAt) {}
