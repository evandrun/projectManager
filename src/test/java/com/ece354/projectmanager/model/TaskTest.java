package com.ece354.projectmanager.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TaskTest {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("MM-dd-yyyy");

    private Manager manager;
    private TeamMember diego;
    private TeamMember alex;
    private Project project;

    @BeforeEach
    void setUp() {
        manager = new Manager("Ethan_mgr", "");
        diego = new TeamMember("Diego", "");
        alex = new TeamMember("Alex", "");
        project = manager.createProject("Fair", "Plan the fair", daysFromToday(-30), daysFromToday(30));
    }

    // Dates relative to today, so late/not-late results don't change depending on when the tests run.
    private static String daysFromToday(int days) {
        return LocalDate.now().plusDays(days).format(FORMAT);
    }

    @Test
    @DisplayName("FR-2: a task assigned to two members shows up on both of their task lists")
    void taskAssignedToTwoMembers() {
        Task task = manager.assignTaskToProject(project, "Book venue", daysFromToday(5), List.of(diego, alex));

        assertTrue(project.getTasks().contains(task));
        assertEquals(List.of(diego, alex), task.getAssignees());
        assertTrue(diego.getAssignedTasks().contains(task));
        assertTrue(alex.getAssignedTasks().contains(task));
    }

    @Test
    @DisplayName("FR-3: a manager changes task and project due dates and the new dates are kept")
    void changeDueDates() {
        Task task = manager.assignTaskToProject(project, "Book venue", "04-05-2027", List.of(diego));

        manager.updateTaskDueDate(task, "04-09-2027");
        manager.updateProjectDueDate(project, "05-01-2027");

        assertEquals("04-09-2027", task.getDueDate());
        assertEquals("05-01-2027", project.getDueDate());
        // The member sees the same Task object, so the new date shows for them too.
        assertEquals("04-09-2027", diego.getAssignedTasks().get(0).getDueDate());
    }

    @Test
    @DisplayName("FR-4: an assigned member moves a task through all three statuses")
    void memberUpdatesStatus() {
        Task task = manager.assignTaskToProject(project, "Book venue", daysFromToday(5), List.of(diego));
        assertEquals(TaskStatus.NOT_STARTED, task.getStatus());

        diego.updateTask(task, TaskStatus.IN_PROGRESS);
        assertEquals(TaskStatus.IN_PROGRESS, task.getStatus());

        diego.updateTask(task, TaskStatus.COMPLETED);
        assertEquals(TaskStatus.COMPLETED, task.getStatus());
        assertSame(diego, task.getCompletedBy());

        diego.updateTask(task, TaskStatus.NOT_STARTED);
        assertEquals(TaskStatus.NOT_STARTED, task.getStatus());
        assertNull(task.getCompletedBy());
    }

    @Test
    @DisplayName("FR-4 (alternative flow): a member who is not assigned cannot change the status")
    void unassignedMemberCannotUpdateStatus() {
        Task task = manager.assignTaskToProject(project, "Book venue", daysFromToday(5), List.of(diego));

        alex.updateTask(task, TaskStatus.COMPLETED);

        assertEquals(TaskStatus.NOT_STARTED, task.getStatus());
    }

    @Test
    @DisplayName("FR-7: an unfinished task due yesterday is late and both member and manager get one alert")
    void lateTaskAlertsMemberAndManager() {
        Task task = manager.assignTaskToProject(project, "Book venue", daysFromToday(-1), List.of(diego));

        assertTrue(task.isLate());
        assertEquals(1, project.checkAndCountLateTasks());
        assertEquals(1, diego.getAlerts().size());
        assertEquals(1, manager.getAlerts().size());

        // Checking again must not send duplicate alerts.
        project.checkAndCountLateTasks();
        assertEquals(1, diego.getAlerts().size());
        assertEquals(1, manager.getAlerts().size());
    }

    @Test
    @DisplayName("FR-7: a finished task or one due in the future is not late")
    void finishedOrFutureTaskIsNotLate() {
        Task overdueButDone = manager.assignTaskToProject(project, "Book venue", daysFromToday(-1), List.of(diego));
        diego.updateTask(overdueButDone, TaskStatus.COMPLETED);
        Task future = manager.assignTaskToProject(project, "Order food", daysFromToday(3), List.of(diego));

        assertFalse(overdueButDone.isLate());
        assertFalse(future.isLate());
        assertEquals(0, project.checkAndCountLateTasks());
        assertTrue(diego.getAlerts().isEmpty());
    }
}
