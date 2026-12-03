package lat.soulware.sgt;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SgtApplication {
    public static void main(String[] args) {
        SpringApplication.run(SgtApplication.class, args);
    }
}
