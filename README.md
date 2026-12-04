# Project Manager

This project was made to help a manager keep track of projects and see what still needs to get done. Team members can check their assignments and update their progress.

It's a website built with Java and Spring Boot. A manager creates projects, assigns tasks to team members, and sets due dates. Team members mark their tasks Not Started, In Progress, or Completed. The manager's main screen shows each project's progress, late tasks, the next due date, and each person's workload, and late tasks send alerts to the member and the manager.

Team: Ethan Van Drunen and Diego Chavez Espinosa

## Install

You only need **Java 17 or newer** (a JDK). You don't need to install Maven: the Maven wrapper (`mvnw` / `mvnw.cmd`) downloads it the first time you run it.

```powershell
git clone https://github.com/evandrun/projectManager.git
cd projectManager
```

## How to run it

On Windows, run this from PowerShell in the project folder:

```powershell
.\mvnw.cmd spring-boot:run
```

On macOS or Linux, use `./mvnw spring-boot:run`.

Open [the website](http://127.0.0.1:8081) once the console says `Started ProjectmanagerApplication`.

## Demo logins

| Role | Username | Password |
| --- | --- | --- |
| Manager | `Ethan_mgr` | `ManagerDemo26!` |
| Team member | `Diego` or `Alex` | `MemberDemo26!` |

Usernames are case-sensitive. Five wrong passwords in a row lock that account for 15 minutes.

Try signing in as the manager and creating a project with a task assigned to Diego. Then sign in as Diego in a private window and mark the task Completed. The manager's page will show the updated task and project progress.

The manager can also change due dates and see overdue tasks, team workload, and who finished the work. Team members see their own assignments and alerts.

Projects and tasks are saved in `projectmanager-data/workspace.json`. The app makes a dated backup at 2 a.m. if it's running. The demo accounts are for local use. To change their passwords, set `PROJECTMANAGER_MANAGER_PASSWORD` and `PROJECTMANAGER_MEMBER_PASSWORD` before starting the app.

## How to run the tests

```powershell
.\mvnw.cmd test
```

On macOS or Linux, use `./mvnw test`. The run should end with `BUILD SUCCESS` and 24 tests passing. The tests use their own data files under `target/` or a temporary folder, so they don't change your saved projects.

You can also run them from the Testing panel in VS Code or IntelliJ. Each test's name starts with the requirement it checks (for example, "FR-5: finishing 1 of 4 tasks shows 25% done").

| Test file | What it checks |
| --- | --- |
| `src/test/java/.../model/ProjectTest.java` | FR-1, FR-5, FR-6 |
| `src/test/java/.../model/TaskTest.java` | FR-2, FR-3, FR-4, FR-7 |
| `src/test/java/.../model/TeamMemberTest.java` | FR-8 |
| `src/test/java/.../controller/AccessControlTest.java` | FR-9 |
| `src/test/java/.../model/UserTest.java` | NFR-3 |
| `src/test/java/.../service/BackupTest.java` | NFR-5 |

## Functional requirements

| FR | Requirement | Feature in the app | Version | Test |
| --- | --- | --- | --- | --- |
| FR-1 | Manager creates a project with a name, description, start date, and due date | "Create project" form; rejects missing details | v0.1 (model), v1.0 (website) | `ProjectTest` |
| FR-2 | Manager creates a task and assigns it to one or more team members | Task step of "Create project" and "Add task" | v0.3 (model), v1.0 (website) | `TaskTest` |
| FR-3 | Manager sets and changes task and project due dates | "Edit project" and "Change due date" | v0.3 (model), v1.0 (website) | `TaskTest` |
| FR-4 | Team member marks a task Not Started, In Progress, or Completed | "Update status" on the member's task list; members can only change their own tasks | v0.1 (model), v1.0 (website) | `TaskTest` |
| FR-5 | Show % of each project done and % of finished work each person did | Progress bar and "Completed work by team member" | v0.1 (% done), v0.3 (contributions) | `ProjectTest` |
| FR-6 | Manager's main screen lists projects with % done, late tasks, and next due date | Manager main screen | v0.2 (progress page), v0.3 (late count, next due date) | `ProjectTest` |
| FR-7 | Mark unfinished tasks late after their due date and alert the member and manager | "Late" label and the Alerts panel | v0.3 | `TaskTest` |
| FR-8 | Show how many unfinished tasks each team member has | Team workload panel | v0.3 | `TeamMemberTest` |
| FR-9 | Require a username and password, and only give managers manager features | Sign-in page; manager-only actions are hidden and blocked for members | v1.0 | `AccessControlTest` |

## Non-functional requirements

| NFR | Requirement | How the app addresses it |
| --- | --- | --- |
| NFR-2 | A member's update shows on the manager's screen within 3 seconds | The page checks for changes every 2 seconds and again when you switch back to the tab |
| NFR-3 | Passwords are scrambled before saving, and 5 wrong tries lock the account for 15 minutes | Passwords are stored only as salted PBKDF2-SHA256 hashes (600,000 rounds). The 5th wrong password locks the account for 15 minutes. Tested in `UserTest`. |
| NFR-5 | Back up all data once a day | A dated copy of `workspace.json` is saved every day at 2 a.m. Tested in `BackupTest`. |
| NFR-7 | Members only see their own projects, and only the person and their manager see that person's workload | Members only get projects they have tasks in and only their own workload, and the server checks this too, not just the page |

We did not measure NFR-1 (load time with 1,000 tasks), NFR-4 (5-person usability test), or NFR-6 (200 users at once).

## Versions

| Version | What it added | Pull request |
| --- | --- | --- |
| v0.1 | Domain classes from our class diagram (`User`, `Manager`, `TeamMember`, `Project`, `Task`, `TaskStatus`); create a project, add tasks, change status, and % done, run from the console | Commits on Nov 11–16, README in #4 |
| v0.2 | Turned it into a Spring Boot website with a projects page showing progress and tasks | #5 |
| v0.3 | Task assignment and due dates, late-task alerts, contributions, next due date, and team workload | #6 |
| v1.0 | Full website with sign-in, manager and member views, saved data, password hashing and lockout, and automated tests | #8, #10, and the tests PR |

## Project layout

| Folder | Contents |
| --- | --- |
| `src/main/java/com/ece354/projectmanager/model` | Domain classes from the class diagram |
| `src/main/java/com/ece354/projectmanager/service` | `ProjectService`: holds the data and saves it to `workspace.json` |
| `src/main/java/com/ece354/projectmanager/controller` | Web endpoints the page calls; checks sign-in and roles |
| `src/main/resources/static` | The website's JavaScript and CSS |
| `src/test` | JUnit tests |
| `docs` | Requirements (`SRS.pdf`) and UI/UX designs (`docs/ui`) |
