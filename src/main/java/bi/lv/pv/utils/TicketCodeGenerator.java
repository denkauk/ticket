package bi.lv.pv.utils;

import bi.lv.pv.model.ticket.Ticket;
import bi.lv.pv.model.ticket.ViviType;
import bi.lv.pv.model.ticketType.TicketSpecialType;
import bi.lv.pv.model.ticketType.TicketSubType;
import org.apache.commons.lang3.RandomStringUtils;
import org.hibernate.FlushMode;
import org.hibernate.Session;
import org.hibernate.tuple.ValueGenerator;

import java.time.LocalDate;

public class TicketCodeGenerator implements ValueGenerator<String> {

    private static final String CHARACTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";

    @Override
    public String generateValue(Session session, Object owner) {
        if (owner != null) {
            try {
                var ticket = (Ticket) owner;
                if (conditionRIG(ticket)) {
                    var prefix = "PV-RIG";
                    return generateTicketCode(session, ticket.getStartDateTime().toLocalDate(), prefix);
                } else if (conditionBVB(ticket)) {
                    var prefix = "PV-BVB";
                    return generateTicketCode(session, ticket.getStartDateTime().toLocalDate(), prefix);
                } else if (conditionLB(ticket)) {
                    var prefix = "PV-ELB";
                    return generateTicketCode(session, ticket.getStartDateTime().toLocalDate(), prefix);
                }
                return ticket.getCode();
            } catch (ClassCastException e) {
                throw new RuntimeException("Unexpected object type: " + owner.getClass(), e);
            }
        }
        return null;
    }

    private String generateTicketCode(Session session, LocalDate startDate, String prefix) {
        var date = Formats.formatTicketCode(startDate);
        String randomCharSet;

        do {
            randomCharSet = RandomStringUtils.random(6, 0, CHARACTERS.length() - 1, true, true, CHARACTERS.toCharArray());
        } while (session.createQuery("SELECT COUNT(t) FROM Ticket t WHERE t.code = :code", Long.class)
                .setParameter("code", String.format("%s-%s-%s", prefix, date, randomCharSet))
                .setHibernateFlushMode(FlushMode.COMMIT)
                .uniqueResult() > 0);
        return String.format("%s-%s-%s", prefix, date, randomCharSet);
    }

    private boolean conditionRIG(Ticket ticket) {
        var ticketType_Type = ticket.getTicketType().getType();
        var ticketType_SpecialType = ticket.getTicketType().getSpecialType();
        var ticket_Type = ticket.getType();
        return ticketType_Type == TicketSubType.Special && ticketType_SpecialType == TicketSpecialType.Riga && ticket_Type == ViviType.PV;
    }

    private boolean conditionBVB(Ticket ticket) {
        var ticketType_Type = ticket.getTicketType().getType();
        var ticketType_SpecialType = ticket.getTicketType().getSpecialType();
        var ticket_Type = ticket.getType();
        return (ticketType_Type == TicketSubType.Standard || (ticketType_Type == TicketSubType.Special
                && (ticketType_SpecialType == TicketSpecialType.Jurmala || ticketType_SpecialType == TicketSpecialType.Lietuva)))
                && ticket_Type == ViviType.PV;
    }

    private boolean conditionLB(Ticket ticket) {
        var ticketType_Type = ticket.getTicketType().getType();
        var ticket_Type = ticket.getType();
        return ticketType_Type == TicketSubType.Time && ticket_Type == ViviType.PV;
    }

}
