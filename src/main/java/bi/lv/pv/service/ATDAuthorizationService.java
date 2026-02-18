package bi.lv.pv.service;

import bi.lv.pv.model.atd.ATDAuthorization;
import bi.lv.pv.repository.ATDAuthorizationRepository;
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
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Optional;

@Service
public class ATDAuthorizationService extends BaseService<ATDAuthorization, ATDAuthorizationRepository>{

    private static final Logger LOGGER = LoggerFactory.getLogger(ATDAuthorizationService.class);

    @Autowired
    private ATDAuthorizationLogService atdAuthorizationLogService;

    @Autowired
    private RestTemplate restTemplate;

    @Value("${pv.atd.env}")
    private String ATDEnv;

    @Value("${pv.atd.host}")
    private String ATDHost;

    @Value("${pv.atd.API-A}")
    private String APIA;

    @Value("${pv.atd.command.loginAccount}")
    private String ATDLoginAccount;

    @Value("${pv.atd.command.changeAccountPassword}")
    private String ATDChangeAccountPassword;

    public ATDAuthorizationService(){
        super(ATDAuthorization.class, null);
    }

    public void changePassword() {
        try {
            Optional<ATDAuthorization> atdAuthorization = switch (ATDEnv) {
                case ATDAuthorization.PROD_ENV -> repository.findFirstByEnvOrderByIdDesc(ATDAuthorization.PROD_ENV);
                case ATDAuthorization.TEST_ENV -> repository.findFirstByEnvOrderByIdDesc(ATDAuthorization.TEST_ENV);
                case ATDAuthorization.DEV_ENV -> repository.findFirstByEnvOrderByIdDesc(ATDAuthorization.DEV_ENV);
                case ATDAuthorization.LOCALHOST_ENV -> repository.findFirstByEnvOrderByIdDesc(ATDAuthorization.LOCALHOST_ENV);
                default -> Optional.empty();
            };

            if (atdAuthorization.isEmpty()) {
                throw new Exception("ATD user not found");
            }

            var headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            var password = atdAuthorization.get().getPassword();
            var nextPassword = atdAuthorization.get().getNextPassword();

            var login = new JSONObject();
            login.put("userName", atdAuthorization.get().getUserName());
            login.put("password", password);
            login.put("newPassword", nextPassword);

            var entity = new HttpEntity<>(login.toString(), headers);

            var urlTemplate = UriComponentsBuilder.fromHttpUrl(ATDHost)
                    .path(APIA)
                    .path("/")
                    .path(ATDChangeAccountPassword)
                    .encode()
                    .toUriString();

            var response = restTemplate.exchange(urlTemplate, HttpMethod.POST, entity, String.class);
            var body = StringEscapeUtils.unescapeJava(response.getBody());

            var message = new JSONObject(body).optNumber("successful");
            if (message == null) {
                throw new Exception(body);
            }

            if (message.intValue() != 1) {
                throw new Exception(body);
            }

            atdAuthorization.get().setNextPassword(password);
            atdAuthorization.get().setPassword(nextPassword);

            repository.save(atdAuthorization.get());
            atdAuthorizationLogService.logSuccessProcessor(body);
        } catch (Exception e) {
            atdAuthorizationLogService.logFailedProcessor(e.getMessage());
            e.printStackTrace();
        }
    }

    public ATDAuthorization ATDLoginAccount(ATDAuthorization atdAuthorization) {
        try {
            var headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            if (atdAuthorization == null) {
                return null;
            }

            var login = new JSONObject();
            login.put("userName", atdAuthorization.getUserName());
            login.put("accountUser", atdAuthorization.getAccountUser());
            login.put("password", atdAuthorization.getPassword());
            login.put("member", atdAuthorization.getMember());
            login.put("memberCode", atdAuthorization.getMemberCode());

            var entity = new HttpEntity<>(login.toString(), headers);

            var urlTemplate = UriComponentsBuilder.fromHttpUrl(ATDHost)
                    .path(APIA)
                    .path("/")
                    .path(ATDLoginAccount)
                    .encode()
                    .toUriString();

            var response = restTemplate.exchange(urlTemplate, HttpMethod.POST, entity, String.class);
            var body = StringEscapeUtils.unescapeJava(response.getBody());

            var token = new JSONObject(body).optString("token");
            if (token.isBlank()) {
                LOGGER.error(body);
                return null;
            }
            atdAuthorization.setToken(token);
            repository.save(atdAuthorization);
            return atdAuthorization;
        } catch (Exception e) {
            LOGGER.error(e.getMessage());
            return null;
        }
    }

    public ATDAuthorization getATDAuthorization() {
        Optional<ATDAuthorization> atdAuthorizationOpt = switch (ATDEnv) {
            case ATDAuthorization.PROD_ENV -> repository.findFirstByEnvOrderByIdDesc(ATDAuthorization.PROD_ENV);
            case ATDAuthorization.TEST_ENV -> repository.findFirstByEnvOrderByIdDesc(ATDAuthorization.TEST_ENV);
            case ATDAuthorization.DEV_ENV -> repository.findFirstByEnvOrderByIdDesc(ATDAuthorization.DEV_ENV);
            case ATDAuthorization.LOCALHOST_ENV -> repository.findFirstByEnvOrderByIdDesc(ATDAuthorization.LOCALHOST_ENV);
            default -> Optional.empty();
        };

        if (atdAuthorizationOpt.isEmpty()) {
            LOGGER.error("ATD user not found");
            return null;
        }

        if (atdAuthorizationOpt.get().getToken() == null) {
            return ATDLoginAccount(atdAuthorizationOpt.get());
        }
        return atdAuthorizationOpt.get();
    }

}
