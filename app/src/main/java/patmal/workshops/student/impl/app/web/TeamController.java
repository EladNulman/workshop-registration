package patmal.workshops.student.impl.app.web;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import patmal.workshops.api.logic.WorkshopSystem;
import patmal.workshops.api.model.Team;
import patmal.workshops.student.impl.app.dto.DtoMapper;
import patmal.workshops.student.impl.app.dto.PageResponse;
import patmal.workshops.student.impl.app.dto.TeamCreateRequest;
import patmal.workshops.student.impl.app.dto.TeamResponse;

/** /api/teams. About the lock, see {@link InstructorController}. */
@RestController
@RequestMapping("/api/teams")
class TeamController {
    private final WorkshopSystem system;
    private final Finder finder;
    private final DtoMapper mapper;

    @Autowired
    TeamController(WorkshopSystem system, Finder finder, DtoMapper mapper) {
        this.system = system;
        this.finder = finder;
        this.mapper = mapper;
    }

    @PostMapping
    ResponseEntity<TeamResponse> create(@Valid @RequestBody TeamCreateRequest request) {
        synchronized (system) {
            Team team = system.createTeam(request.name(), finder.workshop(request.workshopId()), request.studentIds());
            return Responses.created(team.getId(), mapper.toResponse(team));
        }
    }

    @GetMapping
    PageResponse<TeamResponse> list() {
        synchronized (system) {
            return PageResponse.ofAll(system.getTeams().stream().map(mapper::toResponse).toList());
        }
    }

    @GetMapping("/{id}")
    TeamResponse get(@PathVariable Integer id) {
        synchronized (system) {
            return mapper.toResponse(finder.team(id));
        }
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Integer id) {
        system.deleteTeam(id);
    }
}
