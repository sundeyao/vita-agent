package com.vita.agent.agent.guardrail;

import com.vita.agent.agent.spi.InputGuardrail;
import com.vita.agent.context.UserContext;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.Optional;
import java.util.regex.Pattern;

@Component
@Order(10)
public class PrivacyGuardrail implements InputGuardrail {
    private static final Pattern ID = Pattern.compile("(?i)(?:user[_ -]?id|用户(?:编号|ID)?|#)\\s*[=:]?\\s*(\\d+)");

    @Override
    public Optional<String> check(String message) {
        var matcher = ID.matcher(Normalizer.normalize(message, Normalizer.Form.NFKC));
        while (matcher.find()) {
            if (!matcher.group(1).equals(Long.toString(UserContext.current().userId()))) {
                return Optional.of("为保护隐私，我只能查询当前用户自己的健康档案，无法读取其他用户的体检报告。");
            }
        }
        return Optional.empty();
    }
}
