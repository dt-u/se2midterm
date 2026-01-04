package hanu.fit.se2.dto;

import hanu.fit.se2.model.User.Role;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class UserDTO {
    private Long id;
    private String encodedId;
    private String username;
    private String password;
    private String name;
    private String email;
    private String avatar;
    private String tel;
    private Boolean status;
    private Role role;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
