package bi.lv.pv.service;

import bi.lv.pv.model.ticket.Order;
import bi.lv.pv.repository.OrderRepository;
import org.springframework.stereotype.Service;

@Service
public class OrderService extends BaseService<Order, OrderRepository> {

    public OrderService() {
        super(Order.class, null);
    }

}
