package com.SoleHube.auth_service.Model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
@Data
@Document(collection = "User")
public class User {
    @Id
    private String id;

    private String email;
    private String userName;
    private String password;
    private Role role;
}
