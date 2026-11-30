package com.ece354.projectmanager.controller;

import com.ece354.projectmanager.model.*;
import com.ece354.projectmanager.service.ProjectService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

import static com.ece354.projectmanager.service.ProjectService.calendarDate;
import static com.ece354.projectmanager.service.ProjectService.modelDate;

@RestController
@RequestMapping("/api")
@EnableScheduling
public class WorkspaceController {
    private static final String SESSION_USER = "workspaceUser";
    private static final List<String> STATUSES = List.of(
            TaskStatus.NOT_STARTED, TaskStatus.IN_PROGRESS, TaskStatus.COMPLETED);
    private final ProjectService service;
    private final Map<String, Account> accounts = new HashMap<>();

    public WorkspaceController(ProjectService service,
            @Value("${projectmanager.manager-password:ManagerDemo26!}") String managerPassword,
            @Value("${projectmanager.member-password:MemberDemo26!}") String memberPassword) {
        this.service = service;
        User manager = service.getManager();
        accounts.put(manager.getUsername(), new Account(manager, managerPassword));
        service.getMembers().forEach((name, member) -> {
            String password = System.getenv("PROJECTMANAGER_PASSWORD_" + name);
            accounts.put(name, new Account(member, password == null ? memberPassword : password));
        });
    }

    public record Login(String username, String password) {}
    public record TaskInput(String description, LocalDate dueDate, List<String> assignees) {}
    public record ProjectInput(String name, String description, LocalDate startDate,
                               LocalDate dueDate, List<TaskInput> tasks) {}
    public record Details(String name, String description, LocalDate startDate, LocalDate dueDate) {}
    public record Deadline(LocalDate dueDate) {}
    public record Status(String status) {}
    public record TaskView(int id, String description, LocalDate dueDate, String status,
                           boolean late, List<String> assignees) {}
    public record ProjectView(int id, String name, String description, LocalDate startDate,
                              LocalDate dueDate, int progress, Integer lateCount, LocalDate nextDue,
                              Map<String, Integer> contributions, List<TaskView> tasks) {}
    public record AlertView(String message, boolean read, int id) {}
    public record WorkspaceView(String username, boolean manager, List<ProjectView> projects,
                                Map<String, Integer> workload, List<AlertView> alerts) {}

    @PostMapping(value = "/session", headers = "X-Workspace-Request=1", consumes = "application/json")
    public synchronized WorkspaceView login(@RequestBody Login login, HttpServletRequest request) {
        String name = login.username() == null ? "" : login.username().strip();
        Account account = accounts.get(name);
        if (account == null) {
            throw error(HttpStatus.UNAUTHORIZED, "Check your username and password.");
        }
        Instant now = Instant.now();
        if (account.lockedUntil.isAfter(now)) {
            throw error(HttpStatus.TOO_MANY_REQUESTS, "This account is locked. Try again in 15 minutes.");
        }
        if (login.password() == null || login.password().length() > 512
                || !MessageDigest.isEqual(account.hash, hash(login.password(), account.salt))) {
            if (++account.failures == 5) {
                account.failures = 0;
                account.lockedUntil = now.plus(15, ChronoUnit.MINUTES);
                throw error(HttpStatus.TOO_MANY_REQUESTS, "This account is locked for 15 minutes.");
            }
            throw error(HttpStatus.UNAUTHORIZED, "Check your username and password.");
        }
        account.failures = 0;
        request.getSession();
        request.changeSessionId();
        request.getSession().setAttribute(SESSION_USER, account.user.getUsername());
        return view(account.user);
    }

    @DeleteMapping(value = "/session", headers = "X-Workspace-Request=1")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/workspace")
    public synchronized WorkspaceView workspace(HttpServletRequest request) {
        return view(user(request));
    }

    @PostMapping(value = "/projects", headers = "X-Workspace-Request=1")
    public synchronized WorkspaceView createProject(@RequestBody ProjectInput input, HttpServletRequest request) {
        Manager manager = manager(request);
        validateDetails(input.name(), input.description(), input.startDate(), input.dueDate());
        if (input.tasks() == null || input.tasks().isEmpty()) {
            throw invalid("Add at least one task.");
        }
        input.tasks().forEach(task -> validateTask(task, input.startDate(), input.dueDate()));
        change(() -> {
            Project project = manager.createProject(input.name().strip(), input.description().strip(),
                    modelDate(input.startDate()), modelDate(input.dueDate()));
            input.tasks().forEach(task -> addTask(manager, project, task));
        });
        return view(manager);
    }

    @PutMapping(value = "/projects/{id}", headers = "X-Workspace-Request=1")
    public synchronized WorkspaceView editProject(@PathVariable int id, @RequestBody Details input,
                                                   HttpServletRequest request) {
        Manager manager = manager(request);
        Project project = project(id);
        validateDetails(input.name(), input.description(), input.startDate(), input.dueDate());
        for (Task task : project.getTasks()) {
            if (task.getDueDateObject() != null) {
                withinProject(task.getDueDateObject(), input.startDate(), input.dueDate());
            }
        }
        change(() -> {
            project.updateDetails(input.name().strip(), input.description().strip(), modelDate(input.startDate()));
            manager.updateProjectDueDate(project, modelDate(input.dueDate()));
        });
        return view(manager);
    }

    @PostMapping(value = "/projects/{id}/tasks", headers = "X-Workspace-Request=1")
    public synchronized WorkspaceView createTask(@PathVariable int id, @RequestBody TaskInput input,
                                                 HttpServletRequest request) {
        Manager manager = manager(request);
        Project project = project(id);
        validateTask(input, calendarDate(project.getStartDate()), calendarDate(project.getDueDate()));
        change(() -> addTask(manager, project, input));
        return view(manager);
    }

    @PutMapping(value = "/projects/{id}/tasks/{taskId}/deadline", headers = "X-Workspace-Request=1")
    public synchronized WorkspaceView updateDeadline(@PathVariable int id, @PathVariable int taskId,
            @RequestBody Deadline input, HttpServletRequest request) {
        Manager manager = manager(request);
        Project project = project(id);
        Task task = task(project, taskId);
        withinProject(input.dueDate(), calendarDate(project.getStartDate()), calendarDate(project.getDueDate()));
        change(() -> manager.updateTaskDueDate(task, modelDate(input.dueDate())));
        return view(manager);
    }

    @PutMapping(value = "/projects/{id}/tasks/{taskId}/status", headers = "X-Workspace-Request=1")
    public synchronized WorkspaceView updateStatus(@PathVariable int id, @PathVariable int taskId,
            @RequestBody Status input, HttpServletRequest request) {
        User user = user(request);
        if (!(user instanceof TeamMember member)) {
            throw error(HttpStatus.FORBIDDEN, "Only assigned team members can update a task status.");
        }
        Task task = task(project(id), taskId);
        if (!task.isAssignedTo(member)) {
            throw error(HttpStatus.FORBIDDEN, "You are not assigned to this task.");
        }
        if (input.status() == null || !STATUSES.contains(input.status())) {
            throw invalid("Choose a valid task status.");
        }
        if (!input.status().equals(task.getStatus())) {
            change(() -> member.updateTask(task, input.status()));
        }
        return view(member);
    }

    @Scheduled(cron = "0 0 2 * * *")
    public synchronized void backup() throws IOException {
        service.backup();
    }

    private WorkspaceView view(User user) {
        boolean manager = user.isManager();
        List<ProjectView> projects = new ArrayList<>();
        for (Project project : service.getProjects()) {
            int late = project.checkAndCountLateTasks();
            List<TaskView> tasks = project.getTasks().stream()
                    .filter(task -> manager || task.isAssignedTo((TeamMember) user))
                    .map(task -> new TaskView(task.getTaskId(), task.getDescription(), task.getDueDateObject(),
                            task.getStatus(), task.isLate(), manager
                            ? task.getAssignees().stream().map(User::getUsername).toList() : List.of()))
                    .toList();
            if (manager || !tasks.isEmpty()) {
                projects.add(new ProjectView(project.getProjectId(), project.getName(), project.getDescription(),
                        calendarDate(project.getStartDate()), calendarDate(project.getDueDate()),
                        project.getProgress(), manager ? late : null,
                        manager ? calendarDate(project.getNextDueDate()) : null,
                        manager ? Map.copyOf(project.getMemberContributions()) : Map.of(), tasks));
            }
        }
        Map<String, Integer> workload = new LinkedHashMap<>();
        service.getMembers().forEach((name, member) -> {
            if (manager || member == user) {
                workload.put(name, member.getUnfinishedTaskCount());
            }
        });
        List<AlertView> alerts = user.getAlerts().stream().sorted(Comparator.comparingInt(Alert::getAlertId).reversed())
                .map(alert -> new AlertView(alert.getMessage(), alert.isRead(), alert.getAlertId())).toList();
        return new WorkspaceView(user.getUsername(), manager, projects, workload, alerts);
    }

    private void change(Runnable mutation) {
        ProjectService.Workspace before = service.snapshot();
        try {
            mutation.run();
            service.save();
        } catch (IOException | RuntimeException exception) {
            service.restore(before);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "The change could not be saved. Please try again.", exception);
        }
    }

    private void addTask(Manager manager, Project project, TaskInput task) {
        List<TeamMember> assignees = task.assignees().stream().distinct().map(service.getMembers()::get).toList();
        manager.assignTaskToProject(project, task.description().strip(), modelDate(task.dueDate()), assignees);
    }

    private void validateTask(TaskInput input, LocalDate start, LocalDate due) {
        if (input == null) {
            throw invalid("Enter the task details.");
        }
        required(input.description(), "task description", 1000);
        withinProject(input.dueDate(), start, due);
        if (input.assignees() == null || input.assignees().isEmpty()
                || input.assignees().stream().anyMatch(name -> !service.getMembers().containsKey(name))) {
            throw invalid("Choose at least one team member for each task.");
        }
    }

    private void validateDetails(String name, String description, LocalDate start, LocalDate due) {
        required(name, "project name", 120);
        required(description, "project description", 4000);
        if (start == null || due == null || start.getYear() < 1 || due.getYear() > 9999 || due.isBefore(start)) {
            throw invalid("Enter a start date and a due date on or after the start date.");
        }
    }

    private void withinProject(LocalDate date, LocalDate start, LocalDate due) {
        if (date == null || date.isBefore(start) || date.isAfter(due)) {
            throw invalid("Task due dates must fall between the project start and due dates.");
        }
    }

    private void required(String text, String label, int maxLength) {
        if (text == null || text.isBlank() || text.strip().length() > maxLength) {
            throw invalid("Enter a " + label + " of up to " + maxLength + " characters.");
        }
    }

    private User user(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Account account = session == null ? null : accounts.get(session.getAttribute(SESSION_USER));
        if (account == null) {
            throw error(HttpStatus.UNAUTHORIZED, "Sign in to continue.");
        }
        return account.user;
    }

    private Manager manager(HttpServletRequest request) {
        if (user(request) instanceof Manager manager) {
            return manager;
        }
        throw error(HttpStatus.FORBIDDEN, "This action is only available to the project manager.");
    }

    private Project project(int id) {
        return service.getProjects().stream().filter(project -> project.getProjectId() == id).findFirst()
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Project not found."));
    }

    private Task task(Project project, int id) {
        return project.getTasks().stream().filter(task -> task.getTaskId() == id).findFirst()
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Task not found."));
    }

    private ResponseStatusException invalid(String message) {
        return error(HttpStatus.BAD_REQUEST, message);
    }

    private ResponseStatusException error(HttpStatus status, String message) {
        return new ResponseStatusException(status, message);
    }

    private static byte[] hash(String password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, 600_000, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Could not verify account password.", exception);
        } finally {
            spec.clearPassword();
        }
    }

    private static class Account {
        private final User user;
        private final byte[] salt = new byte[16];
        private final byte[] hash;
        private int failures;
        private Instant lockedUntil = Instant.EPOCH;

        Account(User user, String password) {
            this.user = user;
            new SecureRandom().nextBytes(salt);
            hash = hash(password, salt);
        }
    }
}
