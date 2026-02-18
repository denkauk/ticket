package bi.lv.pv.service;

import bi.lv.pv.model.Platform;
import bi.lv.pv.model.RequestSync;
import bi.lv.pv.model.ZoneTariff;
import bi.lv.pv.model.atd.ATDAuthorization;
import bi.lv.pv.model.dto.TicketDTO;
import bi.lv.pv.model.line.Line;
import bi.lv.pv.model.rest.JsonViewsPublic;
import bi.lv.pv.model.route.Route;
import bi.lv.pv.model.ticket.ATDTicket;
import bi.lv.pv.model.ticket.ATDTicketImportLog;
import bi.lv.pv.model.ticket.Ticket;
import bi.lv.pv.repository.ATDTicketRepository;
import bi.lv.pv.repository.RequestSyncRepository;
import bi.lv.pv.repository.TicketRepository;
import bi.lv.pv.repository.ZoneTariffRepository;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.text.StringEscapeUtils;
import org.json.JSONArray;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.*;

@Service
public class TicketService extends BaseService<Ticket, TicketRepository>{

    private static final Logger LOGGER = LoggerFactory.getLogger(TicketService.class);

    @Autowired
    private ZoneTariffRepository zoneTariffRepository;

    @Autowired
    private RouteService routeService;

    @Autowired
    private LineService lineService;

    @Autowired
    private StationService stationService;

    @Autowired
    private ATDTicketRepository atdTicketRepository;

    @Autowired
    private ATDTicketImportLogService atdTicketImportLogService;

    @Autowired
    private ATDAuthorizationService atdAuthorizationService;

    @Autowired
    private RequestSyncRepository requestSyncRepository;

    @Autowired
    private ATDTicketTypeService atdTicketTypeService;

    @Autowired
    private RestTemplate restTemplate;

    @Value("${pv.atd.host}")
    private String ATDHost;

    @Value("${pv.atd.API-V}")
    private String APIV;

    @Value("${pv.atd.command.ticketDataLimited}")
    private String ATDTicketDataLimited;

    @Value("${pv.atd.command.sendTicketEvent}")
    private String ATDSendTicketEvent;

    public TicketService() {
        super(Ticket.class, null);
    }

    public Optional<Ticket> getByCode(String code) {
        return repository.getByCode(code);
    }

    public Optional<Ticket> getByCodeAndDate(String code, LocalDate date) {
        return repository.getByCodeAndDate(code, date);
    }

    public Optional<Ticket> getById(Long id) {
        return repository.findById(id);
    }

    public Optional<Ticket> getByTripIdAndTicketRefId(Long tripId, String ticketRefId) {
        return repository.findFirstByTripIdAndTicketRefId(tripId, ticketRefId);
    }

    public List<TicketDTO> findTicketsWithValidationAndRegistration(LocalDate routeDate, String routeNo, Long lineId) {
        return repository.findTicketsWithValidationAndRegistration(routeDate, routeNo, lineId);
    }

    public List<TicketDTO> findTicketsWithValidationAndRegistration(LocalDate routeDate, String routeNo, Long lineId, LocalDateTime syncDateTime) {
        return repository.findTicketsWithValidationAndRegistration(routeDate, routeNo, lineId, syncDateTime);
    }

    private String getLine(String lineCode) {
        var lines = new HashMap<>(Map.of(
                "Sku", "Sk",
                "Sig", "Sig",
                "Aiz", "Aiz",
                "Jel", "Jel",
                "Tuk", "Tuk"
        ));
        return lines.get(lineCode);
    }

    private String getZone(String startStationZone, String stopStationZone) {
        if (StringUtils.isNotBlank(startStationZone) && StringUtils.isNotBlank(stopStationZone)) {
            var zones = List.of("A","B","C","D","E");
            var startZoneIndex = zones.indexOf(startStationZone);
            var stopZoneIndex = zones.indexOf(stopStationZone);
            var subZones = startZoneIndex < stopZoneIndex ? zones.subList(zones.indexOf(startStationZone), zones.indexOf(stopStationZone) + 1)
                    : zones.subList(zones.indexOf(stopStationZone), zones.indexOf(startStationZone) + 1);
            return String.join(",", subZones);
        }
        return null;
    }

    public ZoneTariff getZoneTariff(Ticket ticket, boolean stationsInSameZone) {
        String lineCode1;
        if (StringUtils.isBlank(ticket.getLine().getCode())) {
            var dbLine1 = lineService.getLineInZones(ticket.getStartStation().getId(), ticket.getStopStation().getId());
            lineCode1 = dbLine1 != null ? dbLine1.getCode() : null;
        } else {
            lineCode1 = ticket.getLine().getCode();
        }
        var fromRiga1 = ticket.getFromRiga() ? 1L : 0L;
        var line1 = getLine(lineCode1);

        String zone1;
        if (stationsInSameZone) {
            if (fromRiga1 == 1) {
                String startStationZone;
                if (StringUtils.isNotBlank(ticket.getValidFromStation().getZone2())) {
                    startStationZone = ticket.getValidFromStation().getZone2();
                } else {
                    startStationZone = ticket.getValidFromStation().getZone();
                }

                zone1 = getZone(startStationZone, ticket.getValidToStation().getZone());
            } else {
                String stopStationZone;
                if (StringUtils.isNotBlank(ticket.getValidToStation().getZone2())) {
                    stopStationZone = ticket.getValidToStation().getZone2();
                } else {
                    stopStationZone = ticket.getValidToStation().getZone();
                }

                zone1 = getZone(stopStationZone, ticket.getValidFromStation().getZone());
            }
        } else {
            if (fromRiga1 == 1) {
                String startStationZone;
                if (StringUtils.isNotBlank(ticket.getValidFromStation().getZone2())) {
                    startStationZone = ticket.getValidFromStation().getZone2();
                } else {
                    startStationZone = ticket.getValidFromStation().getZone();
                }

                zone1 = getZone(startStationZone, ticket.getValidToStation().getZone());
            } else {
                String stopStationZone;
                if (StringUtils.isNotBlank(ticket.getValidToStation().getZone2())) {
                    stopStationZone = ticket.getValidToStation().getZone2();
                } else {
                    stopStationZone = ticket.getValidToStation().getZone();
                }

                zone1 = getZone(stopStationZone, ticket.getValidFromStation().getZone());
            }
        }

        return zoneTariffRepository.findZoneTariff(line1, fromRiga1, zone1, null, null, null, LocalDate.now(ZoneId.of("Europe/Riga")));
    }




//    ATD SERVICES

    private static final String ONE_TIME_TICKET = "T113"; //Vienreizējās biļetes
    private static final String POTENTIAL_TICKET = "T102"; //Laika biļetes
    private static final String POTENTIAL_BAGGAGE_TICKET = "T115"; //Laika biļetes bagāžas

    private static final String NOPIRKTA = "T301";
    private static final String ANULETA = "T302";
    private static final String ATPRECOTA = "V201";
    private static final String VALIDETA = "V202";

    @Transactional
    public void ATDTicketDataLimitedTickets() throws Exception {
        var atdAuthorization = atdAuthorizationService.getATDAuthorization();

        if (atdAuthorization != null && atdAuthorization.getToken() != null) {
            var startTime = System.currentTimeMillis();
            LOGGER.debug("ATD TicketDataLimited ticket import started at {}", LocalDateTime.now(ZoneId.of("Europe/Riga")));

            ATDTicketDataLimited(atdAuthorization);

            var duration = System.currentTimeMillis() - startTime;
            LOGGER.debug("ATD TicketDataLimited ticket import ended at {} and took {}ms", LocalDateTime.now(ZoneId.of("Europe/Riga")), duration);
        }
    }

    public void ATDTicketDataLimited(ATDAuthorization atdAuthorization) throws Exception {
        var mapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false)
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .setTimeZone(TimeZone.getTimeZone(ZoneId.of("Europe/Riga")));

        var currentDateTime = LocalDateTime.now(ZoneId.of("Europe/Riga"));
        var limit = 1000;
        var offset = 0;
        LocalDateTime nextSyncTime = null;
        var requestSync = requestSyncRepository.findByServiceName(ATDTicketDataLimited)
                .orElse(new RequestSync(ATDTicketDataLimited, Platform.VBN));
        var ticketTypes = atdTicketTypeService.findAllActive();

        LocalDate routeDate;
        if ((currentDateTime.toLocalTime().equals(LocalTime.of(0, 0, 0))
                || currentDateTime.toLocalTime().isAfter(LocalTime.of(0, 0, 0)))
                && currentDateTime.toLocalTime().isBefore(LocalTime.of(3, 0, 0))) {
            routeDate = currentDateTime.toLocalDate().minusDays(1);
        } else {
            routeDate = currentDateTime.toLocalDate();
        }

        for (var type : List.of(ONE_TIME_TICKET, POTENTIAL_TICKET, POTENTIAL_BAGGAGE_TICKET)) {
            var responseBody = responseBody(atdAuthorization, limit, offset, currentDateTime.toLocalDate(), type, requestSync);
            if (responseBody != null) {
                var responseBodyJson = new JSONObject(responseBody);
                var code = responseBodyJson.optNumber("code");
                if (code != null && code.intValue() == 902) {
                    atdAuthorization = atdAuthorizationService.ATDLoginAccount(atdAuthorization);
                    responseBody = responseBody(atdAuthorization, limit, offset, currentDateTime.toLocalDate(), type, requestSync);
                }

                if (responseBody != null) {
                    var ticketDataLimited = new JsonViewsPublic.TicketDataLimited();
                    try {
                        ticketDataLimited = mapper.readValue(responseBody, JsonViewsPublic.TicketDataLimited.class);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }

                    for (var ticket : ticketDataLimited.getTickets()) {
                        if (ticket.getStatusLast().equals(NOPIRKTA) || ticket.getStatusLast().equals(ATPRECOTA) || ticket.getStatusLast().equals(VALIDETA)) {
                            var typeExists = ticketTypes.stream().filter(ticketType -> ticket.getTypeNo().equals(ticketType.getCode())).findFirst();
                            if (typeExists.isPresent()) {
                                for (var i = 0; i < ticket.getStopCombinations().size(); i++) {
                                    var stationFromId = Long.valueOf(ticket.getStopCombinations().get(i).getStopCodeFrom().split("V")[0]);
                                    var stationToId = Long.valueOf(ticket.getStopCombinations().get(i).getStopCodeTo().split("V")[0]);

                                    var atdTicketExists = atdTicketRepository.existsByTicketCodeAndStationFromIdAndStationToId(ticket.getNr(), stationFromId, stationToId);
                                    if (!atdTicketExists) {
                                        Route route;
                                        Line line;
                                        Boolean fromRiga;
                                        LocalDateTime validFromTime;
                                        LocalDateTime validToTime;
                                        if (type.equals(ONE_TIME_TICKET)) {
                                            if (ticket.getTrips().isEmpty()) {
                                                continue;
                                            }

                                            route = routeService.findByRouteDateAndNumber(routeDate, ticket.getTrips().get(0).getFlightNr());
                                            line = route.getLine();
                                            fromRiga = routeService.isFromRiga(line, stationFromId, stationToId);
                                            validFromTime = route.getRouteDate().atTime(route.getRouteTime());
                                            if (route.getRouteTimeTo().isBefore(route.getRouteTime())) {
                                                validToTime = route.getRouteDate().plusDays(1).atTime(route.getRouteTimeTo());
                                            } else {
                                                validToTime = route.getRouteDate().atTime(route.getRouteTimeTo());
                                            }
                                        } else {
                                            route = null;
                                            line = lineService.findFirstByStations(stationFromId, stationToId);
                                            fromRiga = routeService.isFromRiga(line, stationFromId, stationToId);
                                            validFromTime = currentDateTime.toLocalDate().atTime(LocalTime.of(3, 0, 0));
                                            validToTime = validFromTime.plusDays(1).withHour(2).withMinute(59).withSecond(59);
                                        }

                                        var newTicket = new ATDTicket();
                                        newTicket.setTicketCode(ticket.getNr());
                                        newTicket.setTicketType(ticket.getTypeNo());
                                        newTicket.setRoute(route);
                                        newTicket.setLine(line);
                                        newTicket.setValidFromTime(validFromTime);
                                        newTicket.setValidToTime(validToTime);
                                        newTicket.setStationFrom(stationService.findByIdCached(stationFromId));
                                        newTicket.setStationTo(stationService.findByIdCached(stationToId));
                                        newTicket.setFromRiga((i == 0) == fromRiga);
                                        newTicket.setPlatform(Platform.VBN);
                                        try {
                                            atdTicketRepository.save(newTicket);
                                            atdTicketImportLogService.logSuccessRecord(newTicket.getTicketCode(), newTicket.getId(), ATDTicketImportLog.OPERATION_SAVE);
                                        } catch (final Exception e) {
                                            e.printStackTrace();
                                            atdTicketImportLogService.logFailedRecord(newTicket.getTicketCode(), null, e.getMessage(), ATDTicketImportLog.OPERATION_SAVE);
                                        }
                                    }
                                }

                                var ticketTimeStamp = ticket.getSysModifiedTimeStamp().toLocalDateTime();
                                if (nextSyncTime == null || nextSyncTime.isBefore(ticketTimeStamp)) {
                                    nextSyncTime = ticketTimeStamp;
                                }
                            }
                        } else if (ticket.getStatusLast().equals(ANULETA)) {
                            var typeExists = ticketTypes.stream().filter(ticketType -> ticket.getTypeNo().equals(ticketType.getCode())).findFirst();
                            if (typeExists.isPresent()) {
                                try {
                                    atdTicketRepository.deleteByTicketCode(ticket.getNr());
                                    atdTicketImportLogService.logSuccessRecord(ticket.getNr(), null, ATDTicketImportLog.OPERATION_DELETE);
                                } catch (final Exception e) {
                                    e.printStackTrace();
                                    atdTicketImportLogService.logFailedRecord(ticket.getNr(), null, e.getMessage(), ATDTicketImportLog.OPERATION_DELETE);
                                }

                                var ticketTimeStamp = ticket.getSysModifiedTimeStamp().toLocalDateTime();
                                if (nextSyncTime == null || nextSyncTime.isBefore(ticketTimeStamp)) {
                                    nextSyncTime = ticketTimeStamp;
                                }
                            }
                        }
                    }

                    var count = ticketDataLimited.getCount();
                    var capacity = (double) count / limit;
                    if (capacity > 1) {
                        offset = capacity % 1 == 0 ? (int) capacity - 1 : (int) Math.floor(capacity);

                        for (var o = 1; o <= offset; o++) {
                            responseBody = responseBody(atdAuthorization, limit, o * limit, currentDateTime.toLocalDate(), type, requestSync);

                            if (responseBody != null) {
                                responseBodyJson = new JSONObject(responseBody);
                                code = responseBodyJson.optNumber("code");
                                if (code != null && code.intValue() == 902) {
                                    atdAuthorization = atdAuthorizationService.ATDLoginAccount(atdAuthorization);
                                    responseBody = responseBody(atdAuthorization, limit, offset, currentDateTime.toLocalDate(), type, requestSync);
                                }

                                if (responseBody != null) {
                                    try {
                                        ticketDataLimited = mapper.readValue(responseBody, JsonViewsPublic.TicketDataLimited.class);
                                    } catch (Exception e) {
                                        e.printStackTrace();
                                    }

                                    for (var ticket : ticketDataLimited.getTickets()) {
                                        if (ticket.getStatusLast().equals(NOPIRKTA) || ticket.getStatusLast().equals(ATPRECOTA) || ticket.getStatusLast().equals(VALIDETA)) {
                                            var typeExists = ticketTypes.stream().filter(ticketType -> ticket.getTypeNo().equals(ticketType.getCode())).findFirst();
                                            if (typeExists.isPresent()) {
                                                for (var i = 0; i < ticket.getStopCombinations().size(); i++) {
                                                    var stationFromId = Long.valueOf(ticket.getStopCombinations().get(i).getStopCodeFrom().split("V")[0]);
                                                    var stationToId = Long.valueOf(ticket.getStopCombinations().get(i).getStopCodeTo().split("V")[0]);

                                                    var atdTicketExists = atdTicketRepository.existsByTicketCodeAndStationFromIdAndStationToId(ticket.getNr(), stationFromId, stationToId);
                                                    if (!atdTicketExists) {
                                                        Route route;
                                                        Line line;
                                                        Boolean fromRiga;
                                                        LocalDateTime validFromTime;
                                                        LocalDateTime validToTime;
                                                        if (type.equals(ONE_TIME_TICKET)) {
                                                            if (ticket.getTrips().isEmpty()) {
                                                                continue;
                                                            }

                                                            route = routeService.findByRouteDateAndNumber(routeDate, ticket.getTrips().get(0).getFlightNr());
                                                            line = route.getLine();
                                                            fromRiga = routeService.isFromRiga(line, stationFromId, stationToId);
                                                            validFromTime = route.getRouteDate().atTime(route.getRouteTime());
                                                            if (route.getRouteTimeTo().isBefore(route.getRouteTime())) {
                                                                validToTime = route.getRouteDate().plusDays(1).atTime(route.getRouteTimeTo());
                                                            } else {
                                                                validToTime = route.getRouteDate().atTime(route.getRouteTimeTo());
                                                            }
                                                        } else {
                                                            route = null;
                                                            line = lineService.findFirstByStations(stationFromId, stationToId);
                                                            fromRiga = routeService.isFromRiga(line, stationFromId, stationToId);
                                                            validFromTime = currentDateTime.toLocalDate().atTime(LocalTime.of(3, 0, 0));
                                                            validToTime = validFromTime.plusDays(1).withHour(2).withMinute(59).withSecond(59);
                                                        }

                                                        var newTicket = new ATDTicket();
                                                        newTicket.setTicketCode(ticket.getNr());
                                                        newTicket.setTicketType(ticket.getTypeNo());
                                                        newTicket.setRoute(route);
                                                        newTicket.setLine(line);
                                                        newTicket.setValidFromTime(validFromTime);
                                                        newTicket.setValidToTime(validToTime);
                                                        newTicket.setStationFrom(stationService.findByIdCached(stationFromId));
                                                        newTicket.setStationTo(stationService.findByIdCached(stationToId));
                                                        newTicket.setFromRiga((i == 0) == fromRiga);
                                                        newTicket.setPlatform(Platform.VBN);
                                                        try {
                                                            atdTicketRepository.save(newTicket);
                                                            atdTicketImportLogService.logSuccessRecord(newTicket.getTicketCode(), newTicket.getId(), ATDTicketImportLog.OPERATION_SAVE);
                                                        } catch (final Exception e) {
                                                            e.printStackTrace();
                                                            atdTicketImportLogService.logFailedRecord(newTicket.getTicketCode(), null, e.getMessage(), ATDTicketImportLog.OPERATION_SAVE);
                                                        }
                                                    }
                                                }

                                                var ticketTimeStamp = ticket.getSysModifiedTimeStamp().toLocalDateTime();
                                                if (nextSyncTime == null || nextSyncTime.isBefore(ticketTimeStamp)) {
                                                    nextSyncTime = ticketTimeStamp;
                                                }
                                            }
                                        } else if (ticket.getStatusLast().equals(ANULETA)) {
                                            var typeExists = ticketTypes.stream().filter(ticketType -> ticket.getTypeNo().equals(ticketType.getCode())).findFirst();
                                            if (typeExists.isPresent()) {
                                                try {
                                                    atdTicketRepository.deleteByTicketCode(ticket.getNr());
                                                    atdTicketImportLogService.logSuccessRecord(ticket.getNr(), null, ATDTicketImportLog.OPERATION_DELETE);
                                                } catch (final Exception e) {
                                                    e.printStackTrace();
                                                    atdTicketImportLogService.logFailedRecord(ticket.getNr(), null, e.getMessage(), ATDTicketImportLog.OPERATION_DELETE);
                                                }

                                                var ticketTimeStamp = ticket.getSysModifiedTimeStamp().toLocalDateTime();
                                                if (nextSyncTime == null || nextSyncTime.isBefore(ticketTimeStamp)) {
                                                    nextSyncTime = ticketTimeStamp;
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (nextSyncTime != null) {
            if (requestSync.getNextSyncTime() == null) {
                requestSync.setNextSyncTime(nextSyncTime);
            } else {
                if (requestSync.getNextSyncTime().toLocalDate().isEqual(currentDateTime.toLocalDate())) {
                    requestSync.setNextSyncTime(nextSyncTime);
                } else {
                    requestSync.setNextSyncTime(null);
                }
            }
            requestSyncRepository.save(requestSync);

            atdTicketImportLogService.logSuccessProcessor();
        }
    }

    @Async
    public void ATDSendTicketEvent(ATDAuthorization atdAuthorization, String ticketCode, String flightNo, String routeNo, LocalDateTime validationDateTime) {
        try {
            var headers = new HttpHeaders();
            headers.add("Authorization", "Bearer " + atdAuthorization.getToken());
            headers.setContentType(MediaType.APPLICATION_JSON);

            var sendTicketEvents = new JSONArray();
            var sendTicketEvent = new JSONObject();
            sendTicketEvent.put("ticketNr", ticketCode);
            sendTicketEvent.put("flightNr", flightNo);
            sendTicketEvent.put("routeNo", routeNo);
            sendTicketEvent.put("addFlightOrderNo", 0);
            sendTicketEvent.put("newTicketStatus", ATPRECOTA);
            sendTicketEvent.put("timeStamp", validationDateTime);
            sendTicketEvents.put(sendTicketEvent);

            var entity = new HttpEntity<>(sendTicketEvents.toString(), headers);

            var urlTemplate = UriComponentsBuilder.fromHttpUrl(ATDHost)
                    .path(APIV)
                    .path("/")
                    .path(ATDSendTicketEvent)
                    .encode()
                    .toUriString();

            var response = restTemplate.exchange(urlTemplate, HttpMethod.POST, entity, String.class);
            var body = StringEscapeUtils.unescapeJava(response.getBody());
            LOGGER.debug("SendTicketEvent(" + routeNo + ") - [" + flightNo + "][" + ticketCode + "]; Response body: " + body);
        } catch (Exception e) {
            e.printStackTrace();

            if (e instanceof RestClientException) {
                var subStr = e.getMessage().substring(e.getMessage().indexOf("\"") + 1, e.getMessage().lastIndexOf("\""));
                if (String.valueOf(subStr.charAt(0)).equals("{")) {
                    var response = new JSONObject(subStr);
                    var code = response.optNumber("code");
                    if (code != null && code.intValue() == 902) {
                        atdAuthorizationService.ATDLoginAccount(atdAuthorization);
                    }
                } else {
                    LOGGER.error(subStr);
                }
            }
        }
    }

    private String responseBody(ATDAuthorization atdAuthorization, int limit, int offset, LocalDate currentDate, String type, RequestSync requestSync) {
        try {
            var headers = new HttpHeaders();
            headers.add("Authorization", "Bearer " + atdAuthorization.getToken());
            headers.setContentType(MediaType.APPLICATION_JSON);

            var requestBody = new JSONObject();
            requestBody.put("Limit", limit);
            requestBody.put("Offset", offset);
            requestBody.put("IntendedDate", currentDate);
            requestBody.put("Type", type);
            if (requestSync.getNextSyncTime() != null) {
                requestBody.put("ModifiedSinceTS", requestSync.getNextSyncTime());
            }

            var entity = new HttpEntity<>(requestBody.toString(), headers);

            var urlTemplate = UriComponentsBuilder
                    .fromHttpUrl(ATDHost)
                    .path(APIV)
                    .path("/")
                    .path(ATDTicketDataLimited)
                    .encode()
                    .toUriString();

            var response = restTemplate.exchange(urlTemplate, HttpMethod.POST, entity, String.class);
            var responseBody = StringEscapeUtils.unescapeJava(response.getBody());
            LOGGER.debug("TicketDataLimited - [" + currentDate + "]; Response body: " + responseBody);
            return responseBody;
        } catch (HttpClientErrorException e) {
            e.printStackTrace();
            return e.getResponseBodyAsString();
        }
    }

}
