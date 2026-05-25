package com.aidata.parser;

import com.aidata.enums.UploadType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FileConversationUploadPreprocessorTest {

    private final FileConversationUploadPreprocessor preprocessor = new FileConversationUploadPreprocessor();

    @Test
    void shouldNormalizeStructuredConversationFileToCanonicalTranscript() {
        String content = """
                {"conversation_id":"conversation_001","messages":[{"role":"user","content":"你好"},{"role":"assistant","content":"你好，我可以帮你做什么？"}],"metadata":{"language":"zh"}}
                """;

        String normalized = preprocessor.preprocess(
                new ConversationUploadContext("ChatGPT", UploadType.FILE, content)
        );

        assertEquals(
                "user:\n你好\n\nassistant:\n你好，我可以帮你做什么？",
                normalized
        );
    }
}
