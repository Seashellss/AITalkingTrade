package com.aidata.util;

import com.aidata.entity.Conversation;
import com.aidata.entity.ConversationRound;
import com.aidata.entity.ValuationResult;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class JsonlExportUtilTest {

    @Test
    void shouldEmitMessagesAndDesensitizeContent() {
        Conversation conversation = baseConversation();
        conversation.setTitle("git rebase 教程");

        ConversationRound r1 = new ConversationRound();
        r1.setRoundNo(1);
        r1.setRole("user");
        r1.setContent("我的手机号是 13800001234，git push 失败了怎么办");
        r1.setCreatedAt(LocalDateTime.of(2026, 5, 22, 10, 0, 0));

        ConversationRound r2 = new ConversationRound();
        r2.setRoundNo(2);
        r2.setRole("assistant");
        r2.setContent("可以先 git rebase 看一下分支");
        r2.setCreatedAt(LocalDateTime.of(2026, 5, 22, 10, 0, 1));

        ValuationResult valuation = new ValuationResult();
        valuation.setTotalScore(82);

        String line = JsonlExportUtil.buildLine(conversation, List.of(r1, r2), valuation, true);
        JSONObject record = JSON.parseObject(line);

        assertThat(record.getString("conversation_id")).isEqualTo("conversation_42");

        JSONArray messages = record.getJSONArray("messages");
        assertThat(messages).hasSize(2);
        assertThat(messages.getJSONObject(0).getString("role")).isEqualTo("user");
        assertThat(messages.getJSONObject(0).getString("content"))
                .contains("138****1234")
                .doesNotContain("13800001234");
        assertThat(messages.getJSONObject(0).getString("timestamp")).endsWith("Z");
        assertThat(messages.getJSONObject(1).getString("role")).isEqualTo("assistant");

        JSONObject metadata = record.getJSONObject("metadata");
        assertThat(metadata.getString("language")).isEqualTo("zh");
        assertThat(metadata.getString("domain")).isEqualTo("git");
        assertThat(metadata.getDoubleValue("quality_score")).isEqualTo(0.82);
        assertThat(metadata.getBooleanValue("authorized_for_sale")).isTrue();
    }

    @Test
    void shouldFallBackToDesensitizedContentWhenNoRounds() {
        Conversation conversation = baseConversation();
        conversation.setDesensitizedContent("仅一段文本，没有 rounds");

        String line = JsonlExportUtil.buildLine(conversation, List.of(), null, false);
        JSONObject record = JSON.parseObject(line);

        JSONArray messages = record.getJSONArray("messages");
        assertThat(messages).hasSize(1);
        assertThat(messages.getJSONObject(0).getString("role")).isEqualTo("user");
        assertThat(messages.getJSONObject(0).getString("content")).isEqualTo("仅一段文本，没有 rounds");

        JSONObject metadata = record.getJSONObject("metadata");
        assertThat(metadata.getDoubleValue("quality_score")).isEqualTo(0.0);
        assertThat(metadata.getBooleanValue("authorized_for_sale")).isFalse();
    }

    @Test
    void shouldNormalizeUnknownRoleToUser() {
        Conversation conversation = baseConversation();

        ConversationRound unknownRole = new ConversationRound();
        unknownRole.setRoundNo(1);
        unknownRole.setRole("moderator");
        unknownRole.setContent("hello world");
        unknownRole.setCreatedAt(LocalDateTime.now());

        JSONObject record = JSON.parseObject(
                JsonlExportUtil.buildLine(conversation, List.of(unknownRole), null, false)
        );
        assertThat(record.getJSONArray("messages").getJSONObject(0).getString("role")).isEqualTo("user");
    }

    @Test
    void shouldInferEnglishLanguageAndGeneralDomain() {
        Conversation conversation = baseConversation();
        conversation.setTitle("Cooking tips");

        ConversationRound round = new ConversationRound();
        round.setRoundNo(1);
        round.setRole("user");
        round.setContent("How do I bake a sourdough loaf without a Dutch oven");
        round.setCreatedAt(LocalDateTime.now());

        JSONObject metadata = JSON.parseObject(
                JsonlExportUtil.buildLine(conversation, List.of(round), null, false)
        ).getJSONObject("metadata");
        assertThat(metadata.getString("language")).isEqualTo("en");
        assertThat(metadata.getString("domain")).isEqualTo("general");
    }

    private Conversation baseConversation() {
        Conversation conversation = new Conversation();
        conversation.setId(42L);
        conversation.setUserId(1L);
        conversation.setCreatedAt(LocalDateTime.of(2026, 5, 22, 9, 0, 0));
        return conversation;
    }
}
