package bi.lv.pv.service;

import bi.lv.pv.model.rest.JsonViewsPublic;
import bi.lv.pv.model.ticket.RefundTicketInfo;
import bi.lv.pv.model.ticket.ViviType;
import bi.lv.pv.model.ticketType.TicketSpecialType;
import bi.lv.pv.model.ticketType.TicketSubType;
import bi.lv.pv.repository.RefundTicketInfoRepository;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

@Service
public class RefundTicketInfoService extends BaseService<RefundTicketInfo, RefundTicketInfoRepository> {

    private static final Logger LOGGER = LoggerFactory.getLogger(RefundTicketInfoService.class);

    @Autowired
    private TripService tripService;

    @Autowired
    private TicketService ticketService;

    @Autowired
    private RSService rsService;

    public RefundTicketInfoService() {
        super(RefundTicketInfo.class, null);
    }

    @Transactional
    public String cancelTrip(Long tripId, List<JsonViewsPublic.TripCancellationRequest.RefundTicketEntry> refundTickets) throws Exception {
        if (tripId == null) {
            throw new Exception("Wrong param tripId");
        }

        if (refundTickets == null || refundTickets.isEmpty()) {
            throw new Exception("Wrong param refundTickets");
        }

        var trip = tripService.get(tripId);
        if (trip == null) {
            throw new Exception("Trip with ID=" + tripId + " not found");
        }

        var currentDateTime = LocalDateTime.now(ZoneId.of("Europe/Riga"));
        var processedTicketIds = new HashSet<Long>();
        for (var refundTicket : refundTickets) {
            if (refundTicket == null) {
                throw new Exception("Wrong param refundTicket");
            }
            if (refundTicket.getRefundAmount() == null) {
                throw new Exception("Wrong param refundAmount");
            }

            var requestedTicketRefId = refundTicket.getTicketRefId();
            if (StringUtils.isBlank(requestedTicketRefId)) {
                throw new Exception("Wrong param ticket_ref_id");
            }

            var targetTicket = ticketService.getByTripIdAndTicketRefId(tripId, requestedTicketRefId).orElse(null);
            if (targetTicket == null) {
                throw new Exception("Ticket with ticket_ref_id=" + requestedTicketRefId + " not found");
            }

            var ticketsToCancel = List.of(targetTicket);
            for (var tripTicket : ticketsToCancel) {
                var ticketId = tripTicket.getId();
                if (ticketId != null && !processedTicketIds.add(ticketId)) {
                    continue;
                }
                if (tripTicket.getIsCancelled() == null || !tripTicket.getIsCancelled()) {
                    tripTicket.setIsCancelled(true);
                    tripTicket.setCancelledDateTime(currentDateTime);
                    ticketService.save(tripTicket);
                }

                var refundTicketInfo = new RefundTicketInfo();
                refundTicketInfo.setTicketRefId(tripTicket.getTicketRefId());
                refundTicketInfo.setName(tripTicket.getName());
                refundTicketInfo.setTicketTypeId(tripTicket.getTicketType() != null ? tripTicket.getTicketType().getId() : null);
                refundTicketInfo.setPrice(refundTicket.getRefundAmount());
                refundTicketInfo.setCode(tripTicket.getCode());
                refundTicketInfo.setRefundTime(currentDateTime);
                save(refundTicketInfo);
            }

            for (var tripTicket : ticketsToCancel) {
                if (tripTicket.getTicketType().getType() == TicketSubType.Special
                        && tripTicket.getTicketType().getSpecialType() == TicketSpecialType.Riga
                        && tripTicket.getType() == ViviType.RS) {
                    LOGGER.debug("Deleting ticket with ID={} from RS", tripTicket.getId());
                    var answer = rsService.deleteUsersTickets(tripTicket.getCode());
                    LOGGER.debug(answer.toString());
                }
            }
        }

        return "Trip with ID=" + tripId + " has been cancelled";
    }

}
