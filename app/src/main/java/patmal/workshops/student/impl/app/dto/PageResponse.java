package patmal.workshops.student.impl.app.dto;

import java.util.List;

/** The envelope of every list. */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    /**
     * All the elements as one page. This is what Part I of the exercise allows; real paging and sorting come with
     * the database in Part II, and until then the parameters page, size and sort are ignored.
     */
    public static <T> PageResponse<T> ofAll(List<T> content) {
        return new PageResponse<>(content, 0, content.size(), content.size(), content.isEmpty() ? 0 : 1);
    }
}
