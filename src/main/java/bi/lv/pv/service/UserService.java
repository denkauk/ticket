package bi.lv.pv.service;

import bi.lv.pv.model.User;
import bi.lv.pv.repository.UserRepository;
import com.google.common.collect.ImmutableMap;
import jakarta.persistence.EntityNotFoundException;
import org.apache.commons.lang3.RandomStringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Optional;

@Service
public class UserService extends BaseService<User, UserRepository> implements UserDetailsService {

    @Autowired
    private PasswordEncoder passwordEncoder;

    public UserService(){
        super(User.class, new ImmutableMap.Builder<String, SearchMapping<User>>()
                .put("id", value -> (p, cq, cb) -> cb.equal(p.get("id"), Long.valueOf(value)))
                .put("firstName", value -> (p, cq, cb) -> cb.like(cb.lower(p.get("firstName")), "%" + value.toLowerCase() + "%"))
                .put("lastName", value -> (p, cq, cb) -> cb.like(cb.lower(p.get("lastName")), "%" + value.toLowerCase() + "%"))
                .put("email", value -> (p, cq, cb) -> cb.like(cb.lower(p.get("email")), "%" + value.toLowerCase() + "%"))
                .put("role", value -> (p, cq, cb) -> cb.equal(p.get("role").get("id"), Long.valueOf(value)))
                .build());
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        var user = findByEmail(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        if (user.getIsBlocked()) {
            throw new LockedException("Lietotājs ir bloķēts");
        }
        return user;
    }

    public Optional<User> findByEmail(String email) {
        return repository.findByEmail(email);
    }

    public String resetPassword(String userName){
        final String token = RandomStringUtils.randomAlphabetic(30);
        updateResetPasswordToken(token, userName);

        return token;
    }

    @Transactional
    public void updateResetPasswordToken(String token, String userContact) throws UsernameNotFoundException {
        User user = findByEmail(userContact).orElseThrow(() -> new UsernameNotFoundException("User not found"));
        user.setResetPasswordToken(token);
        repository.save(user);
    }

    public Optional<User> findByResetPasswordToken(String token) {
        return repository.findByResetPasswordToken(token);
    }

    public void updatePassword(User user, String newPassword) {
        String encodedPassword = passwordEncoder.encode(newPassword);
        user.setPassword(encodedPassword);

        user.setResetPasswordToken(null);
        repository.save(user);
    }

    public Iterable<User> list(final Pageable pageable){
        return repository.findAll(null, pageable);
    }

    public Iterable<User> list(final Map<String, String> search, Pageable pageable) {
        var spec = searchToSpec(search);
        return repository.findAll(spec.and((Specification<User>) (r, q, cb) -> cb.greaterThan(r.get("id"), 0)), pageable);
    }

    @Transactional(readOnly = true)
    public User get(final Long id) {
        return getOptional(id)
                .orElseThrow(() -> new EntityNotFoundException(String.format("%s with id=%d not found", User.class.getName(), id)));
    }

    @Transactional(readOnly = true)
    public Optional<User> getOptional(final Long id) {
        return repository.findById(id);
    }

    @Transactional
    public void update(Long id, User entity) {
        Optional<User> userOptional = repository.findById(id);
        userOptional.ifPresent(user -> entity.setPassword(user.getPassword()));
        repository.save(entity);
    }

    @Transactional
    public void add(User user) {
        var encodedPassword = passwordEncoder.encode(user.getPassword());
        user.setPassword(encodedPassword);
        repository.save(user);
    }

    @Transactional(readOnly = false)
    public void delete(final Long id) {
        repository.deleteById(id);
    }
}
