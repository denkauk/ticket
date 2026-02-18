package bi.lv.pv.service;

import bi.lv.pv.model.RestUserAuthorization;
import bi.lv.pv.repository.RestUserAuthorizationRepository;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class RestUserAuthorizationService extends BaseService<RestUserAuthorization, RestUserAuthorizationRepository>{

    public RestUserAuthorizationService(){
        super(RestUserAuthorization.class, null);
    }

    public Optional<RestUserAuthorization> getByAccountId(String accountId){
        return repository.findByAccountId(accountId);
    }
}
