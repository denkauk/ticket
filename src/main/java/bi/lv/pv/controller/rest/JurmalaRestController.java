package bi.lv.pv.controller.rest;

import bi.lv.pv.model.ResponseMessageCode;
import bi.lv.pv.model.card.Card;
import bi.lv.pv.model.dto.TicketValidationDTO;
import bi.lv.pv.model.rest.JsonViewsPublic;
import bi.lv.pv.model.ticket.PhysicalTicket;
import bi.lv.pv.model.ticket.SpecialTicket;
import bi.lv.pv.model.ticket.Ticket;
import bi.lv.pv.repository.CardRepository;
import bi.lv.pv.repository.PhysicalTicketRepository;
import bi.lv.pv.repository.PriceMatrixRepository;
import bi.lv.pv.repository.SpecialTicketRepository;
import bi.lv.pv.repository.TicketValidationEventRepository;
import bi.lv.pv.service.*;
import bi.lv.pv.utils.Utils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.crypto.codec.Hex;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Tag(name = "Jurmala", description = "Jūrmalas servisi")
@RestController
@Profile({"localhost", "dev", "client_test", "client_prod"})
public class JurmalaRestController extends BaseRestController {

    private static final Logger LOGGER = LoggerFactory.getLogger(JurmalaRestController.class);

    @Autowired
    private TicketService ticketService;

    @Autowired
    private CardRepository cardRepository;

    @Autowired
    private SpecialTicketRepository specialTicketRepository;

    @Autowired
    private StationService stationService;

    @Autowired
    private PhysicalTicketService physicalTicketService;

    @Autowired
    private PhysicalTicketRepository physicalTicketRepository;

    @Autowired
    private TicketValidationEventRepository ticketValidationEventRepository;

    @Autowired
    private TicketTypeService ticketTypeService;

    @Autowired
    private PriceMatrixRepository priceMatrixRepository;

    @Autowired
    private SpecialDiscountService specialDiscountService;

    //JURMALA - add Jurmalnieku card to whitelist
    @PostMapping(value = "/addWhitelist")
    @Operation(
            summary = "Pievienot jūrmalnieka karti baltajā sarakstā"
    )
    public JsonViewsPublic.Answer addWhitelist(@RequestBody JsonViewsPublic.CardWrapper cards,
                                               HttpServletResponse response) throws IOException {
        try {
            var addedCards = 0;
            var updatedCards = 0;

            for (var card : cards.getCards()) {
                var oldCard = cardRepository.findByCardNumberAndPersCodeHash(card.getCardNo(), card.getPersCodeHash());
                if (oldCard != null) {
                    oldCard.setStatus(card.getStatus());
                    oldCard.setUpdated(LocalDateTime.now(ZoneId.of("Europe/Riga")));
                    cardRepository.save(oldCard);
                    updatedCards++;
                } else {
                    var newCard = new Card();
                    newCard.setCardNumber(card.getCardNo());
                    newCard.setPersCodeHash(card.getPersCodeHash()); //MD5
                    newCard.setLocation(card.getLocation());
                    newCard.setStatus(card.getStatus());
                    newCard.setAdded(LocalDateTime.now(ZoneId.of("Europe/Riga")));
                    newCard.setUpdated(newCard.getAdded());
                    cardRepository.save(newCard);
                    addedCards++;
                }
            }

            return new JsonViewsPublic.Answer("Successfully added " + addedCards + " and updated " + updatedCards + " cards");
        } catch (final Exception e) {
            LOGGER.debug("Error: ", e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(e.getMessage());
            return null;
        }
    }

    //JURMALA - validate if Jurmalnieks can buy ticket and if can how many
    @GetMapping(value = "/validateTicket")
    @Operation(
            summary = "Cik jūrmalnieka kartei ir pieejami braucieni"
    )
    public JsonViewsPublic.ValidateTicketAnswer validateTicket(@RequestParam String cardNo,
                                                               @RequestParam(required = false) String persCode,
                                                               @RequestParam @DateTimeFormat(pattern = "dd.MM.yyyy") LocalDate date,
                                                               HttpServletResponse response) throws IOException {
        try {
            if (StringUtils.isBlank(cardNo)) {
                throw new Exception("Wrong param cardNo");
            }

            if (date == null) {
                throw new Exception("Wrong param date");
            }

            Card card;
            if (StringUtils.isBlank(persCode)) {
                card = cardRepository.findByCardNumber(cardNo);
            } else {
                var md5 = MessageDigest.getInstance("MD5");
                var digest = md5.digest(persCode.getBytes());
                var persCodeHash = new String(Hex.encode(digest));

                card = cardRepository.findByCardNumberAndPersCodeHash(cardNo, persCodeHash);
            }

            if (card == null) {
                return new JsonViewsPublic.ValidateTicketAnswer(false, null, ResponseMessageCode.MESSAGE_CARD_IS_NOT_IN_WHITELIST, null);
            }

            if (card.getStatus() == 1) {
                return new JsonViewsPublic.ValidateTicketAnswer(false, card.getStatus(), ResponseMessageCode.MESSAGE_CARD_BLOCKED, null);
            } else if (card.getStatus() == 2) {
                return new JsonViewsPublic.ValidateTicketAnswer(false, card.getStatus(), ResponseMessageCode.MESSAGE_CARD_SUSPENDED, null);
            }

            if (cardNo.equals("1234567890") && persCode != null && !persCode.trim().isBlank() && persCode.trim().equals("123456-12345")) {
                return new JsonViewsPublic.ValidateTicketAnswer(true, 0, ResponseMessageCode.MESSAGE_CARD_OK, 2); //TODO remove after tests
            }

            var specialTickets = specialTicketRepository.findAllByCardNumberAndDate(card.getCardNumber(), date);

            if (specialTickets.size() > 1) {
                return new JsonViewsPublic.ValidateTicketAnswer(false, card.getStatus(), ResponseMessageCode.MESSAGE_CARD_TOO_MANY_TICKETS, 0);
            }

            return new JsonViewsPublic.ValidateTicketAnswer(true, card.getStatus(), ResponseMessageCode.MESSAGE_CARD_OK, 2 - specialTickets.size());
        } catch (final Exception e) {
            LOGGER.debug("Error: ", e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(e.getMessage());
            return null;
        }
    }

    //JURMALA - buy ticket if validation allows
    @PostMapping(value = "/addTicket")
    @Operation(
            summary = "Pievienot jūrmalnieka kartes biļeti"
    )
    public JsonViewsPublic.Answer addTicket(@RequestParam(required = false) String ticketCode,
                                            @RequestParam(required = false) Long physicalTicketId,
                                            @RequestParam(required = false) Long ControlID,
                                            @RequestParam String cardNo,
                                            @RequestParam Long DepartStationID,
                                            @RequestParam Long ArrivalStationID,
                                            @RequestParam @DateTimeFormat(pattern = "dd.MM.yyyy") LocalDate date,
                                            @RequestParam String seller,
                                            HttpServletResponse response) throws IOException {
        try {
            if (StringUtils.isBlank(cardNo)) {
                throw new Exception("Wrong param cardNo");
            }

            if (DepartStationID == null) {
                throw new Exception("Wrong param departId");
            }

            if (ArrivalStationID == null) {
                throw new Exception("Wrong param arriveId");
            }

            if (date == null) {
                throw new Exception("Wrong param date");
            }

            var currentDateTime = LocalDateTime.now(ZoneId.of("Europe/Riga"));
            Optional<Ticket> ticket = Optional.empty();
            if (StringUtils.isNotBlank(ticketCode)) {
                ticket = ticketService.getByCodeAndDate(ticketCode, date);
            }

            var specialTicket = new SpecialTicket();
            specialTicket.setSeller(seller);
            specialTicket.setTicket(ticket.orElse(null));
            specialTicket.setTicketCode(ticketCode);
            specialTicket.setPhysicalTicketId(physicalTicketId);
            specialTicket.setControlId(ControlID);
            specialTicket.setStationFrom(stationService.get(DepartStationID));
            specialTicket.setStationTo(stationService.get(ArrivalStationID));
            specialTicket.setCardNumber(cardNo);
            specialTicket.setDate(date);
            specialTicket.setAddedDateTime(ticket.isPresent() ? ticket.get().getPurchaseTime() : currentDateTime);
            specialTicketRepository.save(specialTicket);

            return new JsonViewsPublic.Answer("Successfully registered Card No: " + specialTicket.getCardNumber());
        } catch (final Exception e) {
            LOGGER.debug("Error: ", e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(e.getMessage());
            return null;
        }
    }

    //JURMALA - purchased Jurmalnieku tickets
    @GetMapping(value = "/purchasedTicketsJurmala")
    @Operation(
            summary = "Nopirktās jūrmalnieka kartes biļetes"
    )
    public JsonViewsPublic.JurmalaTicketData purchasedTicketsJurmala(@RequestParam(required = false) @DateTimeFormat(pattern = "dd.MM.yyyy") LocalDate date,
                                                                     @RequestParam(required = false) Long ts,
                                                                     HttpServletResponse response) throws IOException {
        try {
            if (date == null && ts == null) {
                date = LocalDate.now(ZoneId.of("Europe/Riga"));
            }
            var currentDateTime = LocalDateTime.now(ZoneId.of("Europe/Riga"));
            var result = new JsonViewsPublic.JurmalaTicketData();
            result.setTs(Utils.localDateTimeToEpochSecond(currentDateTime));

            List<SpecialTicket> specialTickets;
            if (date != null && ts != null) {
                var syncDateTime = Utils.epochSecondToLocalDateTime(ts);
                specialTickets = specialTicketRepository.findAllByAddedDateTimeAndTimeStamp(date, syncDateTime);
            } else if (date != null) {
                specialTickets = specialTicketRepository.findAllByAddedDateTime(date);
            } else {
                var syncDateTime = Utils.epochSecondToLocalDateTime(ts);
                specialTickets = specialTicketRepository.findAllByTimeStamp(syncDateTime);
            }

            for (var specialTicket : specialTickets) {
                var stationFrom = specialTicket.getStationFrom();
                var stationTo = specialTicket.getStationTo();
                var ticketDate = specialTicket.getAddedDateTime().toLocalDate();
                var price = priceMatrixRepository.getByFromStationIdAndToStationIdByDate(stationFrom.getId(), stationTo.getId(), ticketDate);
                if (price == null) {
                    price = priceMatrixRepository.getByFromStationIdAndToStationIdByDate(stationTo.getId(), stationFrom.getId(), ticketDate); // invert
                }
                String code;
                LocalDateTime purchaseDateTime;
                LocalDateTime expirationDateTime;
                String zoneInfo;
                String trainNo;
                LocalDateTime validFromTime;
                Double jurmalaPrice;
                if (specialTicket.getTicket() != null) {
                    var ticket = specialTicket.getTicket();
                    var specialDiscount = specialDiscountService.findActiveOnDate(ticket.getStartDateTime().toLocalDate());
                    code = ticket.getCode();
                    purchaseDateTime = ticket.getPurchaseTime().truncatedTo(ChronoUnit.SECONDS);
                    expirationDateTime = ticket.getExpirationDateTime();
                    if (ticket.getZoneTariff() != null) {
                        var zoneTariff = ticket.getZoneTariff();
                        zoneInfo = String.format("%s(%s-%s)", zoneTariff.getLine1().toUpperCase(),
                                zoneTariff.getFromRiga1() == 1 ? zoneTariff.getZone1().substring(0, 1)
                                        : zoneTariff.getZone1().substring(zoneTariff.getZone1().length() - 1),
                                zoneTariff.getFromRiga1() == 1 ? zoneTariff.getZone1().substring(zoneTariff.getZone1().length() - 1)
                                        : zoneTariff.getZone1().substring(0, 1));
                    } else {
                        zoneInfo = null;
                    }
                    trainNo = ticket.getRoute() != null ? ticket.getRoute().getNumber() : "ANY";
                    validFromTime = ticket.getStartDateTime();
                    if (specialDiscount != null && price != null) {
                        jurmalaPrice = BigDecimal.valueOf(price.getPrice())
                                .subtract(BigDecimal.valueOf(price.getPrice())
                                        .multiply(BigDecimal.valueOf(specialDiscount.getValue()))
                                        .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP))
                                .doubleValue();
                    } else {
                        jurmalaPrice = 0.0;
                    }
                } else if (specialTicket.getPhysicalTicketId() != null) {
                    code = specialTicket.getPhysicalTicketId().toString();
                    purchaseDateTime = specialTicket.getAddedDateTime().truncatedTo(ChronoUnit.SECONDS);
                    var physicalTicket = physicalTicketService.findByCode(code);
                    if (physicalTicket.isPresent()) {
                        var specialDiscount = specialDiscountService.findActiveOnDate(physicalTicket.get().getValidFromTime().toLocalDate());
                        expirationDateTime = physicalTicket.get().getValidToTime();
                        if (physicalTicket.get().getZoneTariff() != null) {
                            var zoneTariff = physicalTicket.get().getZoneTariff();
                            zoneInfo = String.format("%s(%s-%s)", zoneTariff.getLine1().toUpperCase(),
                                    zoneTariff.getFromRiga1() == 1 ? zoneTariff.getZone1().substring(0, 1)
                                            : zoneTariff.getZone1().substring(zoneTariff.getZone1().length() - 1),
                                    zoneTariff.getFromRiga1() == 1 ? zoneTariff.getZone1().substring(zoneTariff.getZone1().length() - 1)
                                            : zoneTariff.getZone1().substring(0, 1));
                        } else {
                            zoneInfo = null;
                        }
                        validFromTime = physicalTicket.get().getValidFromTime();
                        if (specialDiscount != null && price != null) {
                            jurmalaPrice = BigDecimal.valueOf(price.getPrice())
                                    .subtract(BigDecimal.valueOf(price.getPrice())
                                            .multiply(BigDecimal.valueOf(specialDiscount.getValue()))
                                            .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP))
                                    .doubleValue();
                        } else {
                            jurmalaPrice = 0.0;
                        }
                    } else {
                        expirationDateTime = null;
                        zoneInfo = null;
                        validFromTime = null;
                        jurmalaPrice = 0.0;
                    }
                    trainNo = "ANY";
                } else {
                    code = null;
                    purchaseDateTime = null;
                    expirationDateTime = null;
                    zoneInfo = null;
                    trainNo = "ANY";
                    validFromTime = null;
                    jurmalaPrice = 0.0;
                }

                var data = new JsonViewsPublic.JurmalaTicketData.JurmalaTicket();
                data.setJurmalaID(specialTicket.getCardNumber());
                data.setTicketNr(code);
                data.setPurchaseTime(purchaseDateTime);
                data.setValidTime(expirationDateTime);
                data.setDepartName(specialTicket.getStationFrom() != null ? specialTicket.getStationFrom().getNameLv() : null);
                data.setArriveName(specialTicket.getStationTo() != null ? specialTicket.getStationTo().getNameLv() : null);
                data.setZoneInfo(zoneInfo);
                data.setTrainNo(trainNo);
                data.setValidFromTime(validFromTime);
                data.setJurmalaPrice(jurmalaPrice);

                result.getData().add(data);
            }

            return result;
        } catch (final Exception e) {
            LOGGER.debug("Error: ", e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(e.getMessage());
            return null;
        }
    }

    //JURMALA - validated Jurmalnieku tickets
    @GetMapping(value = "/validatedTicketsJurmala")
    @Operation(
            summary = "Validētās jūrmalnieka kartes biļetes"
    )
    public JsonViewsPublic.JurmalaTicketValidatedData validatedTicketsJurmala(@RequestParam(required = false) @DateTimeFormat(pattern = "dd.MM.yyyy") LocalDate date,
                                                                              @RequestParam(required = false) Long ts,
                                                                              HttpServletResponse response) throws IOException {
        try {
            if (date == null && ts == null) {
                date = LocalDate.now(ZoneId.of("Europe/Riga"));
            }
            var currentDateTime = LocalDateTime.now(ZoneId.of("Europe/Riga"));
            var result = new JsonViewsPublic.JurmalaTicketValidatedData();
            result.setTs(Utils.localDateTimeToEpochSecond(currentDateTime));

            var ticketValidations = new ArrayList<TicketValidationDTO>();
            if (date != null && ts != null) {
                var syncDateTime = Utils.epochSecondToLocalDateTime(ts);
                ticketValidations.addAll(ticketValidationEventRepository.findElectronicTicketsByDateAndTimeStamp(date, syncDateTime));
                ticketValidations.addAll(ticketValidationEventRepository.findPhysicalTicketsByDateAndTimeStamp(date, syncDateTime));
            } else if (date != null) {
                ticketValidations.addAll(ticketValidationEventRepository.findElectronicTicketsByDate(date));
                ticketValidations.addAll(ticketValidationEventRepository.findPhysicalTicketsByDate(date));
            } else {
                var syncDateTime = Utils.epochSecondToLocalDateTime(ts);
                ticketValidations.addAll(ticketValidationEventRepository.findElectronicTicketsByTimeStamp(syncDateTime));
                ticketValidations.addAll(ticketValidationEventRepository.findPhysicalTicketsByTimeStamp(syncDateTime));
            }

            for (var ticketValidation : ticketValidations) {
                var data = new JsonViewsPublic.JurmalaTicketValidatedData.JurmalaTicketValidated();
                data.setTicketNr(ticketValidation.getCode());
                data.setPurchaseTime(ticketValidation.getAddedDateTime().truncatedTo(ChronoUnit.SECONDS));
                data.setControlTime(ticketValidation.getValidationDateTime());

                result.getData().add(data);
            }

            return result;
        } catch (final Exception e) {
            LOGGER.debug("Error: ", e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(e.getMessage());
            return null;
        }
    }

    //JURMALA - cancelled Jurmalnieku tickets
    @GetMapping(value = "/voidTicketsJurmala")
    @Operation(
            summary = "Atceltās jūrmalnieka kartes biļetes"
    )
    public JsonViewsPublic.JurmalaTicketVoidData voidTicketsJurmala(@RequestParam(required = false) @DateTimeFormat(pattern = "dd.MM.yyyy") LocalDate date,
                                                                    @RequestParam(required = false) Long ts,
                                                                    HttpServletResponse response) throws IOException {
        try {
            if (date == null && ts == null) {
                date = LocalDate.now(ZoneId.of("Europe/Riga"));
            }
            var currentDateTime = LocalDateTime.now(ZoneId.of("Europe/Riga"));
            var result = new JsonViewsPublic.JurmalaTicketVoidData();
            result.setTs(Utils.localDateTimeToEpochSecond(currentDateTime));

            List<SpecialTicket> electronicTickets;
            List<PhysicalTicket> physicalTickets;
            if (date != null && ts != null) {
                var syncDateTime = Utils.epochSecondToLocalDateTime(ts);
                electronicTickets = specialTicketRepository.findCancelledElectronicTicketsByDateAndTimeStamp(date, syncDateTime);
                physicalTickets = physicalTicketRepository.findCancelledPhysicalTicketsByDateAndTimeStamp(date, syncDateTime);
            } else if (date != null) {
                electronicTickets = specialTicketRepository.findCancelledElectronicTicketsByDate(date);
                physicalTickets = physicalTicketRepository.findCancelledPhysicalTicketsByDate(date);
            } else {
                var syncDateTime = Utils.epochSecondToLocalDateTime(ts);
                electronicTickets = specialTicketRepository.findCancelledElectronicTicketsByTimeStamp(syncDateTime);
                physicalTickets = physicalTicketRepository.findCancelledPhysicalTicketsByTimeStamp(syncDateTime);
            }

            for (var electronicTicket : electronicTickets) {
                var data = new JsonViewsPublic.JurmalaTicketVoidData.JurmalaTicketVoid();
                data.setTicketNr(electronicTicket.getTicket() != null ? electronicTicket.getTicket().getCode() : null);
                data.setPurchaseTime(electronicTicket.getAddedDateTime().truncatedTo(ChronoUnit.SECONDS));
                data.setReturnTime(electronicTicket.getTicket() != null ? electronicTicket.getTicket().getCancelledDateTime() : null);

                result.getData().add(data);
            }

            for (var physicalTicket : physicalTickets) {
                var data = new JsonViewsPublic.JurmalaTicketVoidData.JurmalaTicketVoid();
                data.setTicketNr(physicalTicket.getTicketCode());
                data.setPurchaseTime(physicalTicket.getAddedDateTime().truncatedTo(ChronoUnit.SECONDS));
                data.setReturnTime(physicalTicket.getCancelledDateTime());

                result.getData().add(data);
            }

            return result;
        } catch (final Exception e) {
            LOGGER.debug("Error: ", e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(e.getMessage());
            return null;
        }
    }
}
