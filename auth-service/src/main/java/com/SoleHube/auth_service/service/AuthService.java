package com.SoleHube.auth_service.service;

import com.SoleHube.auth_service.Repository.UserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
private final UserRepository userRepo;
private final jwtService jwtservice;
private final PasswordEncoder passwordEncoder;
private AuthenticationManager authenticationManager;
public AuthService(jwtService jwtservice,AuthenticationManager authenticationManager,UserRepository userRepository,PasswordEncoder passwordEncoder){
    this.passwordEncoder=passwordEncoder;
    this.authenticationManager=authenticationManager;
    this.userRepo=userRepository;
    this.jwtservice=jwtservice;
}
public String login(String username,String psd){

  Authentication authentication= authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(username,psd));
    UserDetails userDetails= (UserDetails) authentication.getPrincipal();
    if(userDetails==null){
throw new RuntimeException("UserName or Password is Incorrect!");

    }
    return jwtservice.junrateJwts(userDetails);
}
}
