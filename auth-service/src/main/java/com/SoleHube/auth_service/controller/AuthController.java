package com.SoleHube.auth_service.controller;

import com.SoleHube.auth_service.Model.Role;
import com.SoleHube.auth_service.Model.User;
import com.SoleHube.auth_service.Repository.UserRepository;
import com.SoleHube.auth_service.dto.LoginRequest;
import com.SoleHube.auth_service.dto.RegisterRequest;
import com.SoleHube.auth_service.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
public class AuthController {
 private final AuthService authService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthController(
            UserRepository userRepository,AuthService authService,
            PasswordEncoder passwordEncoder) {
this.authService=authService;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody @Valid RegisterRequest request) {

        if (userRepository.existsByEmail(request.email())) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body("Email already exists");
        }

        User user = new User();

        user.setEmail(request.email());
user.setUserName(request.userName());
        user.setPassword(
                passwordEncoder.encode(request.password())
        );

        user.setRole(Role.USER);

        userRepository.save(user);

        return ResponseEntity.status(HttpStatus.CREATED).body("Registration successful");
    }
    @PostMapping({"/login", "/Login"})
    public ResponseEntity<?> login(@RequestBody @Valid LoginRequest loginRequest){
String jwt=authService.login(loginRequest.email(),loginRequest.password());
    return new ResponseEntity<>("JWT Token: "+jwt, HttpStatus.OK);
    }
}
