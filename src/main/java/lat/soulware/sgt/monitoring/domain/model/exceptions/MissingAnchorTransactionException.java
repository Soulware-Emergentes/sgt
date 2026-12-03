package lat.soulware.sgt.monitoring.domain.model.exceptions;

import lat.soulware.sgt.shared.domain.model.exceptions.BusinessRuleViolationException;

/** Thrown when an anchor batch is sent without the transaction anchoring it. */
public final class MissingAnchorTransactionException extends BusinessRuleViolationException {

    public MissingAnchorTransactionException() {
        super();
    }
}
