package com.aidata.service;

import com.aidata.dto.ValuationConfirmDTO;
import com.aidata.vo.ValuationResultVO;

public interface ValuationService {

    ValuationResultVO createValuation(Long userId, Long conversationId);

    ValuationResultVO getValuationResult(Long conversationId);

    void confirmValuation(Long userId, ValuationConfirmDTO dto);
}
