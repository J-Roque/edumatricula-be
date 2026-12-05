package edu.upc.sistemas.edumatricula;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class EdumatriculaApplication {

	public static void main(String[] args) {
		SpringApplication.run(EdumatriculaApplication.class, args);
	}

}
