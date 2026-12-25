package com.SoleHube.auth_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class AuthServiceApplication {

	public static void main(String[] args) {
        System.out.println(
                "Working Directory: " +
                        System.getProperty("user.dir")
        );

        System.out.println(
                "Public Key Exists: " +
                        new java.io.File("../public.pem").exists()
        );


        SpringApplication.run(AuthServiceApplication.class, args);
	}

}
