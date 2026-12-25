package patmal.workshops.student.impl.logic;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

/**
 * The Java configuration of the logic: {@code @ComponentScan} makes the container look for the classes marked
 * {@code @Component} / {@code @Repository} in this package - the facade, the managers and the repository.
 * <p>
 * It is used in two ways: the server (the app module) finds it when Spring Boot scans our packages, and the bridge
 * (WorkshopSystemFactory) starts a container of its own from it.
 * <p>
 * There is no {@code @PropertySource} here any more: Spring Boot loads application.properties of the app module by
 * itself. The bridge has no such file, and works with the defaults of the {@code @Value} expressions.
 */
@Configuration
@ComponentScan("patmal.workshops.student.impl.logic")
public class WorkshopSystemConfig {
}
