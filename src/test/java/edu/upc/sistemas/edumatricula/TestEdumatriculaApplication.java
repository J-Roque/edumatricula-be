package edu.upc.sistemas.edumatricula;

import org.springframework.boot.SpringApplication;

public class TestEdumatriculaApplication {

	public static void main(String[] args) {
		SpringApplication.from(EdumatriculaApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
