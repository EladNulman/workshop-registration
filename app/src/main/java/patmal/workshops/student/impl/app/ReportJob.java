package patmal.workshops.student.impl.app;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import patmal.workshops.api.logic.WorkshopSystem;

/** Bonus: writes a line about the content of the system to the log, every 30 seconds. */
@Component
class ReportJob {
    private static final Logger LOGGER = LogManager.getLogger(ReportJob.class);

    private final WorkshopSystem system;

    @Autowired
    ReportJob(WorkshopSystem system) {
        this.system = system;
    }

    /** Spring calls it on a thread of its own. The lock makes all the numbers belong to the same moment. */
    @Scheduled(fixedRateString = "${report.interval:30s}")
    void report() {
        synchronized (system) {
            LOGGER.info("Report: {} instructors, {} workshops, {} teams, {} students ({} of them free)",
                    system.getInstructors().size(), system.getWorkshops().size(), system.getTeams().size(),
                    system.getStudents().size(), system.getFreeStudents().size());
        }
    }
}
