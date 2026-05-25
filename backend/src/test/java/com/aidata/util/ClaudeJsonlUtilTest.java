package com.aidata.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClaudeJsonlUtilTest {

    @Test
    void shouldConvertClaudeJsonlToCanonicalTranscript() {
        String content = """
                {"type":"permission-mode","permissionMode":"default","sessionId":"session-1"}
                {"type":"user","message":{"role":"user","content":"帮我查一下日志链路"},"timestamp":"2026-05-09T09:41:24.602Z","sessionId":"session-1"}
                {"type":"assistant","message":{"role":"assistant","content":[{"type":"thinking","thinking":"skip this"},{"type":"text","text":"好的，我来帮你查。"}]},"timestamp":"2026-05-09T09:41:41.981Z","sessionId":"session-1"}
                """;

        assertTrue(ClaudeJsonlUtil.looksLikeClaudeJsonl(content));
        assertEquals(
                "user:\n帮我查一下日志链路\n\nassistant:\n好的，我来帮你查。",
                ClaudeJsonlUtil.toCanonicalTranscript(content)
        );
    }
}
