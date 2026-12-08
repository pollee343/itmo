package app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = {"config", "controllers", "services", "clients", "exception"})
public class Serv2Application {

    public static void main(String[] args) {
        SpringApplication.run(Serv2Application.class, args);
    }
}
