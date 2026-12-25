package patmal.workshops.student.impl.app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * The server. {@code @SpringBootApplication} switches on the auto-configuration (the web server, JSON, validation,
 * Actuator...) and the component scan. By default only the package of this class is scanned, so the base package is
 * given explicitly: the managers and the facade are in {@code patmal.workshops.student.impl.logic}.
 * <p>
 * {@code @EnableScheduling} is what makes the {@code @Scheduled} method of {@link ReportJob} run.
 */
@SpringBootApplication(scanBasePackages = "patmal.workshops.student.impl")
@EnableScheduling
public class WorkshopServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(WorkshopServerApplication.class, args);
    }
}
