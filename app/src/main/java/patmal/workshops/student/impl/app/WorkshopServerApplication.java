package patmal.workshops.student.impl.app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * The server. {@code @SpringBootApplication} switches on the auto-configuration (the web server, JSON, validation,
 * Actuator...) and the component scan. By default only the package of this class is scanned, so the base package is
 * given explicitly: the managers and the facade are in {@code patmal.workshops.student.impl.logic}.
 */
@SpringBootApplication(scanBasePackages = "patmal.workshops.student.impl")
public class WorkshopServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(WorkshopServerApplication.class, args);
    }
}
