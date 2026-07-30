package freight.atexproject.enums;

public enum NotificationType {
    // RFQ events
    RFQ_SUBMITTED,
    RFQ_VALIDATED,
    RFQ_REJECTED,
    RFQ_PUBLISHED,

    // Quotation events
    QUOTATION_RECEIVED,
    QUOTATION_ACCEPTED,
    QUOTATION_REJECTED,
    QUOTATION_WITHDRAWN,

    // Negotiation events
    QUOTATION_COUNTERED,
    // notification
    MESSAGE_RECEIVED
}