package com.ece354.projectmanager.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ProjectTest {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("MM-dd-yyyy");

    private Manager manager;
    private TeamMember diego;
    private TeamMember alex;

    @BeforeEach
    void setUp() {
        manager = new Manager("Ethan_mgr", "");
        diego = new TeamMember("Diego", "");
        alex = new TeamMember("Alex", "");
    }

    // Dates relative to today, so late/not-late results don't change depending on when the tests run.
    private static String daysFromToday(int days) {
        return LocalDate.now().plusDays(days).format(FORMAT);
    }

    @Test
    @DisplayName("FR-1: a manager creates a project and all four details are saved")
    void createProjectSavesAllDetails() {
        Project project = manager.createProject("Spring Fair", "Plan the fair", "04-01-2027", "04-17-2027");

        assertNotNull(project);
        assertTrue(manager.getProjects().contains(project));
        assertEquals("Spring Fair", project.getName());
        assertEquals("Plan the fair", project.getDescription());
        assertEquals("04-01-2027", project.getStartDate());
        assertEquals("04-17-2027", project.getDueDate());
    }

    @Test
    @DisplayName("FR-1 (alternative flow): a project with a missing name is rejected")
    void createProjectWithoutNameIsRejected() {
        Project project = manager.createProject("", "Plan the fair", "04-01-2027", "04-17-2027");

        assertNull(project);
        assertTrue(manager.getProjects().isEmpty());
    }

    @Test
    @DisplayName("FR-5: finishing 1 of 4 tasks shows 25% done, credited to the member who finished it")
    void progressAndContributions() {
        Project project = manager.createProject("Fair", "Plan the fair", "04-01-2027", "04-30-2027");
        Task first = manager.assignTaskToProject(project, "Book venue", "04-05-2027", List.of(diego));
        Task second = manager.assignTaskToProject(project, "Order food", "04-10-2027", List.of(alex));
        manager.assignTaskToProject(project, "Find volunteers", "04-12-2027", List.of(alex));
        manager.assignTaskToProject(project, "Print flyers", "04-15-2027", List.of(diego));

        diego.updateTask(first, TaskStatus.COMPLETED);
        assertEquals(25, project.getProgress());
        assertEquals(Map.of("Diego", 100), project.getMemberContributions());

        alex.updateTask(second, TaskStatus.COMPLETED);
        assertEquals(50, project.getProgress());
        assertEquals(Map.of("Diego", 50, "Alex", 50), project.getMemberContributions());
    }

    @Test
    @DisplayName("FR-6: main screen numbers (% done, late tasks, next due date) are right for 3 projects")
    void mainScreenNumbersForThreeProjects() {
        // Project A: 1 of 2 tasks done, nothing late
        Project a = manager.createProject("A", "Half done", daysFromToday(-10), daysFromToday(30));
        Task aDone = manager.assignTaskToProject(a, "Done task", daysFromToday(5), List.of(diego));
        manager.assignTaskToProject(a, "Open task", daysFromToday(8), List.of(diego));
        diego.updateTask(aDone, TaskStatus.COMPLETED);

        // Project B: 1 unfinished task that was due yesterday
        Project b = manager.createProject("B", "Behind", daysFromToday(-10), daysFromToday(30));
        manager.assignTaskToProject(b, "Overdue task", daysFromToday(-1), List.of(alex));

        // Project C: two open tasks, the earliest is due in 3 days
        Project c = manager.createProject("C", "On track", daysFromToday(-10), daysFromToday(30));
        manager.assignTaskToProject(c, "Later task", daysFromToday(12), List.of(alex));
        manager.assignTaskToProject(c, "Sooner task", daysFromToday(3), List.of(diego));

        assertEquals(3, manager.getProjects().size());

        assertEquals(50, a.getProgress());
        assertEquals(0, a.checkAndCountLateTasks());
        assertEquals(daysFromToday(8), a.getNextDueDate());

        assertEquals(0, b.getProgress());
        assertEquals(1, b.checkAndCountLateTasks());
        assertEquals(daysFromToday(-1), b.getNextDueDate());

        assertEquals(0, c.getProgress());
        assertEquals(0, c.checkAndCountLateTasks());
        assertEquals(daysFromToday(3), c.getNextDueDate());
    }
}
