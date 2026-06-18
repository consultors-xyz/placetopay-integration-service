package ec.placetopay.integration.domain.gateway;

import ec.placetopay.integration.domain.model.vo.PaymentSessionParams;
import ec.placetopay.integration.domain.model.vo.PaymentSessionResult;
import ec.placetopay.integration.domain.model.vo.PaymentSessionQueryResult;

public interface PaymentGateway {
    PaymentSessionResult createSession(PaymentSessionParams params);
    PaymentSessionQueryResult querySession(Integer requestId);
}
