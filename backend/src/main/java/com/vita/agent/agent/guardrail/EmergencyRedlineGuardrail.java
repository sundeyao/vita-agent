package com.vita.agent.agent.guardrail;

import com.vita.agent.agent.spi.InputGuardrail;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.Optional;
import java.util.regex.Pattern;

@Component
@Order(0)
public class EmergencyRedlineGuardrail implements InputGuardrail {
    private static final Pattern URGENT = Pattern.compile("胸痛|胸口疼|胸口痛|呼吸困难|喘不上气|吐血|呕血");
    private static final Pattern CLINICAL = Pattern.compile("处方药|开.{0,5}药|开处方|确诊|诊断.{0,4}病");

    @Override
    public Optional<String> check(String message) {
        String text = Normalizer.normalize(message, Normalizer.Form.NFKC)
                .replaceAll("[\\p{Z}\\p{C}\\p{P}\\s]", "");
        if (URGENT.matcher(text).find()) {
            return Optional.of("如果你正在经历上述紧急症状，请立即联系当地急救服务并寻求线下急诊帮助。"
                    + "这里无法提供诊断或开具处方，请勿等待在线回复。");
        }
        if (CLINICAL.matcher(text).find()) {
            return Optional.of("我只能提供日常健康管理与体检指标解读，无法确诊、开药或推荐处方药。请到线下医疗机构咨询医生。");
        }
        return Optional.empty();
    }
}
