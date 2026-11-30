"use strict";

const $ = id => document.getElementById(id);
const statuses = ["Not Started", "In Progress", "Completed"];
const dialog = $("dialog");
let workspace;
let noticeTimer;
let pending = 0;
let rendering = "";

function escape(value) {
  return String(value ?? "").replace(/[&<>"']/g, char => (
    { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[char]
  ));
}

function date(value) {
  if (!value) return "—";
  return new Intl.DateTimeFormat("en-US", { dateStyle: "medium", timeZone: "UTC" })
    .format(new Date(`${value}T00:00:00Z`));
}

async function api(path, method = "GET", body) {
  const response = await fetch(`/api${path}`, {
    method, cache: "no-store",
    headers: { "Content-Type": "application/json", "X-Workspace-Request": "1" },
    body: body === undefined ? undefined : JSON.stringify(body)
  });
  if (response.status === 204) return;
  const data = await response.json();
  if (!response.ok) {
    const error = new Error(data.message || "The request could not be completed.");
    error.status = response.status;
    throw error;
  }
  return data;
}

function showLogin() {
  workspace = undefined;
  rendering = "";
  $("loading").hidden = true;
  $("account").hidden = true;
  $("workspace").hidden = true;
  $("project-list").replaceChildren();
  $("workload").replaceChildren();
  $("alerts").replaceChildren();
  $("notice").hidden = true;
  $("login-error").hidden = true;
  $("login").hidden = false;
  if (dialog.open) dialog.close();
}

function notify(message) {
  clearTimeout(noticeTimer);
  $("notice").textContent = message;
  $("notice").hidden = false;
  noticeTimer = setTimeout(() => { $("notice").hidden = true; }, 4600);
}

function taskMarkup(project, task, manager) {
  const control = manager ? ["deadline", "Change due date"] : ["status", "Update status"];
  const assignees = manager && task.assignees.length ? ` · ${task.assignees.map(escape).join(", ")}` : "";
  return `<li class="task-row">
    <div><strong>${escape(task.description)}</strong><p class="task-meta">Due ${date(task.dueDate)}${assignees}</p></div>
    <div class="task-controls">
      ${task.late ? '<span class="badge overdue">Late</span>' : ""}
      <span class="badge ${task.status.toLowerCase().replaceAll(" ", "-")}">${escape(task.status)}</span>
      <button class="secondary small" data-action="${control[0]}" data-project="${project.id}" data-task="${task.id}"
        aria-label="${control[1]} for ${escape(task.description)}">${control[1]}</button>
    </div>
  </li>`;
}

function projectMarkup(project, manager) {
  const contributions = Object.entries(project.contributions);
  return `<article class="panel">
    <div class="project-header">
      <h2>${escape(project.name)}</h2>
      ${manager ? `<button class="secondary small" data-action="edit" data-project="${project.id}">Edit project</button>` : ""}
    </div>
    <p class="project-description muted">${escape(project.description)}</p>
    <div class="progress-line">
      <progress value="${project.progress}" max="100" aria-label="${escape(project.name)} progress"></progress>
      <span>${project.progress}%</span>
    </div>
    <dl class="stats">
      <div><dt>Start</dt><dd>${date(project.startDate)}</dd></div>
      <div><dt>Project due</dt><dd>${date(project.dueDate)}</dd></div>
      ${manager ? `<div><dt>Next due</dt><dd>${date(project.nextDue)}</dd></div>
        <div><dt>Late tasks</dt><dd>${project.lateCount}</dd></div>` : ""}
    </dl>
    <div class="project-header">
      <h3>${manager ? "Tasks" : "Assigned to you"}</h3>
      ${manager ? `<button class="secondary small" data-action="add" data-project="${project.id}">+ Add task</button>` : ""}
    </div>
    <ul class="task-list">${project.tasks.map(task => taskMarkup(project, task, manager)).join("")}</ul>
    ${project.tasks.length ? "" : '<p class="muted">No tasks yet.</p>'}
    ${manager ? `<details class="contributions" data-project="${project.id}"><summary>Completed work by team member</summary>
      ${contributions.length ? `<ul>${contributions.map(([name, percent]) =>
        `<li>${escape(name)} · ${percent}%</li>`).join("")}</ul>` : '<p class="muted">No completed work yet.</p>'}
    </details>` : ""}
  </article>`;
}

function render(data) {
  workspace = data;
  const next = JSON.stringify(data);
  if (next === rendering) return;
  rendering = next;
  $("loading").hidden = true;
  $("login").hidden = true;
  $("workspace").hidden = false;
  $("account").hidden = false;
  $("username").textContent = data.username;
  $("create-project").hidden = !data.manager;
  $("view-title").textContent = data.manager ? "Projects" : "My tasks";
  $("view-description").textContent = data.manager
    ? "Track progress, deadlines, and team workload." : "Review your assignments and update their status.";
  $("project-list").setAttribute("aria-label", data.manager ? "Projects" : "Assigned projects");
  const focused = $("project-list").contains(document.activeElement) ? document.activeElement : null;
  const expanded = new Set([...$("project-list").querySelectorAll("details[open]")].map(el => el.dataset.project));
  $("project-list").innerHTML = data.projects.length ? data.projects.map(p => projectMarkup(p, data.manager)).join("")
    : `<p class="panel muted">${data.manager ? "Create a project to get started." : "You have no assigned tasks yet."}</p>`;
  $("project-list").querySelectorAll("details").forEach(el => { el.open = expanded.has(el.dataset.project); });
  if (focused) {
    const replacement = [...$("project-list").querySelectorAll("button, summary")].find(el =>
      el.outerHTML === focused.outerHTML || (el.tagName === "SUMMARY" && focused.tagName === "SUMMARY"
        && el.parentElement.dataset.project === focused.parentElement.dataset.project));
    replacement?.focus({ preventScroll: true });
  }
  $("workload-title").textContent = data.manager ? "Team workload" : "My workload";
  $("workload").innerHTML = `<ul class="side-list">${Object.entries(data.workload).map(([name, count]) =>
    `<li class="workload-row"><span>${escape(name)}</span><strong>${count} open</strong></li>`).join("")}</ul>`;
  $("alerts").innerHTML = data.alerts.length ? `<ul class="side-list">${data.alerts.map(alert =>
    `<li>${escape(alert.message)}</li>`).join("")}</ul>` : '<p class="muted">No alerts.</p>';
}

function formError(form, message) {
  const error = form.querySelector("[role=alert]");
  error.textContent = message;
  error.hidden = false;
}

function openDialog(title, contents) {
  $("dialog-title").textContent = title;
  $("dialog-content").innerHTML = contents;
  if (!dialog.open) dialog.showModal();
}

const errorMarkup = '<p class="error" role="alert" hidden></p>';

function buttons(label, back = false) {
  return `<div class="actions">${back ? '<button type="button" class="secondary" data-back>Back</button>' : ""}
    <button class="primary" type="submit">${label}</button></div>`;
}

function dateInput(label, name, value = "", start = "", due = "") {
  return `<label>${label}<input type="date" name="${name}" value="${escape(value)}"
    min="${escape(start || "0001-01-01")}" max="${escape(due || "9999-12-31")}" required></label>`;
}

function projectFields(project) {
  return `<label>Project name<input name="name" required maxlength="120" value="${escape(project.name)}"></label>
    <label>Description<textarea name="description" required maxlength="4000">${escape(project.description)}</textarea></label>
    <div class="date-grid">${dateInput("Start date", "startDate", project.startDate)}
      ${dateInput("Project due date", "dueDate", project.dueDate)}</div>`;
}

function assigneeFields(selected = []) {
  return `<fieldset><legend>Assign to</legend><div class="checkboxes">
    ${Object.keys(workspace.workload).map(member => `<label>
      <input type="checkbox" name="assignee" value="${escape(member)}" ${selected.includes(member) ? "checked" : ""}>
      ${escape(member)}</label>`).join("")}
    </div></fieldset>`;
}

function requiredText(input) {
  if (input.value.trim()) return true;
  input.setAttribute("aria-invalid", "true");
  input.focus();
  input.addEventListener("input", () => input.removeAttribute("aria-invalid"), { once: true });
  return false;
}

function detailsFrom(form) {
  const { name, description, startDate, dueDate } = form.elements;
  if (!requiredText(name) || !requiredText(description)) {
    formError(form, "Enter a project name and description.");
    return;
  }
  if (dueDate.value < startDate.value) {
    dueDate.setAttribute("aria-invalid", "true");
    dueDate.focus();
    dueDate.addEventListener("change", () => dueDate.removeAttribute("aria-invalid"), { once: true });
    formError(form, "The project due date must be on or after the start date.");
    return;
  }
  return { name: name.value.trim(), description: description.value.trim(), startDate: startDate.value, dueDate: dueDate.value };
}

async function save(form, path, method, input, success) {
  const button = form.querySelector("[type=submit]");
  button.disabled = true;
  pending++;
  try {
    render(await api(path, method, input));
    dialog.close();
    notify(success);
  } catch (error) {
    if (error.status === 401) showLogin();
    else formError(form, error.message);
  } finally {
    button.disabled = false;
    pending--;
  }
}

function wizard() {
  let project = { name: "", description: "", startDate: "", dueDate: "" };
  let tasks = [{ description: "", assignees: [] }];

  function details() {
    openDialog("Create project", `<form><p class="step">Step 1 of 3 · Project details</p>
      ${projectFields(project)}<div><h3>Tasks</h3><div data-task-fields></div>
      <button type="button" class="secondary small" data-add>+ Add another task</button></div>
      ${errorMarkup}${buttons("Continue")}</form>`);
    const form = dialog.querySelector("form");
    const fields = form.querySelector("[data-task-fields]");

    function drawTasks() {
      fields.innerHTML = tasks.map((task, index) => `<div class="task-field">
        <label>Task ${index + 1}<input data-description="${index}" required maxlength="1000"
          value="${escape(task.description)}"></label>
        ${tasks.length > 1 ? `<button class="secondary small" type="button" data-remove="${index}"
          aria-label="Remove task ${index + 1}">Remove</button>` : ""}
      </div>`).join("");
    }

    drawTasks();
    fields.addEventListener("input", event => {
      tasks[Number(event.target.dataset.description)].description = event.target.value;
    });
    fields.addEventListener("click", event => {
      if (event.target.dataset.remove === undefined) return;
      tasks.splice(Number(event.target.dataset.remove), 1);
      drawTasks();
      form.querySelector("[data-add]").focus();
    });
    form.querySelector("[data-add]").addEventListener("click", () => {
      tasks.push({ description: "", assignees: [] });
      drawTasks();
      fields.querySelector("input:last-of-type[data-description='" + (tasks.length - 1) + "']").focus();
    });
    form.addEventListener("submit", event => {
      event.preventDefault();
      const input = detailsFrom(form);
      if (!input) return;
      for (const field of fields.querySelectorAll("input")) {
        if (!requiredText(field)) {
          formError(form, "Enter a description for each task.");
          return;
        }
      }
      project = input;
      tasks.forEach(task => { task.description = task.description.trim(); });
      assignments();
    });
  }

  function assignments() {
    openDialog("Assign tasks", `<form><p class="step">Step 2 of 3 · Assignments and dates</p>
      ${tasks.map((task, index) => `<fieldset data-assignment="${index}"><legend>${escape(task.description)}</legend>
        ${dateInput("Task due date", "dueDate", task.dueDate || project.dueDate, project.startDate, project.dueDate)}
        ${assigneeFields(task.assignees)}
      </fieldset>`).join("")}
      ${errorMarkup}${buttons("Continue", true)}</form>`);
    const form = dialog.querySelector("form");
    function capture() {
      form.querySelectorAll("[data-assignment]").forEach((section, index) => {
        tasks[index].dueDate = section.querySelector("[name=dueDate]").value;
        tasks[index].assignees = [...section.querySelectorAll("[name=assignee]:checked")].map(input => input.value);
      });
    }
    form.querySelector("[data-back]").onclick = () => { capture(); details(); };
    form.onsubmit = event => {
      event.preventDefault();
      capture();
      const missing = tasks.findIndex(task => !task.assignees.length);
      if (missing !== -1) {
        form.querySelector(`[data-assignment="${missing}"] [name=assignee]`).focus();
        formError(form, "Choose at least one team member for each task.");
        return;
      }
      review();
    };
  }

  function review() {
    openDialog("Review project", `<form><p class="step">Step 3 of 3 · Confirmation</p>
      <div><h3>${escape(project.name)}</h3><p class="project-description muted">${escape(project.description)}</p>
      <p>${date(project.startDate)} – ${date(project.dueDate)}</p></div>
      <div><h3>Tasks</h3><ul class="review-list">${tasks.map(task => `<li><strong>${escape(task.description)}</strong>
        <p class="task-meta">Due ${date(task.dueDate)} · ${task.assignees.map(escape).join(", ")}</p></li>`).join("")}</ul></div>
      ${errorMarkup}${buttons("Finish", true)}</form>`);
    const form = dialog.querySelector("form");
    form.querySelector("[data-back]").onclick = assignments;
    form.onsubmit = event => {
      event.preventDefault();
      save(form, "/projects", "POST", { ...project, tasks }, "Project created.");
    };
  }

  details();
}

function editProject(project) {
  openDialog("Edit project", `<form>${projectFields(project)}${errorMarkup}${buttons("Save changes")}</form>`);
  const form = dialog.querySelector("form");
  form.onsubmit = event => {
    event.preventDefault();
    const input = detailsFrom(form);
    if (input) save(form, `/projects/${project.id}`, "PUT", input, "Project updated.");
  };
}

function addTask(project) {
  openDialog("Add task", `<form><label>Task description<input name="description" required maxlength="1000"></label>
    ${dateInput("Task due date", "dueDate", project.dueDate, project.startDate, project.dueDate)}
    ${assigneeFields()}${errorMarkup}${buttons("Add task")}</form>`);
  const form = dialog.querySelector("form");
  form.onsubmit = event => {
    event.preventDefault();
    const { description, dueDate } = form.elements;
    const assignees = [...form.querySelectorAll("[name=assignee]:checked")].map(input => input.value);
    if (!requiredText(description)) return formError(form, "Enter a task description.");
    if (!assignees.length) {
      form.querySelector("[name=assignee]").focus();
      return formError(form, "Choose at least one team member.");
    }
    save(form, `/projects/${project.id}/tasks`, "POST",
      { description: description.value.trim(), dueDate: dueDate.value, assignees }, "Task added.");
  };
}

function editTask(project, task, action) {
  const isStatus = action === "status";
  const fields = isStatus ? `<label>Status<select name="status">${statuses.map(status =>
    `<option ${status === task.status ? "selected" : ""}>${status}</option>`).join("")}</select></label>`
    : dateInput("Task due date", "dueDate", task.dueDate, project.startDate, project.dueDate);
  openDialog(isStatus ? "Update task status" : "Change task due date", `<form>
    <div><h3>${escape(task.description)}</h3><p class="muted">${escape(project.name)}</p></div>
    ${fields}${errorMarkup}${buttons(isStatus ? "Save status" : "Save due date")}</form>`);
  const form = dialog.querySelector("form");
  form.onsubmit = event => {
    event.preventDefault();
    save(form, `/projects/${project.id}/tasks/${task.id}/${action}`, "PUT",
      Object.fromEntries(new FormData(form)), isStatus ? "Status updated." : "Due date updated.");
  };
}

$("create-project").onclick = wizard;
$("close-dialog").onclick = () => { if (!pending) dialog.close(); };
dialog.addEventListener("cancel", event => { if (pending) event.preventDefault(); });
$("project-list").addEventListener("click", event => {
  const button = event.target.closest("button[data-action]");
  if (!button) return;
  const project = workspace.projects.find(item => item.id === Number(button.dataset.project));
  const action = button.dataset.action;
  if (action === "edit") editProject(project);
  else if (action === "add") addTask(project);
  else editTask(project, project.tasks.find(task => task.id === Number(button.dataset.task)), action);
});

$("login-form").addEventListener("submit", async event => {
  event.preventDefault();
  const form = event.currentTarget;
  const button = form.querySelector("button");
  $("login-error").hidden = true;
  button.disabled = true;
  pending++;
  try {
    render(await api("/session", "POST", Object.fromEntries(new FormData(form))));
    form.reset();
    $("view-title").setAttribute("tabindex", "-1");
    $("view-title").focus();
  } catch (error) {
    formError(form, error.message);
  } finally {
    pending--;
    button.disabled = false;
  }
});

$("logout").onclick = async () => {
  pending++;
  $("logout").disabled = true;
  try {
    await api("/session", "DELETE");
    showLogin();
    $("login-form").elements.username.focus();
  } catch (error) {
    notify(error.message);
  } finally {
    $("logout").disabled = false;
    pending--;
  }
};

async function refresh(initial = false) {
  if (pending || dialog.open || (!initial && (!workspace || document.hidden))) return;
  pending++;
  try {
    const data = await api("/workspace");
    if (!dialog.open) render(data);
  } catch (error) {
    if (error.status === 401) showLogin();
    else if (initial) $("loading").textContent = "Unable to load the workspace. Reload the page to try again.";
  } finally {
    pending--;
  }
}

refresh(true);
setInterval(refresh, 2000);
document.addEventListener("visibilitychange", () => refresh());
