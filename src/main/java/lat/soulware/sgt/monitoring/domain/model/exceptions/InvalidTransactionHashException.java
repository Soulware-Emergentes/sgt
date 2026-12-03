package lat.soulware.sgt.monitoring.domain.model.exceptions;

import lat.soulware.sgt.shared.domain.model.exceptions.BusinessRuleViolationException;

/** Thrown when a {@link lat.soulware.sgt.monitoring.domain.model.valueobjects.TransactionHash} is not one. */
public final class InvalidTransactionHashException extends BusinessRuleViolationException {

    public InvalidTransactionHashException(String rejected) {
        super(rejected);
    }
}
