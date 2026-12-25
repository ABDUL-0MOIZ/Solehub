package com.SoleHube.auth_service.config;

import com.SoleHube.auth_service.service.CustomeUserDetailService;
import com.SoleHube.auth_service.service.jwtService;
import org.springframework.security.oauth2.jwt.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
@Component
@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {
  private jwtService jwtservice;
  private CustomeUserDetailService userDetailService;
  public JwtAuthenticationFilter(jwtService jwtservice,CustomeUserDetailService userDetailService){
      this.jwtservice=jwtservice;
      this.userDetailService=userDetailService;
  }
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        String header=request.getHeader("Authorization");
        if(header==null|| !header.startsWith("Bearer ")){
            filterChain.doFilter(request,response);
        return;
        }
        try{
            String token =header.substring(7);
            String email= jwtservice.extractEmail(token);
            if(!email.isBlank() && SecurityContextHolder.getContext().getAuthentication()==null){

                UserDetails user=userDetailService.loadUserByUsername(email);
                if(jwtservice.isValid(token,user)){
                    UsernamePasswordAuthenticationToken authenticationToken=new UsernamePasswordAuthenticationToken(user,null,user.getAuthorities());
               authenticationToken.setDetails(
                       new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authenticationToken);

                }
            }


        }
        catch (JwtException e){
            log.warn("Rejected invalid JWT: {}", e.getMessage());
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid or expired token");
            return;
        }
        finally {
            log.info("Bearer is SuccessFully executed");
        }
        filterChain.doFilter(request,response);
    }
}
