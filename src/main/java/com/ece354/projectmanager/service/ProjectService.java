package com.ece354.projectmanager.service;

import com.ece354.projectmanager.model.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class ProjectService {
    private static final DateTimeFormatter MODEL_DATE = DateTimeFormatter.ofPattern("MM-dd-uuuu");
    private final Manager manager = new Manager("Ethan_mgr", "");
    private final Map<String, TeamMember> members = new LinkedHashMap<>();
    private final Path dataFile;
    private final JsonMapper json = JsonMapper.builder().build();

    public ProjectService(
            @Value("${projectmanager.data-file:projectmanager-data/workspace.json}") String file,
            @Value("${projectmanager.members:Diego,Alex}") String memberNames) throws IOException {
        dataFile = Path.of(file).toAbsolutePath();
        for (String name : memberNames.split(",")) {
            String username = name.strip();
            if (username.isEmpty() || username.equals(manager.getUsername()) || members.containsKey(username)) {
                throw new IllegalArgumentException("Team member usernames must be unique and nonempty.");
            }
            members.put(username, new TeamMember(username, ""));
        }
        if (Files.exists(dataFile)) {
            restore(json.readValue(Files.readAllBytes(dataFile), Workspace.class));
        } else {
            loadDemoData();
            save();
        }
    }

    // Demo dates are relative to today so the demo looks the same whenever it is first run:
    // one project in progress with a late task, and one upcoming project.
    private void loadDemoData() {
        TeamMember first = members.values().iterator().next();
        TeamMember second = members.values().stream().skip(1).findFirst().orElse(first);

        Project website = manager.createProject("Website Redesign",
                "Rebuild the company website with the new branding.", daysFromToday(-21), daysFromToday(14));
        Task about = manager.assignTaskToProject(website, "Write content for the About page",
                daysFromToday(-7), List.of(second));
        second.updateTask(about, TaskStatus.COMPLETED);
        Task homepage = manager.assignTaskToProject(website, "Build the new homepage from the approved mockup",
                daysFromToday(-2), List.of(first));
        first.updateTask(homepage, TaskStatus.IN_PROGRESS);
        manager.assignTaskToProject(website, "Test the new site on phones and tablets",
                daysFromToday(10), List.of(second));

        Project fair = manager.createProject("Campus Fair",
                "Plan the booths, volunteers, and food for the campus fair.",
                daysFromToday(7), daysFromToday(30));
        Task venue = manager.assignTaskToProject(fair, "Book the venue", daysFromToday(12), List.of(first));
        first.updateTask(venue, TaskStatus.IN_PROGRESS);
        manager.assignTaskToProject(fair, "Order food and drinks", daysFromToday(25), List.of(second));
    }

    private static String daysFromToday(int days) {
        return LocalDate.now().plusDays(days).format(MODEL_DATE);
    }

    public Manager getManager() {
        return manager;
    }

    public List<Project> getProjects() {
        return manager.getProjects();
    }

    public Map<String, TeamMember> getMembers() {
        return Collections.unmodifiableMap(members);
    }

    public record SavedTask(String description, String dueDate, List<String> assignees,
                            String status, String completedBy) {}
    public record SavedProject(String name, String description, String startDate, String dueDate,
                               List<SavedTask> tasks) {}
    public record Workspace(List<SavedProject> projects) {}

    public Workspace snapshot() {
        return new Workspace(getProjects().stream().map(project -> new SavedProject(
                project.getName(), project.getDescription(), project.getStartDate(), project.getDueDate(),
                project.getTasks().stream().map(task -> new SavedTask(
                        task.getDescription(), task.getDueDate(),
                        task.getAssignees().stream().map(User::getUsername).toList(), task.getStatus(),
                        task.getCompletedBy() == null ? null : task.getCompletedBy().getUsername()
                )).toList())).toList());
    }

    public void restore(Workspace workspace) {
        manager.getProjects().clear();
        manager.getAlerts().clear();
        for (TeamMember member : members.values()) {
            member.getAssignedTasks().clear();
            member.getAlerts().clear();
        }
        for (SavedProject saved : workspace.projects()) {
            Project project = manager.createProject(saved.name(), saved.description(), saved.startDate(), saved.dueDate());
            for (SavedTask task : saved.tasks()) {
                List<TeamMember> assignees = task.assignees().stream().map(members::get)
                        .filter(Objects::nonNull).toList();
                String dueDate = "N/A".equals(task.dueDate()) ? null : task.dueDate();
                Task restored = manager.assignTaskToProject(project, task.description(), dueDate, assignees);
                TeamMember completer = members.get(task.completedBy());
                if (completer == null) {
                    restored.updateStatus(task.status());
                } else {
                    restored.updateStatus(task.status(), completer);
                }
            }
        }
    }

    public void save() throws IOException {
        writeAtomically(dataFile, json.writeValueAsBytes(snapshot()));
    }

    public void backup() throws IOException {
        Path backup = dataFile.resolveSibling("backup-" + LocalDate.now() + "-" + dataFile.getFileName());
        writeAtomically(backup, Files.readAllBytes(dataFile));
    }

    private void writeAtomically(Path destination, byte[] content) throws IOException {
        Files.createDirectories(destination.getParent());
        Path pending = Files.createTempFile(destination.getParent(), "workspace-", ".tmp");
        try {
            Files.write(pending, content);
            Files.move(pending, destination, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(pending);
        }
    }

    public static String modelDate(LocalDate date) {
        return date.format(MODEL_DATE);
    }

    public static LocalDate calendarDate(String date) {
        return "N/A".equals(date) ? null : LocalDate.parse(date, MODEL_DATE);
    }
}
