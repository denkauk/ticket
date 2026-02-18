package bi.lv.pv.utils;

import jakarta.annotation.PostConstruct;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.text.StringEscapeUtils;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

@Component
public class ClearCache {

    private static final Logger LOGGER = LoggerFactory.getLogger(ClearCache.class);

    private static RestTemplate restTemplate;
    private static String webHost;
    private static String token;

    @Autowired
    private RestTemplate restTemplateBean;

    @Value("${pv.web.host}")
    private String webHostProp;

    @Value("${pv.web.token}")
    private String tokenProp;

    @PostConstruct
    private void init() {
        restTemplate = restTemplateBean;
        webHost = webHostProp;
        token = tokenProp;
    }

    public static void clearWebCache() {
        try {
            var headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            var param = new JSONObject();
            param.put("token", token);

            var entity = new HttpEntity<>(param.toString(), headers);

            var urlTemplate = UriComponentsBuilder.fromHttpUrl(webHost)
                    .encode()
                    .toUriString();
            LOGGER.debug("=> REQUEST: " + urlTemplate);

            var response = restTemplate.exchange(urlTemplate, HttpMethod.POST, entity, String.class);
            var body = StringEscapeUtils.unescapeJava(response.getBody());

            if (StringUtils.isBlank(body) || (StringUtils.isNotBlank(body) && body.startsWith("<!DOCTYPE html>"))) {
                body = "Failed to clear cache";
            }
            LOGGER.debug("<= REQUEST: " + urlTemplate +  " - RESPONSE: " + response.getStatusCode().value() + " " + body);
        } catch (RestClientException e) {
            LOGGER.debug("Error: ", e);
        }
    }

}
