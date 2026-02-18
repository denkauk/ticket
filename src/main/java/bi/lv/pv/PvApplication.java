package bi.lv.pv;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.lang.management.ManagementFactory;
import java.util.TimeZone;

@SpringBootApplication
public class PvApplication {

    private static final Logger LOGGER = LoggerFactory.getLogger(PvApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(PvApplication.class, args);

        var mb = 1024 * 1024;
        var memoryBean = ManagementFactory.getMemoryMXBean();
        var xmx = memoryBean.getHeapMemoryUsage().getMax() / mb;
        var xms = memoryBean.getHeapMemoryUsage().getInit() / mb;
        LOGGER.debug("Initial Memory (xms) : {}mb", xms);
        LOGGER.debug("Max Memory (xmx) : {}mb", xmx);
    }

    @PostConstruct
    public void init() {
        TimeZone.setDefault(TimeZone.getTimeZone("GMT+2"));
    }

}
