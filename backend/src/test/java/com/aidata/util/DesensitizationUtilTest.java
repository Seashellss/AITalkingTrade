package com.aidata.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DesensitizationUtilTest {

    @Test
    void shouldMaskMiddleDigitsOfMobilePhone() {
        assertThat(DesensitizationUtil.desensitize("联系电话 13800001234 谢谢"))
                .isEqualTo("联系电话 138****1234 谢谢");
    }

    @Test
    void shouldMaskEmailLocalPart() {
        assertThat(DesensitizationUtil.desensitize("邮箱 demarco_estgbe@mail.com"))
                .isEqualTo("邮箱 de***@mail.com");
    }

    @Test
    void shouldMaskIdCardMiddleSection() {
        assertThat(DesensitizationUtil.desensitize("身份证号 110105200005010012"))
                .isEqualTo("身份证号 1101**********0012");
    }

    @Test
    void shouldMaskBankCardMiddleSection() {
        assertThat(DesensitizationUtil.desensitize("银行卡 6225882000010012"))
                .isEqualTo("银行卡 6225 **** **** 0012");
    }

    @Test
    void shouldReturnInputWhenNullOrEmpty() {
        assertThat(DesensitizationUtil.desensitize(null)).isNull();
        assertThat(DesensitizationUtil.desensitize("")).isEmpty();
    }

    @Test
    void shouldMaskChineseName() {
        assertThat(DesensitizationUtil.desensitizeName("张三")).isEqualTo("张*");
        assertThat(DesensitizationUtil.desensitizeName("欧阳锋")).isEqualTo("欧**");
        assertThat(DesensitizationUtil.desensitizeName("A")).isEqualTo("*");
        assertThat(DesensitizationUtil.desensitizeName(null)).isNull();
        assertThat(DesensitizationUtil.desensitizeName("")).isEmpty();
    }
}
