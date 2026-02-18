package bi.lv.pv.model;

public abstract class ResponseMessageCode {
    public static final Integer CODE_OK = 100;
    public static final Integer CODE_ROUTE_NOT_FOUND = 200;
    public static final Integer CODE_ORDER_NOT_FOUND = 201;
    public static final Integer CODE_ROUTES_NOT_FOUND = 202;
    public static final Integer CODE_ORDERS_NOT_FOUND = 203;
    public static final Integer CODE_ROUTE_SEAT_UNAVAILABLE = 300;
    public static final Integer CODE_ROUTE_IS_NOT_LT = 301;
    public static final Integer CODE_ROUTE_SEAT_ALREADY_OCCUPIED = 302;
    public static final Integer CODE_WRONG_PARAM_ROUTE_NO = 400;
    public static final Integer CODE_WRONG_PARAM_ORDER_ID = 401;
    public static final Integer CODE_WRONG_PARAM_STATION_FROM_ID = 402;
    public static final Integer CODE_WRONG_PARAM_STATION_TO_ID = 403;
    public static final Integer CODE_INTERNAL_SERVER_ERROR = 500;


    public static final String MESSAGE_OK = "Success";
    public static final String MESSAGE_ROUTE_NOT_FOUND = "Route not found";
    public static final String MESSAGE_ORDER_NOT_FOUND = "Order not found";
    public static final String MESSAGE_ROUTES_NOT_FOUND = "Routes not found";
    public static final String MESSAGE_ORDERS_NOT_FOUND = "Orders not found";
    public static final String MESSAGE_ROUTE_SEAT_UNAVAILABLE = "Route seat unavailable";
    public static final String MESSAGE_ROUTE_IS_NOT_LT = "Route is not LT";
    public static final String MESSAGE_ROUTE_SEAT_ALREADY_OCCUPIED = "Route seat already occupied";
    public static final String MESSAGE_WRONG_PARAM_ROUTE_NO = "Wrong param 'routeNo'";
    public static final String MESSAGE_WRONG_PARAM_ORDER_ID = "Wrong param 'orderId'";
    public static final String MESSAGE_WRONG_PARAM_STATION_FROM_ID = "Wrong param 'stationFromId'";
    public static final String MESSAGE_WRONG_PARAM_STATION_TO_ID = "Wrong param 'stationToId'";

    //Jurmala card / validation
    public static final String MESSAGE_CARD_IS_NOT_IN_WHITELIST = "Not in whitelist";
    public static final String MESSAGE_CARD_BLOCKED = "Blocked";
    public static final String MESSAGE_CARD_SUSPENDED = "Suspended";
    public static final String MESSAGE_CARD_OK = "OK";
    public static final String MESSAGE_CARD_TOO_MANY_TICKETS = "Too many tickets sold";
}
