package bi.lv.pv.service;

import bi.lv.pv.repository.RSTicketRepository;
import bi.lv.pv.repository.TicketRepository;
import bi.lv.pv.utils.TNetStringBuilder;
import bi.lv.pv.utils.Utils;
import jakarta.persistence.EntityNotFoundException;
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
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.security.KeyFactory;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Base64;

@Service
public class RSService {

    private static final Logger LOGGER = LoggerFactory.getLogger(RSService.class);

    @Autowired
    private RSTicketRepository rsTicketRepository;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private RestTemplate restTemplate;

    @Value("${pv.rs.host}")
    private String host;

    @Value("${pv.rs.ticketType}")
    private String ticketType;

    @Value("${pv.rs.amount}")
    private Integer amount;

    @Value("${pv.rs.user.id}")
    private String userId;

    @Value("${pv.rs.user.privateKey}")
    private String userPrivateKey;

    @Value("${pv.rs.user.publicKey}")
    private String userPublicKey;

    @Value("${pv.rs.merchant.id}")
    private String merchantId;

    @Value("${pv.rs.merchant.privateKey}")
    private String merchantPrivateKey;

    @Value("${pv.rs.merchant.publicKey}")
    private String merchantPublicKey;

    public JSONObject userRegistration() {
        var headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        var userTNetString = new TNetStringBuilder(false)
                .encodeTNetString(userPublicKey)
                .toTNetArray();
        var userSignature = userSignature(userTNetString);
        var userSignatureBase64 = Base64.getEncoder().encodeToString(userSignature);

        var merchantTNetString = new TNetStringBuilder(false)
                .encodeTNetString(userSignatureBase64)
                .toTNetArray();
        var merchantSignature = merchantSignature(merchantTNetString);
        var merchantSignatureBase64 = Base64.getEncoder().encodeToString(merchantSignature);

        var json = new JSONObject();
        json.put("public_key", userPublicKey);
        json.put("user_signature", userSignatureBase64);
        json.put("merchant_id", merchantId);
        json.put("merchant_signature", merchantSignatureBase64);

        var entity = new HttpEntity<>(json.toString(), headers);

        var urlTemplate = UriComponentsBuilder
                .fromHttpUrl(host)
                .path("/")
                .path("users")
                .path("/")
                .path("register")
                .encode()
                .toUriString();

        try {
            var response = restTemplate.exchange(urlTemplate, HttpMethod.POST, entity, String.class);
            var body = StringEscapeUtils.unescapeJava(response.getBody());
            LOGGER.debug(body);
            return new JSONObject(body);
        } catch (Exception e) {
            e.printStackTrace();
            var errorJson = new JSONObject();
            errorJson.put("error", e.getMessage());
            return errorJson;
        }
    }

    public JSONObject transactionRegistration(LocalDateTime startDateTime, LocalDateTime expirationDateTime) {
        var currentDateTime = LocalDateTime.now(ZoneId.of("Europe/Riga"));

        var headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        var validFrom = Utils.localDateTimeToEpochSecond(startDateTime);
        var validTill = Utils.localDateTimeToEpochSecond(expirationDateTime);
        var originTime = Utils.localDateTimeToEpochSecond(currentDateTime);
        var merchantTime = Utils.localDateTimeToEpochSecond(currentDateTime);
        var upstreamId = "VIVI_" + Utils.localDateTimeToEpochSecond(currentDateTime);
        var originTicketTypes = new ArrayList<>();
        originTicketTypes.add(ticketType);
        originTicketTypes.add(1);

        var userTNetString = new TNetStringBuilder(true)
                .encodeTNetString(userId, originTime, originTicketTypes)
                .toTNetArray();
        var userSignature = userSignature(userTNetString);
        var userSignatureBase64 = Base64.getEncoder().encodeToString(userSignature);

        var merchantTNetString = new TNetStringBuilder(false)
                .encodeTNetString(merchantTime, upstreamId, userSignatureBase64)
                .toTNetArray();
        var merchantSignature = merchantSignature(merchantTNetString);
        var merchantSignatureBase64 = Base64.getEncoder().encodeToString(merchantSignature);

        var json = new JSONObject();
        json.put("merchant_id", merchantId);
        json.put("user_id", userId);
        json.put("amount", amount);
        json.put("valid_from", validFrom);
        json.put("valid_till", validTill);
        json.put("origin_time", originTime);
        json.put("merchant_time", merchantTime);
        json.put("upstream_id", upstreamId);
        json.put("user_signature", userSignatureBase64);
        json.put("merchant_signature", merchantSignatureBase64);
        json.put("origin_ticket_types", new TNetStringBuilder(false).encodeTNetString(originTicketTypes).toTNetString());

        var entity = new HttpEntity<>(json.toString(), headers);

        var urlTemplate = UriComponentsBuilder
                .fromHttpUrl(host)
                .path("/")
                .path("transactions")
                .path("/")
                .path("register")
                .encode()
                .toUriString();

        try {
            var response = restTemplate.exchange(urlTemplate, HttpMethod.POST, entity, String.class);
            var body = StringEscapeUtils.unescapeJava(response.getBody());
            LOGGER.debug(body);
            return new JSONObject(body);
        } catch (Exception e) {
            e.printStackTrace();
            var errorJson = new JSONObject();
            errorJson.put("error", e.getMessage());
            return errorJson;
        }
    }

    public JSONArray usersTickets(String transactionId) {
        var currentDateTime = LocalDateTime.now(ZoneId.of("Europe/Riga"));

        var timestamp = Utils.localDateTimeToEpochSecond(currentDateTime);

        var TNetString = new TNetStringBuilder(false)
                .encodeTNetString(userId, timestamp)
                .toTNetArray();
        var signature = userSignature(TNetString);
        var signatureBase64 = Base64.getUrlEncoder().withoutPadding().encodeToString(signature);

        var entity = new HttpEntity<>("", new HttpHeaders());

        var urlTemplate = UriComponentsBuilder
                .fromHttpUrl(host)
                .path("/")
                .path("users")
                .path("/")
                .path(userId)
                .path("/")
                .path("tickets")
                .queryParam("transaction_id", transactionId)
                .queryParam("signature", signatureBase64)
                .queryParam("timestamp", timestamp)
                .encode()
                .toUriString();

        try {
            var response = restTemplate.exchange(urlTemplate, HttpMethod.GET, entity, String.class);
            var body = StringEscapeUtils.unescapeJava(response.getBody());
            LOGGER.debug(body);
            return new JSONArray(body);
        } catch (Exception e) {
            e.printStackTrace();
            var errorJsonArr = new JSONArray();
            var errorJson = new JSONObject();
            errorJson.put("error", e.getMessage());
            errorJsonArr.put(errorJson);
            return errorJsonArr;
        }
    }

    public JSONObject deleteUsersTickets(String ticketId) {
        var currentDateTime = LocalDateTime.now(ZoneId.of("Europe/Riga"));

        var timestamp = Utils.localDateTimeToEpochSecond(currentDateTime);

        var TNetString = new TNetStringBuilder(false)
                .encodeTNetString(userId, timestamp)
                .toTNetArray();
        var signature = userSignature(TNetString);
        var signatureBase64 = Base64.getUrlEncoder().withoutPadding().encodeToString(signature);

        var entity = new HttpEntity<>("", new HttpHeaders());

        var urlTemplate = UriComponentsBuilder
                .fromHttpUrl(host)
                .path("/")
                .path("users")
                .path("/")
                .path(userId)
                .path("/")
                .path("tickets")
                .path("/")
                .path(ticketId)
                .queryParam("signature", signatureBase64)
                .queryParam("timestamp", timestamp)
                .encode()
                .toUriString();

        try {
            var response = restTemplate.exchange(urlTemplate, HttpMethod.DELETE, entity, String.class);
            var body = StringEscapeUtils.unescapeJava(response.getBody());
            LOGGER.debug(body);
            return new JSONObject(body);
        } catch (Exception e) {
            e.printStackTrace();
            var errorJson = new JSONObject();
            errorJson.put("error", e.getMessage());
            return errorJson;
        }
    }

    public JSONObject tripRegister(String ticketId, String vehicleNr, Boolean isExternalVehicle) {
        var currentDateTime = LocalDateTime.now(ZoneId.of("Europe/Riga"));

        if (vehicleNr.length() != 5) {
            var errorJson = new JSONObject();
            errorJson.put("error", "Neatbilstošs transporta numura garums");
            return errorJson;
        } else if (Utils.isNotNumber(vehicleNr)) {
            var errorJson = new JSONObject();
            errorJson.put("error", "Neatbilstošs simbols transporta numurā");
            return errorJson;
        } else if (Character.getNumericValue(vehicleNr.charAt(0)) == 0 || Character.getNumericValue(vehicleNr.charAt(0)) > 7) {
            var errorJson = new JSONObject();
            errorJson.put("error", "Neatbilstošs transporta numura pirmais cipars");
            return errorJson;
        } else {
            var P = Character.getNumericValue(vehicleNr.charAt(0));
            var M = Character.getNumericValue(vehicleNr.charAt(1));
            var n1 = Character.getNumericValue(vehicleNr.charAt(2));
            var n2 = Character.getNumericValue(vehicleNr.charAt(3));
            var K = Character.getNumericValue(vehicleNr.charAt(4));
            var res = (P * 8 + M * 6 + n1 * 9 + n2) % 11;
            res = res > 9 ? 1 : res;

            if (res != K) {
                var errorJson = new JSONObject();
                errorJson.put("error", "Neatbilstošs transporta numurs");
                return errorJson;
            }
        }

        var ticket = ticketRepository.findFirstByCodeOrderByStartDateTime(ticketId);
        if (ticket.isEmpty()) {
            var errorJson = new JSONObject();
            errorJson.put("error", "Biļete neeksistē");
            return errorJson;
        }

        var rsTicket = rsTicketRepository.findFirstByTicketCodeOrderByPurchasedTimeDesc(ticketId).orElseThrow(EntityNotFoundException::new);
        if (currentDateTime.isBefore(ticket.get().getStartDateTime())) {
            var errorJson = new JSONObject();
            errorJson.put("error", "Biļete vēl nav aktīva");
            return errorJson;
        } else if (ticket.get().getExpirationDateTime().isBefore(currentDateTime)) {
            if (rsTicket.getRegistrationTime() == null) {
                var errorJson = new JSONObject();
                errorJson.put("error", "Biļete vairs nav aktīva");
                return errorJson;
            } else {
                if (currentDateTime.isAfter(rsTicket.getRegistrationTime().plusSeconds(5400))) {
                    var errorJson = new JSONObject();
                    errorJson.put("error", "Biļete vairs nav aktīva");
                    return errorJson;
                }
            }
        } else if (rsTicket.getRegistrationTime() != null) {
            if (currentDateTime.isAfter(rsTicket.getRegistrationTime().plusSeconds(5400))) {
                var errorJson = new JSONObject();
                errorJson.put("error", "Biļete vairs nav aktīva");
                return errorJson;
            }
        }

        var headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        var time = Utils.localDateTimeToEpochSecond(currentDateTime);

        var TNetString = new TNetStringBuilder(false)
                .encodeTNetString(time, vehicleNr, ticketId)
                .toTNetArray();
        var signature = userSignature(TNetString);
        var signatureBase64 = Base64.getEncoder().encodeToString(signature);

        var json = new JSONObject();
        json.put("time", time);
        json.put("vehicle_nr", vehicleNr);
        json.put("is_external_vehicle", isExternalVehicle);
        json.put("ticket_id", ticketId);
        json.put("signature", signatureBase64);

        var entity = new HttpEntity<>(json.toString(), headers);

        var urlTemplate = UriComponentsBuilder
                .fromHttpUrl(host)
                .path("/")
                .path("trips")
                .path("/")
                .path("register")
                .encode()
                .toUriString();

        try {
            var response = restTemplate.exchange(urlTemplate, HttpMethod.POST, entity, String.class);
            var body = StringEscapeUtils.unescapeJava(response.getBody());
            LOGGER.debug(body);
            var responseJson = new JSONObject(body);

            if (isExternalVehicle) {
                return responseJson;
            } else {
                var regTime = responseJson.getInt("time");
                var userSignature = responseJson.getString("signature");
                if (rsTicket.getRegistrationTime() == null) {
                    rsTicket.setRegistrationTime(Utils.epochSecondToLocalDateTime(regTime));
                    rsTicketRepository.save(rsTicket);
                }

                var tripJson = new JSONObject();
                tripJson.put("user_id", userId);
                tripJson.put("ticket_id", ticketId);
                tripJson.put("ticket_type_id", rsTicket.getTicketTypeId());
                tripJson.put("purchased_time", rsTicket.getPurchasedTime());
                tripJson.put("ticket_batch_number", rsTicket.getTicketBatchNumber());
                tripJson.put("reg_time", regTime);
                tripJson.put("ticket_signature", rsTicket.getTicketSignature());
                tripJson.put("vehicle_number", vehicleNr);
                tripJson.put("user_signature", userSignature);

                return tripJson;
            }
        } catch (Exception e) {
            e.printStackTrace();
            var errorJson = new JSONObject();
            errorJson.put("error", e.getMessage());
            return errorJson;
        }
    }

    private byte[] userSignature(String message) {
        try {
            // Decode the Base64 encoded key
            var privateKeyBytes = Base64.getDecoder().decode(userPrivateKey);

            // Create PrivateKey from the byte array
            var privateKeySpec = new PKCS8EncodedKeySpec(privateKeyBytes);
            var keyFactory = KeyFactory.getInstance("Ed25519");
            var privateKey = keyFactory.generatePrivate(privateKeySpec);

            // Message to be signed
            var messageBytes = message.getBytes();

            // Sign the message
            var signature = Signature.getInstance("EdDSA");
            signature.initSign(privateKey);
            signature.update(messageBytes);
            return signature.sign();
        } catch (Exception e) {
            throw new RuntimeException();
        }
    }

    private byte[] merchantSignature(String message) {
        try {
            // Decode the Base64 encoded key
            var privateKeyBytes = Base64.getDecoder().decode(merchantPrivateKey);

            // Create PrivateKey from the byte array
            var privateKeySpec = new PKCS8EncodedKeySpec(privateKeyBytes);
            var keyFactory = KeyFactory.getInstance("Ed25519");
            var privateKey = keyFactory.generatePrivate(privateKeySpec);

            // Message to be signed
            var messageBytes = message.getBytes();

            // Sign the message
            var signature = Signature.getInstance("EdDSA");
            signature.initSign(privateKey);
            signature.update(messageBytes);
            return signature.sign();
        } catch (Exception e) {
            throw new RuntimeException();
        }
    }

}
