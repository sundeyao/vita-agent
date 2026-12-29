package com.vita.agent.domain;

import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDate;

@TableName("health_exam_record")
public record HealthExamRecord(Long id, Long userId, LocalDate examDate, String indicatorName,
                               BigDecimal indicatorValue, String unit, String referenceRange, String status) {}
