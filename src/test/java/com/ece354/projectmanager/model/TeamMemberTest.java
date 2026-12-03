package com.ece354.projectmanager.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TeamMemberTest {

    @Test
    @DisplayName("FR-8: workload shows 3 unfinished tasks for one member and 1 for another")
    void unfinishedTaskCounts() {
        Manager manager = new Manager("Ethan_mgr", "");
        TeamMember diego = new TeamMember("Diego", "");
        TeamMember alex = new TeamMember("Alex", "");
        Project project = manager.createProject("Fair", "Plan the fair", "04-01-2027", "04-30-2027");

        Task first = manager.assignTaskToProject(project, "Book venue", "04-05-2027", List.of(diego));
        manager.assignTaskToProject(project, "Order food", "04-10-2027", List.of(diego));
        manager.assignTaskToProject(project, "Find volunteers", "04-12-2027", List.of(diego));
        manager.assignTaskToProject(project, "Print flyers", "04-15-2027", List.of(alex));

        assertEquals(3, diego.getUnfinishedTaskCount());
        assertEquals(1, alex.getUnfinishedTaskCount());

        // Finishing a task takes it off the member's workload.
        diego.updateTask(first, TaskStatus.COMPLETED);
        assertEquals(2, diego.getUnfinishedTaskCount());
    }
}
