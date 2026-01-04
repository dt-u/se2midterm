package hanu.fit.se2.Service;




import hanu.fit.se2.model.User.User;
import hanu.fit.se2.exception.UserNotFoundException;


import hanu.fit.se2.repository.UserRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;


import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Service
public class UserService {
    @Autowired
    UserRepository userRepository;
    @Autowired
    PasswordEncoder passwordEncoder;


    private ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);


    public void updateResetPasswordToken(String token, String email) throws UserNotFoundException {
        Optional<User> userOptional = userRepository.findByEmail(email);
        if (userOptional.isPresent()) {
            User user = userOptional.get();
            user.setResetPasswordToken(token);
            userRepository.save(user);
        } else {
            throw new UserNotFoundException("Could not find any user with the email " + email);
        }
        scheduler.schedule(() -> {
            Optional<User> userToUpdateOptional = userRepository.findByEmail(email);
            if (userToUpdateOptional.isPresent()) {
                User userToUpdate = userToUpdateOptional.get();
                if (token.equals(userToUpdate.getResetPasswordToken())) {
                    userToUpdate.setResetPasswordToken(null);
                    userRepository.save(userToUpdate);
                }
            }
        }, 5, TimeUnit.MINUTES);
    }

    public User getByResetPasswordToken(String token) {
        return userRepository.findByResetPasswordToken(token);
    }

    public void updatePassword(User user, String newPassword) {

        String encodedPassword = passwordEncoder.encode(newPassword);
        user.setPassword(encodedPassword);
        user.setResetPasswordToken(null);
        userRepository.save(user);
    }
    public User findByUsername(String username) {
        return userRepository.findByUsername(username).orElse(null);
    }


    public Page<User> getPaginatedUser(Pageable pageable) {
        return userRepository.findAll(pageable);
    }

    public Page<User> searchUsers(String query, int page, int size, Sort sort) {
        Pageable pageable = PageRequest.of(page, size, sort);
        return userRepository.findByUsernameContainingIgnoreCaseOrEmailContainingIgnoreCase(query, query, pageable);
    }

    // Add this overloaded method to maintain backward compatibility
    public Page<User> searchUsers(String query, int page, int size) {
        return searchUsers(query, page, size, Sort.unsorted());
    }
}
