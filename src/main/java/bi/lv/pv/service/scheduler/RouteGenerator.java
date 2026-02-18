package bi.lv.pv.service.scheduler;

import bi.lv.pv.repository.PublicHolidaysRepository;
import bi.lv.pv.service.*;
import bi.lv.pv.utils.Formats;
import io.micrometer.common.util.StringUtils;
import org.apache.commons.collections4.IterableUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;

@Component
@Profile({"localhost", "dev_cron", "client_test_cron", "client_prod_cron"})
public class RouteGenerator {

    private static final Logger LOGGER = LoggerFactory.getLogger(RouteGenerator.class);

    private static final String ROUTE_LOCAL = "Local";
    private static final String ROUTE_PARTNER = "Partner";

    @Autowired
    private RoutePlanService routePlanService;

    @Autowired
    private RouteService routeService;

    @Autowired
    private PartnerRoutePlanService partnerRoutePlanService;

    @Autowired
    private PartnerRouteService partnerRouteService;

    @Autowired
    private PublicHolidaysRepository publicHolidaysRepository;

    @Autowired
    private RouteGenerationLogService routeGenerationLogService;

    @Autowired
    private RedisService redisService;

    @Scheduled(cron = "0 * * * * ?")
    public void generateRoute() {
        try {
            var now = LocalDate.now(ZoneId.of("Europe/Riga"));
            var endDate = now.plusDays(10);
            var routePlanList = routePlanService.getActiveOnDate(now, endDate);
            var publicHolidays = publicHolidaysRepository.findAll();

            routePlanList.forEach(routePlan -> {
                var startDate = now.isAfter(routePlan.getDateFrom()) ? now : routePlan.getDateFrom();
                var dateRange = endDate.isAfter(routePlan.getDateTo())
                        ? startDate.datesUntil(routePlan.getDateTo().plusDays(1)).toList()
                        : startDate.datesUntil(endDate.plusDays(1)).toList();

                var dateRangeArray = dateRange.stream().filter(localDate -> {
                            if (StringUtils.isNotBlank(routePlan.getDateExcept())) {
                                return !Arrays.stream(routePlan.getDateExcept().split("; "))
                                        .map(s -> LocalDate.parse(s, Formats.dateFormat)).toList().contains(localDate);
                            }
                            return true;
                        })
                        .toList().toArray(new LocalDate[0]);
                var missingDates = routeService.findMissingRouteDates(routePlan.getId(), dateRangeArray);

                for (var missingDate : missingDates) {
                    LocalDate routeDate = null;
                    var publicHolidayDate = IterableUtils.toList(publicHolidays).stream()
                            .filter(publicHoliday -> publicHoliday.getDate().equals(missingDate)).findFirst();
                    if (publicHolidayDate.isPresent()) {
                        if (routePlan.getDaysOfWeek().contains(publicHolidayDate.get().getShiftedDate().getDayOfWeek())) {
                            routeDate = missingDate;
                        }
                    } else {
                        if (routePlan.getDaysOfWeek().contains(missingDate.getDayOfWeek())) {
                            routeDate = missingDate;
                        }
                    }

                    if (routeDate != null) {
                        try {
                            var generatedRoute = routeService.generateRouteByPlan(routePlan.getId(), routeDate);
                            routeGenerationLogService.logSuccessRecord(routePlan.getId(), generatedRoute.getId(), ROUTE_LOCAL);
                        } catch (Exception e) {
                            LOGGER.error("Error: ", e);
                            routeGenerationLogService.logFailedRecord(routePlan.getId(), null, e.getMessage(), ROUTE_LOCAL);
                        }
                    }
                }
            });
            routeGenerationLogService.logSuccessProcessor(ROUTE_LOCAL);
        } catch (Exception e) {
            LOGGER.error("Error: ", e);
            routeGenerationLogService.logFailedProcessor(e.getMessage(), ROUTE_LOCAL);
        }

        redisService.refreshWebRoutesCache();
    }

    @Scheduled(cron = "0 * * * * ?")
    public void generatePartnerRoute() {
        try {
            var now = LocalDate.now(ZoneId.of("Europe/Riga"));
            var endDate = now.plusDays(10);
            var routePlanList = partnerRoutePlanService.getActiveOnDate(now, endDate);
            var publicHolidays = publicHolidaysRepository.findAll();

            routePlanList.forEach(routePlan -> {
                var startDate = now.isAfter(routePlan.getDateFrom()) ? now : routePlan.getDateFrom();
                var dateRange = endDate.isAfter(routePlan.getDateTo())
                        ? startDate.datesUntil(routePlan.getDateTo().plusDays(1)).toList()
                        : startDate.datesUntil(endDate.plusDays(1)).toList();

                var dateRangeArray = dateRange.stream().filter(localDate -> {
                            if (StringUtils.isNotBlank(routePlan.getDateExcept())) {
                                return !Arrays.stream(routePlan.getDateExcept().split("; "))
                                        .map(s -> LocalDate.parse(s, Formats.dateFormat)).toList().contains(localDate);
                            }
                            return true;
                        })
                        .toList().toArray(new LocalDate[0]);
                var missingDates = partnerRouteService.findMissingRouteDates(routePlan.getId(), dateRangeArray);

                for (var missingDate : missingDates) {
                    LocalDate routeDate = null;
                    var publicHolidayDate = IterableUtils.toList(publicHolidays).stream()
                            .filter(publicHoliday -> publicHoliday.getDate().equals(missingDate)).findFirst();
                    if (publicHolidayDate.isPresent()) {
                        if (routePlan.getDaysOfWeek().contains(publicHolidayDate.get().getShiftedDate().getDayOfWeek())) {
                            routeDate = missingDate;
                        }
                    } else {
                        if (routePlan.getDaysOfWeek().contains(missingDate.getDayOfWeek())) {
                            routeDate = missingDate;
                        }
                    }

                    if (routeDate != null) {
                        try {
                            var generatedRoute = partnerRouteService.generateRouteByPlan(routePlan.getId(), routeDate);
                            routeGenerationLogService.logSuccessRecord(routePlan.getId(), generatedRoute.getId(), ROUTE_PARTNER);
                        } catch (final Exception e) {
                            e.printStackTrace();
                            routeGenerationLogService.logFailedRecord(routePlan.getId(), null, e.getMessage(), ROUTE_PARTNER);
                        }
                    }
                }
            });
            routeGenerationLogService.logSuccessProcessor(ROUTE_PARTNER);
        } catch (final Exception e) {
            routeGenerationLogService.logFailedProcessor(e.getMessage(), ROUTE_PARTNER);
            e.printStackTrace();
        }
    }
}
