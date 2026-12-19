package com.miniexchange.api;

import org.springframework.boot.SpringApplication;

public class TestMiniexchangeApiApplication {

	public static void main(String[] args) {
		SpringApplication.from(MiniexchangeApiApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
