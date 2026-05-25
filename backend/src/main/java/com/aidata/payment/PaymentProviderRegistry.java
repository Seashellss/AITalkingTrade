package com.aidata.payment;

import com.aidata.config.PaymentProperties;
import com.aidata.exception.BusinessException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class PaymentProviderRegistry {

    private final Map<String, PaymentProvider> byName;
    private final PaymentProperties properties;

    public PaymentProviderRegistry(List<PaymentProvider> providers, PaymentProperties properties) {
        Map<String, PaymentProvider> map = new LinkedHashMap<>();
        for (PaymentProvider provider : providers) {
            map.put(provider.name(), provider);
        }
        this.byName = Map.copyOf(map);
        this.properties = properties;
    }

    public PaymentProvider get(String name) {
        String resolved = StringUtils.hasText(name) ? name : properties.getDefaultProvider();
        PaymentProvider provider = byName.get(resolved);
        if (provider == null) {
            throw new BusinessException("不支持的支付方式: " + resolved);
        }
        return provider;
    }

    public PaymentProvider getDefault() {
        return get(properties.getDefaultProvider());
    }

    public List<String> availableProviders() {
        return List.copyOf(byName.keySet());
    }
}
