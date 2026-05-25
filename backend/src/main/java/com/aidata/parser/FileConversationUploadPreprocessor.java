package com.aidata.parser;

import com.aidata.enums.UploadType;
import com.aidata.util.StructuredConversationDocumentUtil;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class FileConversationUploadPreprocessor implements ConversationUploadPreprocessor {

    @Override
    public int getOrder() {
        return 200;
    }

    @Override
    public boolean supports(ConversationUploadContext context) {
        return UploadType.FILE.equals(context.uploadType());
    }

    @Override
    public String preprocess(ConversationUploadContext context) {
        String transcript = StructuredConversationDocumentUtil.toCanonicalTranscript(
                context.content(),
                context.aiPlatform()
        );
        return StringUtils.hasText(transcript)
                ? transcript
                : ConversationTextUtil.normalize(context.content());
    }
}
