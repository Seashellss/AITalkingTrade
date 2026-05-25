package com.aidata.parser;

public interface ConversationUploadPreprocessor {

    int getOrder();

    boolean supports(ConversationUploadContext context);

    String preprocess(ConversationUploadContext context);
}
