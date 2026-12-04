package com.ece354.projectmanager.service;

import com.ece354.projectmanager.controller.WorkspaceController;
import com.ece354.projectmanager.model.Project;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.CronExpression;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Each test gets its own empty temporary folder, so the real workspace data is never touched.
class BackupTest {

    @TempDir
    Path folder;

    @Test
    @DisplayName("NFR-5: a backup makes a dated copy of all the saved data")
    void backupMakesDatedCopy() throws Exception {
        Path dataFile = folder.resolve("workspace.json");
        ProjectService service = new ProjectService(dataFile.toString(), "Diego,Alex");

        service.backup();

        Path backup = folder.resolve("backup-" + LocalDate.now() + "-workspace.json");
        assertTrue(Files.exists(backup), "expected " + backup.getFileName());
        assertArrayEquals(Files.readAllBytes(dataFile), Files.readAllBytes(backup));
    }

    @Test
    @DisplayName("NFR-5: the backup can be loaded back with the same projects and tasks")
    void backupRestoresSameProjects() throws Exception {
        ProjectService original = new ProjectService(folder.resolve("workspace.json").toString(), "Diego,Alex");
        original.backup();

        Path backup = folder.resolve("backup-" + LocalDate.now() + "-workspace.json");
        ProjectService restored = new ProjectService(backup.toString(), "Diego,Alex");

        assertEquals(original.snapshot(), restored.snapshot());
        List<String> names = restored.getProjects().stream().map(Project::getName).toList();
        assertEquals(original.getProjects().stream().map(Project::getName).toList(), names);
    }

    @Test
    @DisplayName("NFR-5: the backup is scheduled to run once a day")
    void backupRunsOnceADay() throws Exception {
        assertNotNull(WorkspaceController.class.getAnnotation(EnableScheduling.class),
                "scheduling must be turned on for the backup to run");

        Scheduled schedule = WorkspaceController.class.getMethod("backup").getAnnotation(Scheduled.class);
        assertNotNull(schedule, "backup() must be scheduled");

        // The next two runs after any time should be exactly one day apart.
        CronExpression cron = CronExpression.parse(schedule.cron());
        LocalDateTime first = cron.next(LocalDateTime.of(2026, 12, 3, 12, 0));
        LocalDateTime second = cron.next(first);
        assertEquals(first.plusDays(1), second);
    }
}
