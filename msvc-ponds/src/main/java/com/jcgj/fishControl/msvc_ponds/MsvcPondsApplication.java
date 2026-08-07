package com.jcgj.fishControl.msvc_ponds;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class MsvcPondsApplication {

	public static void main(String[] args) {
		SpringApplication.run(MsvcPondsApplication.class, args);
	}

}
