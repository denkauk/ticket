package bi.lv.pv.model.ticketType;

import lombok.Getter;

@Getter
public enum APITicketType {
    STANDARD(1L),
    SUBSCRIPTION(2L),
    ATD(3L),
    PAPER(4L);

    private final Long value;

    APITicketType(Long value) {
        this.value = value;
    }
}
