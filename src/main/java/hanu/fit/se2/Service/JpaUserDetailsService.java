package hanu.fit.se2.Service;

import hanu.fit.se2.model.User.MyUserDetail;


import hanu.fit.se2.model.User.User;
import hanu.fit.se2.repository.UserRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Optional;

@Service
public class JpaUserDetailsService implements UserDetailsService {

    @Autowired
    private UserRepository userRepo;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userRepo.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        if (Boolean.FALSE.equals(user.getStatus())) {
            throw new DisabledException("Your account is inactive. Please contact support.");
        }

        GrantedAuthority authority = new SimpleGrantedAuthority(user.getRole().getName().name());

        return new org.springframework.security.core.userdetails.User(
                user.getUsername(),
                user.getPassword(),
                Collections.singletonList(authority)
        );
    }
    public UserDetails loadUserById(Long id) throws UsernameNotFoundException {
        Optional<User> user = userRepo.findById(id);
        if (user.isPresent()) {
            return new MyUserDetail(user.get());
        } else {
            throw new UsernameNotFoundException("Admin not found: " + id);
        }
    }

}
