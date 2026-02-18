package bi.lv.pv.controller.rest;

import bi.lv.pv.model.JsonViews;
import bi.lv.pv.model.route.Route;
import bi.lv.pv.model.route.RouteStation;
import bi.lv.pv.service.*;
import bi.lv.pv.utils.Utils;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.*;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.zip.GZIPInputStream;

@Hidden
@RestController
public class DataflowController extends BaseRestController {

    private static final Logger LOGGER = LoggerFactory.getLogger(DataflowController.class);

    private static final String VIVI = "VIVI ticket";
    private static final String ATD = "ATD ticket";
    private static final String PAPER = "Paper ticket";

    public static final String datePattern = "yyyy-MM-dd";
    public static final DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern(datePattern);

    public static final String DIRECTORY_PATH = "/opt/log";

    @Autowired
    private ATDTicketService atdTicketService;

    @Autowired
    private PhysicalTicketService physicalTicketService;

    @Autowired
    private TicketService ticketService;

    @Autowired
    private RouteService routeService;

    @GetMapping(value = "/dataflow")
    public JsonViews.Dataflow dataflow(@RequestParam LocalDate routeDate, @RequestParam String routeNumber,
                                       @RequestParam String ticketCode, HttpServletResponse response) throws IOException {
        try {
            var route = routeService.findByRouteDateAndNumber(routeDate, routeNumber);

            String ticketType;
            boolean isInDatabase = false;
            if (ticketCode.length() == 36) {
                ticketType = ATD;
                var atdTicket = atdTicketService.findByCodeAndDate(ticketCode, routeDate);
                if (atdTicket.isPresent()) {
                    isInDatabase = true;
                }
            } else if (ticketCode.length() == 18) {
                ticketType = PAPER;
                var physicalTicket = physicalTicketService.findByCodeAndDate(ticketCode, routeDate);
                if (physicalTicket.isPresent()) {
                    isInDatabase = true;
                }
            } else {
                ticketType = VIVI;
                var viviTicket = ticketService.getByCodeAndDate(ticketCode, routeDate);
                if (viviTicket.isPresent()) {
                    isInDatabase = true;
                }
            }
            var logLines = logLines(route, routeDate, ticketCode);
            return new JsonViews.Dataflow(ticketCode, ticketType, isInDatabase, logLines);
        } catch (Exception e) {
            LOGGER.debug(e.getMessage(), e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(e.getMessage());
            return null;
        }
    }

    private List<String> logLines(Route route, LocalDate routeDate, String ticketCode) throws IOException {
        var logLines = new ArrayList<String>();

        var directory = new File(DIRECTORY_PATH);
        var appLogFile = new File(DIRECTORY_PATH + "/app.log");

        var formattedDate = dateFormat.format(routeDate);
        var routeStartStation = route.getStations().stream().min(Comparator.comparing(RouteStation::getSeq));
        var routeStartDateTime = LocalDateTime.of(routeDate, routeStartStation.orElseThrow().getTimeFrom());
        var routeEndStation = route.getStations().stream().max(Comparator.comparing(RouteStation::getSeq));
        var routeEndDateTime = routeStartStation.orElseThrow().getTimeFrom().isBefore(routeEndStation.orElseThrow().getTimeFrom())
                ? LocalDateTime.of(routeDate, routeEndStation.orElseThrow().getTimeTo())
                : LocalDateTime.of(routeDate.plusDays(1), routeEndStation.orElseThrow().getTimeTo());

        LOGGER.debug("Log file process started..........");
        var files = directory.listFiles();
        if (files == null) {
            throw new IOException("Directory '" + DIRECTORY_PATH + "' doesn't exist");
        }

        var gzFiles = new ArrayList<>(Arrays.stream(files)
                .filter(file -> {
                    var fileDateTime = Utils.epochMilliToLocalDateTime(file.lastModified());
                    return file.getName().startsWith("app.log." + formattedDate)
                            && (fileDateTime.isAfter(routeStartDateTime) || fileDateTime.equals(routeStartDateTime))
                            && (fileDateTime.isBefore(routeEndDateTime) || fileDateTime.equals(routeEndDateTime));
                }).toList());
        gzFiles.sort(Comparator.comparingLong(File::lastModified));

        if (!gzFiles.isEmpty()) {
            for (var gzFile : gzFiles) {
                try {
                    var target = Paths.get(DIRECTORY_PATH + "/" + gzFile.getName().replace(".gz", ""));
                    try (var gis = new GZIPInputStream(new FileInputStream(gzFile));
                         var fos = new FileOutputStream(target.toFile())) {
                        byte[] buffer = new byte[1024];
                        int len;
                        while ((len = gis.read(buffer)) > 0) {
                            fos.write(buffer, 0, len);
                        }
                    }

                    var log = target.toFile();
                    var br = new BufferedReader(new FileReader(log));
                    String line;
                    while ((line = br.readLine()) != null) {
                        if (line.contains("\"" + ticketCode + "\"")) {
                            logLines.add(line);
                        }
                    }
                    br.close();
                    boolean deleted = log.delete();
                } catch (IOException e) {
                    throw new IOException(e.getMessage(), e);
                }
            }
        } else {
            if (appLogFile.exists()) {
                try {
                    var br = new BufferedReader(new FileReader(appLogFile));
                    String line;
                    while ((line = br.readLine()) != null) {
                        if (line.contains(ticketCode)) {
                            logLines.add(line);
                        }
                    }
                    br.close();
                } catch (IOException e) {
                    throw new IOException(e.getMessage(), e);
                }
            }
        }
        LOGGER.debug("Log file process ended..........");
        return logLines;
    }

}
