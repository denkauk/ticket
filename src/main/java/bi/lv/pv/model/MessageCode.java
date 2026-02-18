package bi.lv.pv.model;

import lombok.Getter;

@Getter
public enum MessageCode {
    OK(0, "OK"),
    TICKET_NOT_FOUND(1, "Ticket not found"),
    TICKET_IS_CANCELLED(2, "Ticket is cancelled"),
    TICKET_NOT_VALID_YET(3, "Ticket is not valid yet"),
    TICKET_NOT_VALID_ANYMORE(4, "Ticket is not valid anymore"),
    ROUTE_NOT_FOUND(5, "Route not found"),
    TICKET_TYPE_NOT_FOUND(6, "Ticket type not found"),
    SERVER_ERROR(100, "%s");

    private final Integer code;
    private final String message;

    MessageCode(Integer code, String message) {
        this.code = code;
        this.message = message;
    }

}
