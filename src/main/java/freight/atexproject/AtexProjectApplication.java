package freight.atexproject;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.web.config.EnableSpringDataWebSupport;

@SpringBootApplication
@EnableSpringDataWebSupport(pageSerializationMode = EnableSpringDataWebSupport.PageSerializationMode.VIA_DTO)

public class AtexProjectApplication {

    public static void main(String[] args) {
        System.out.println("APP STARTING...");
        SpringApplication.run(AtexProjectApplication.class, args);
    }

}
