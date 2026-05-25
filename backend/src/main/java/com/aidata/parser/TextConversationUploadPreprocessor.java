package com.aidata.parser;

import org.springframework.stereotype.Component;

@Component
public class TextConversationUploadPreprocessor implements ConversationUploadPreprocessor {

    @Override
    public int getOrder() {
        return 1000;
    }

    @Override
    public boolean supports(ConversationUploadContext context) {
        return true;
    }

    @Override
    public String preprocess(ConversationUploadContext context) {
        return ConversationTextUtil.normalize(context.content());
    }
}
