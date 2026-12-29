package com.megagym.member;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.megagym.common.exception.BusinessRuleException;

class PhotoNoticeTest {

    @ParameterizedTest
    @CsvSource({ ",Calle 1,a@b.com", "Dueño,,a@b.com", "Dueño,Calle 1,' '" })
    void sinLosDatosDelResponsableNoHayAviso(String owner, String address, String contact) {
        PhotoNotice notice = new PhotoNotice(null, new PrivacyProperties(owner, address, contact));

        assertThatThrownBy(notice::text).isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("PRIVACY_OWNER_NAME");
    }
}
