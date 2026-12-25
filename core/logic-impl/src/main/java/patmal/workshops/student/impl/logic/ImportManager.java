package patmal.workshops.student.impl.logic;

import org.apache.commons.csv.CSVException;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import patmal.workshops.api.model.Student;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * The import manager: registers students from a CSV file, with the commons-csv library.
 * <p>
 * The file is UTF-8 text. Its first line is the header {@code id,name,email}, and every other line is one student.
 * The library takes care of the CSV details: quoted values (a name with a comma), empty lines and line endings.
 */
@Component
final class ImportManager {
    private static final Logger LOGGER = LogManager.getLogger(ImportManager.class);

    /** The first line of the file must hold exactly these names, in this order. */
    private static final List<String> HEADER = List.of("id", "name", "email");

    /**
     * The "byte order mark": an invisible character that some programs (Excel, Notepad) write at the very
     * beginning of a UTF-8 file. It is not part of the data.
     */
    private static final char BYTE_ORDER_MARK = '\uFEFF';

    private final StudentManager students;

    /** The container passes in the student manager bean: every line is registered through it. */
    @Autowired
    ImportManager(StudentManager students) {
        this.students = students;
    }

    /**
     * Reads the file line by line and registers each line exactly as {@code createStudent} would.
     * <p>
     * The import stops at the first line that is rejected (a wrong number of values, an existing id,
     * an invalid e-mail, broken CSV syntax...) with an {@link IllegalArgumentException}. The students of the lines before it
     * stay registered - that is the required behavior, and it is why each line is registered as soon as it is read.
     *
     * @return the students that were registered, in the order of the file
     * @throws UncheckedIOException when the file cannot be read (for example, it does not exist)
     */
    List<Student> importStudents(File source) {
        Validation.requireNonNull(source, "source file");
        List<Student> imported = new ArrayList<>();

        // try-with-resources: the file is closed when the block ends, also when an exception is thrown.
        try (BufferedReader reader = Files.newBufferedReader(source.toPath(), StandardCharsets.UTF_8)) {
            skipByteOrderMark(reader);
            CSVParser parser = CSVFormat.DEFAULT.parse(reader);

            // A record is one line of the file, already split into its values. Empty lines are skipped.
            Iterator<CSVRecord> records = parser.iterator();

            // The first record must be the header. A file without any line fails here too.
            if (!records.hasNext() || !HEADER.equals(records.next().toList())) {
                throw Validation.rejected(new InvalidRequestException("The first line of the file must be the header id,name,email"));
            }

            while (records.hasNext()) {
                CSVRecord record = records.next();
                if (record.size() != HEADER.size()) {
                    throw Validation.rejected(new InvalidRequestException("Record " + record.getRecordNumber()
                            + " of the file must have " + HEADER.size() + " values but has " + record.size()));
                }
                // The same method that createStudent uses, so exactly the same rules apply.
                // If it rejects the line, its exception stops the import right here.
                imported.add(students.create(record.get(0), record.get(1), record.get(2)));
            }
        } catch (UncheckedIOException e) {
            // The library reads the file while we loop over the records, and reports a problem
            // it meets on the way as an UncheckedIOException. There are two different cases:
            if (e.getCause() instanceof CSVException) {
                // The file was read, but a line is not valid CSV (for example a quote that is never closed).
                // That is a rejected line, like any other line with wrong content.
                throw Validation.rejected(new InvalidRequestException("Invalid CSV: " + e.getCause().getMessage()));
            }
            // The file itself could not be read (for example it is not UTF-8 text).
            throw new UncheckedIOException("Cannot read the file " + source, e.getCause());
        } catch (IOException e) {
            // The file could not be opened (for example it does not exist). The API has no checked
            // exception, so the IOException is wrapped in the unchecked one.
            throw new UncheckedIOException("Cannot read the file " + source, e);
        }

        LOGGER.info("Imported {} students from {}", imported.size(), source.getAbsolutePath());
        return imported;
    }

    /**
     * Without this, a file saved by Excel as "CSV UTF-8" would be rejected: its first value would be
     * the byte order mark followed by "id", which is not equal to "id".
     */
    private static void skipByteOrderMark(BufferedReader reader) throws IOException {
        reader.mark(1); // remember this position, so that we can come back to it
        if (reader.read() != BYTE_ORDER_MARK) {
            reader.reset(); // the first character is real data (or the file is empty): go back
        }
    }
}
