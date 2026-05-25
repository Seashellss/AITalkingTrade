package com.aidata.parser;

import com.aidata.enums.UploadType;
import org.springframework.stereotype.Component;

@Component
public class OcrConversationUploadPreprocessor implements ConversationUploadPreprocessor {

    @Override
    public int getOrder() {
        return 300;
    }

    @Override
    public boolean supports(ConversationUploadContext context) {
        return UploadType.OCR.equals(context.uploadType());
    }

    @Override
    public String preprocess(ConversationUploadContext context) {
        return ConversationTextUtil.normalizeOcr(context.content());
    }
}
