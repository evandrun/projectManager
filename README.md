# Project Manager

This is our final project for ECE 354. We made it to help a manager keep track of projects and see what still needs to get done. Team members can check their assignments and update their progress.

## How to run it

1. Open the project in IntelliJ as a Maven project. Use Java 17 or newer.
2. Run the main method in `ProjectmanagerApplication.java`.
3. Open [the website](http://127.0.0.1:8081) once the server starts.

On Windows, you can also run `.\mvnw.cmd spring-boot:run` from PowerShell.

## Demo logins

| Role | Username | Password |
| --- | --- | --- |
| Manager | `Ethan_mgr` | `ManagerDemo26!` |
| Team member | `Diego` or `Alex` | `MemberDemo26!` |

Try signing in as the manager and creating a project with a task assigned to Diego. Then sign in as Diego in a private window and mark the task Completed. The manager's page will show the updated task and project progress.

The manager can also change due dates and see overdue tasks, team workload, and who finished the work. Team members see their own assignments and alerts.

Projects and tasks are saved in `projectmanager-data/workspace.json`. The app makes a dated backup at 2 a.m. if it's running. The demo accounts are for local use. To change their passwords, set `PROJECTMANAGER_MANAGER_PASSWORD` and `PROJECTMANAGER_MEMBER_PASSWORD` before starting the app.
