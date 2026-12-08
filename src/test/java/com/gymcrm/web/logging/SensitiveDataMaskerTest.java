package com.gymcrm.web.logging;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SensitiveDataMaskerTest {

    @Test
    void mask_hidesPasswordFieldsInJson() {
        String json = "{\"username\":\"u\",\"password\":\"abc\",\"oldPassword\" : \"x\",\"newPassword\":\"y\"}";

        assertEquals("{\"username\":\"u\",\"password\":\"***\",\"oldPassword\" : \"***\",\"newPassword\":\"***\"}",
                SensitiveDataMasker.mask(json));
    }

    @Test
    void mask_handlesEscapedQuotesInsideTheValue() {
        assertEquals("{\"password\":\"***\"}", SensitiveDataMasker.mask("{\"password\":\"a\\\"b\"}"));
    }

    @Test
    void mask_hidesPasswordsInQueryStrings() {
        assertEquals("username=Juan&password=***&x=1",
                SensitiveDataMasker.mask("username=Juan&password=secret&x=1"));
        assertEquals("oldPassword=***&newPassword=***",
                SensitiveDataMasker.mask("oldPassword=a&newPassword=b"));
    }

    @Test
    void mask_isCaseInsensitive() {
        assertEquals("PASSWORD=***", SensitiveDataMasker.mask("PASSWORD=abc"));
    }

    @Test
    void mask_leavesOtherTextUntouched() {
        assertEquals("hello", SensitiveDataMasker.mask("hello"));
        assertEquals("", SensitiveDataMasker.mask(""));
        assertNull(SensitiveDataMasker.mask(null));
    }
}