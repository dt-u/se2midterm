package hanu.fit.se2.controller;

import hanu.fit.se2.Service.UserService;
import hanu.fit.se2.constant.RoleName;
import hanu.fit.se2.model.User.User;
import org.hashids.Hashids;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.security.Principal;

@ControllerAdvice
public class GlobalUserAttributes {
    @Autowired
    private UserService userService;
    @Autowired
    private Hashids hashids;

    @ModelAttribute
    public void addUserAttributes(Model model, Principal principal) {
        // Always set isAdmin to false by default
        boolean isAdmin = false;

        if (principal != null) {
            User user = userService.findByUsername(principal.getName());
            if (user != null) {
                String name = user.getUsername();
                RoleName roleName = user.getRole().getName();
                isAdmin = roleName == RoleName.ROLE_ADMIN;
                model.addAttribute("userId", user.getId());
                model.addAttribute("avatar", user.getAvatar());
                model.addAttribute("email", user.getEmail());
                model.addAttribute("name", name);
                model.addAttribute("encodedId", hashids.encode(user.getId()));
            }
        }

        // Always add isAdmin attribute, regardless of authentication status
        model.addAttribute("isAdmin", isAdmin);
    }
}

