package edu.sst.independentmakersmarketplace;

import org.springframework.boot.SpringApplication;

public class TestIndependentMakersMarketplaceApplication {

	public static void main(String[] args) {
		SpringApplication.from(IndependentMakersMarketplaceApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
