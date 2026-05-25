package com.aidata.parser;

import com.aidata.enums.UploadType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

@Component
public class ConversationUploadPreprocessorRegistry {

    private final List<ConversationUploadPreprocessor> preprocessors;

    @Autowired
    public ConversationUploadPreprocessorRegistry(List<ConversationUploadPreprocessor> preprocessors) {
        this.preprocessors = preprocessors.stream()
                .sorted(Comparator.comparingInt(ConversationUploadPreprocessor::getOrder))
                .toList();
    }

    public String preprocess(String aiPlatform, UploadType uploadType, String content) {
        ConversationUploadContext context = new ConversationUploadContext(aiPlatform, uploadType, content);
        for (ConversationUploadPreprocessor preprocessor : preprocessors) {
            if (preprocessor.supports(context)) {
                return preprocessor.preprocess(context);
            }
        }
        return content;
    }
}
