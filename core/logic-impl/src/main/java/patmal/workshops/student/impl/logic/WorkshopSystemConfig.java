package patmal.workshops.student.impl.logic;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;

/**
 * The Java configuration of the Spring container: it tells the container how the system is built.
 * <p>
 * Whoever needs a system starts a container from this class -
 * {@code new AnnotationConfigApplicationContext(WorkshopSystemConfig.class)} - and asks it for the
 * {@code WorkshopSystem} bean. This is what the application (Main) and the bridge (WorkshopSystemFactory) do.
 * <ul>
 *   <li>{@code @ComponentScan}: the container looks for the classes marked {@code @Component} /
 *       {@code @Repository} in this package only - the package of the logic. All our beans are here, and the
 *       model classes (other package) are plain objects, not beans.</li>
 *   <li>{@code @PropertySource}: the settings file application.properties (in src/main/resources, so it is at
 *       the root of the class path) is loaded into the environment of the container, where {@code @Value}
 *       finds its values.</li>
 * </ul>
 * This is the only public class of the package: the beans of the package are created by the container, never with new.
 */
@Configuration
@ComponentScan("patmal.workshops.student.impl.logic")
@PropertySource("classpath:application.properties")
public class WorkshopSystemConfig {
}
