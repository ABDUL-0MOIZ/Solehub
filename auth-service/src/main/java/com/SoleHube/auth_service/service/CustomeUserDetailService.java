package com.SoleHube.auth_service.service;

import com.SoleHube.auth_service.Model.User;
import com.SoleHube.auth_service.Repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CustomeUserDetailService implements UserDetailsService {
  private final UserRepository userRepository;

  public CustomeUserDetailService(UserRepository userRepository){
      this.userRepository=userRepository;
  }
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
              User u=userRepository.findByEmail(username).orElseThrow(()->
                  new RuntimeException("User Not Found")
              );
  return org.springframework.security.core.userdetails.User.builder().username(u.getEmail()).password(u.getPassword()).authorities(u.getRole().toString()).build();
  }
}
