package com.vita.agent.domain;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.vita.agent.context.UserContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class HealthStateService {
    public record Snapshot(UserHealthProfile profile, List<HealthExamRecord> exams, int todayCalories,
                           BigDecimal todaySaltG, List<Object> pendingApprovals) {}

    private final UserHealthProfileMapper profiles;
    private final HealthExamRecordMapper exams;
    private final DietCheckinLogMapper meals;

    public HealthStateService(UserHealthProfileMapper profiles, HealthExamRecordMapper exams,
                              DietCheckinLogMapper meals) {
        this.profiles = profiles;
        this.exams = exams;
        this.meals = meals;
    }

    @Transactional(readOnly = true)
    public Snapshot currentSnapshot() {
        long id = UserContext.current().userId();
        var profile = profiles.selectById(id);
        var records = exams.selectList(Wrappers.<HealthExamRecord>query()
                .eq("user_id", id).orderByDesc("exam_date").orderByAsc("id"));
        var today = meals.selectList(Wrappers.<DietCheckinLog>query()
                .eq("user_id", id).apply("checkin_date = CURRENT_DATE"));
        return new Snapshot(profile, records, today.stream().mapToInt(DietCheckinLog::calories).sum(),
                today.stream().map(DietCheckinLog::saltG).reduce(BigDecimal.ZERO, BigDecimal::add), List.of());
    }
}
