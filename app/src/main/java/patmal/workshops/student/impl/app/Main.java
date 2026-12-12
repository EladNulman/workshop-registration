package patmal.workshops.student.impl.app;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.BeansException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import patmal.workshops.api.logic.WorkshopSystem;
import patmal.workshops.api.model.Instructor;
import patmal.workshops.api.model.Student;
import patmal.workshops.api.model.Workshop;
import patmal.workshops.student.impl.logic.WorkshopSystemConfig;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * workshop-cli: a small command line application that shows the system at work.
 * <p>
 * It starts the Spring container, takes the {@link WorkshopSystem} from it, fills it with demo data, and exports
 * the data to three JSON files in the current folder: instructors.json, students.json and teams.json.
 * <p>
 * The students are not created in the code - they are imported from a CSV file:
 * <pre>
 * java -jar workshop-cli.jar                 uses the students.csv that is packed inside the jar
 * java -jar workshop-cli.jar my-students.csv uses the given file
 * </pre>
 */
public class Main {
    private static final Logger LOGGER = LogManager.getLogger(Main.class);

    /** The demo students file. It is in src/main/resources, so Maven packs it into the jar. */
    private static final String DEFAULT_STUDENTS_RESOURCE = "/students.csv";

    public static void main(String[] args) {
        try {
            run(args);
        } catch (BeansException e) {
            // The container could not start - for example, settings that make no sense. Spring wraps the original
            // exception in a few layers of its own; the "most specific cause" is the original one, with the reason.
            LOGGER.error("workshop-cli failed, the container could not start: {}", e.getMostSpecificCause().getMessage());
            System.exit(1); // a non-zero exit code tells whoever ran us that something went wrong
        } catch (RuntimeException e) {
            // For example: the CSV file does not exist, or one of its lines was rejected.
            LOGGER.error("workshop-cli failed: {}", e.getMessage());
            System.exit(1);
        }
    }

    private static void run(String[] args) {
        File studentsFile = chooseStudentsFile(args);

        // The Spring container, built from our configuration class: it creates all the beans (the repository,
        // the managers and the facade), connects them, and reads the settings.
        // try-with-resources closes the container at the end of the block - also when an exception is thrown.
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(WorkshopSystemConfig.class)) {
            // We ask for the API type; the container finds the one bean that implements it - our facade.
            WorkshopSystem system = context.getBean(WorkshopSystem.class);
            runDemo(system, studentsFile);
        }
    }

    /** Fills the system with the demo data, and exports it. */
    private static void runDemo(WorkshopSystem system, File studentsFile) {
        // Instructors and workshops. Dana teaches two workshops (Web has no team, so the exports show
        // an empty list of teams), and Yossi teaches Databases. A team can register only to a workshop
        // that has an instructor, so every workshop here gets one.
        Instructor dana = system.createInstructor("i1", "Dana Levi", "dana.levi@univ.edu");
        Instructor yossi = system.createInstructor("i2", "Yossi Mizrahi", "yossi.mizrahi@univ.edu");
        Workshop java = system.createWorkshop("Java Workshop", "Object oriented programming with Java");
        Workshop web = system.createWorkshop("Web Workshop", "Building web applications");
        Workshop databases = system.createWorkshop("Databases Workshop", "Storing data in a database");
        system.associateWorkshopWithInstructor(dana, java);
        system.associateWorkshopWithInstructor(dana, web);
        system.associateWorkshopWithInstructor(yossi, databases);

        // Students: from the CSV file.
        LOGGER.info("Importing the students from {}", studentsFile.getAbsolutePath());
        List<Student> students = system.importStudentDataFromFile(studentsFile);

        // Teams: built by the position of the students in the file, so they work with any file.
        // The first two students are team Alpha, the next three are team Beta, and everybody after them stays free.
        // (The numbers below are positions in the list of imported students, not the limits of the settings.)
        createTeam(system, "Alpha", java, students, 0, 2);
        createTeam(system, "Beta", databases, students, 2, 5);

        LOGGER.info("The system holds {} instructors, {} workshops, {} students ({} of them free) and {} teams",
                system.getInstructors().size(), system.getWorkshops().size(), system.getStudents().size(),
                system.getFreeStudents().size(), system.getTeams().size());

        // The three exports, into the current folder (a file name without a folder is relative to it).
        system.exportInstructorsDataToJson(new File("instructors.json"));
        system.exportStudentsDataToJson(new File("students.json"));
        system.exportTeamsDataToJson(new File("teams.json"));
        LOGGER.info("Done. The JSON files are in {}", new File("").getAbsolutePath());
    }

    /** The CSV file given as the first program argument, or - without arguments - the demo file from the jar. */
    private static File chooseStudentsFile(String[] args) {
        if (args.length > 0) {
            return new File(args[0]);
        }
        return copyDefaultStudentsToTempFile();
    }

    /**
     * The import method needs a real {@link File}, but a resource inside a jar is not a file on the disk.
     * So the resource is copied to a temporary file, and that file is imported.
     */
    private static File copyDefaultStudentsToTempFile() {
        try (InputStream resource = Main.class.getResourceAsStream(DEFAULT_STUDENTS_RESOURCE)) {
            if (resource == null) {
                throw new IllegalStateException("The resource " + DEFAULT_STUDENTS_RESOURCE + " is missing");
            }
            Path tempFile = Files.createTempFile("students", ".csv");
            tempFile.toFile().deleteOnExit(); // the temporary copy is removed when the program ends
            Files.copy(resource, tempFile, StandardCopyOption.REPLACE_EXISTING);
            return tempFile.toFile();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot prepare the demo students file", e);
        }
    }

    /**
     * Creates a team from the students at the positions {@code from} (inclusive) to {@code to} (exclusive).
     * When the file has fewer students than that, or the system rejects the team (for example, it is bigger than
     * the setting team.max-students allows), the team is skipped instead of failing the whole demo.
     */
    private static void createTeam(WorkshopSystem system, String name, Workshop workshop,
                                   List<Student> students, int from, int to) {
        if (students.size() < to) {
            LOGGER.warn("Team {} was not created: it needs {} students but the file has only {}",
                    name, to, students.size());
            return;
        }
        List<String> memberIds = new ArrayList<>();
        for (Student student : students.subList(from, to)) {
            memberIds.add(student.getId());
        }
        try {
            system.createTeam(name, workshop, memberIds);
        } catch (IllegalArgumentException e) {
            LOGGER.warn("Team {} was not created: {}", name, e.getMessage());
        }
    }
}
