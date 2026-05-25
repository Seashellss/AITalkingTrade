package com.aidata.parser;

import com.aidata.util.ClaudeJsonlUtil;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class ClaudeJsonlUploadPreprocessor implements ConversationUploadPreprocessor {

    @Override
    public int getOrder() {
        return 100;
    }

    @Override
    public boolean supports(ConversationUploadContext context) {
        return ClaudeJsonlUtil.looksLikeClaudeJsonl(context.content());
    }

    @Override
    public String preprocess(ConversationUploadContext context) {
        String transcript = ClaudeJsonlUtil.toCanonicalTranscript(context.content());
        return StringUtils.hasText(transcript)
                ? transcript
                : ConversationTextUtil.normalize(context.content());
    }
}
