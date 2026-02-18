package bi.lv.pv.model.dto;

import bi.lv.pv.model.routePlan.RouteClass;
import bi.lv.pv.model.train.TrainType;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

public interface RouteDTO {
    Long getId();
    Long getScheduleId();
    String getRouteNumber();
    LocalDate getRouteDate();
    LocalTime getRouteTimeFrom();
    LocalTime getRouteTimeTo();
    Long getLineId();
    Long getStationFromId();
    String getStationFromNameLv();
    Long getStationToId();
    String getStationToNameLv();
    Boolean getFromRiga();
    RouteClass getRouteClass();
    String getPlatformNumber();
    Boolean getDisableWebDiscount();
    Boolean getIsRouteLT();
    Boolean getIsBus();
    Boolean getDisallowTickets();
    Long getTrainId();
    String getTrainNumber();
    TrainType getTrainType();
    String getVehicleSerie();
    String getTicketRegulationNameLv();
    String getTicketRegulationNameEn();
    Long getRouteSeatId();
    Boolean getIsBicycleHolder();
    List<Map<String, Object>> getStations();
    List<Map<String, Object>> getReplacements();
}
