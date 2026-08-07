package com.jcgj.fishControl.msvc_pond_register;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class MsvcPondRegistersApplication {

	public static void main(String[] args) {
		SpringApplication.run(MsvcPondRegistersApplication.class, args);
	}

}
