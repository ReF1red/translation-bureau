import {
  $,
  esc,
  data,
  params,
  input,
  select,
  checkbox,
  dateTime,
  heading,
  table,
  pager,
  modal,
  saveForm,
  bindForm,
  api,
  admin,
  statuses,
  states,
  roles,
  run,
  notice,
  beginView,
} from "./common.js";

export async function clientsView() {
  const current = beginView("clients");
  const rows = await api("/clients");
  if (!current()) return;
  $("#main").innerHTML =
    heading("Клиенты", admin() ? '<button class="primary" id="add">+ Новый клиент</button>' : "") +
    table(
      ["Имя", "Почта", "Телефон", "Состояние", ...(admin() ? [""] : [])],
      rows.map((c) => [
        esc(c.name),
        esc(c.email),
        esc(c.phone || "—"),
        c.active ? "Активен" : "Отключён",
        ...(admin() ? [`<button data-id="${c.id}">Изменить</button>`] : []),
      ]),
    );
  if (!admin()) return;
  function form(c = {}) {
    modal(
      c.id ? "Изменить клиента" : "Новый клиент",
      saveForm(
        input("name", "Имя", c.name, "text", 'required maxlength="64"') +
          input("email", "Почта", c.email, "email", 'required maxlength="64"') +
          input("phone", "Телефон", c.phone, "tel", 'maxlength="30"') +
          checkbox("active", "Активен", c.active ?? true),
      ),
    );
    bindForm("#edit-form", async (f) => {
      await api("/clients" + (c.id ? "/" + c.id : ""), {
        method: c.id ? "PUT" : "POST",
        body: { ...data(f), active: f.elements.active.checked },
      });
      $("#dialog").close();
      await clientsView();
      notice("Клиент сохранён");
    });
  }
  $("#add").onclick = () => form();
  document
    .querySelectorAll("[data-id]")
    .forEach((b) => (b.onclick = () => form(rows.find((c) => String(c.id) === b.dataset.id))));
}

export async function analyticsView() {
  const current = beginView("analytics");
  const a = await api("/analytics/summary");
  if (!current()) return;
  const metrics = {
    "Всего заказов": a.total,
    "Вне архива": a.active,
    "В архиве": a.archived,
    Срочных: a.urgent,
    "Среднее число слов": Math.round(a.averageWordCount * 10) / 10,
  };
  const groups = (title, rows) =>
    '<section class="panel"><h2>' + title + "</h2>" + table(["Группа", "Заказы"], rows) + "</section>";
  $("#main").innerHTML =
    heading("Аналитика") +
    '<div class="cards">' +
    Object.entries(metrics)
      .map(([k, v]) => `<div class="metric"><small>${k}</small><strong>${v}</strong></div>`)
      .join("") +
    "</div>" +
    groups(
      "По клиентам",
      a.byClient.map((c) => [esc(c.name), c.count]),
    ) +
    '<div class="grid">' +
    groups(
      "По статусам",
      Object.entries(a.byStatus).map(([k, v]) => [esc(statuses[k]), v]),
    ) +
    groups(
      "По срокам",
      Object.entries(a.byDeadlineState).map(([k, v]) => [esc(states[k]), v]),
    ) +
    "</div>";
}
let userPage = 0;
export async function staffView() {
  const current = beginView("staff");
  const r = await api("/admin/users?" + params({ page: userPage, size: 10 }));
  if (!current()) return;
  $("#main").innerHTML =
    heading("Сотрудники", '<button class="primary" id="add">+ Новый сотрудник</button>') +
    table(
      ["Имя", "Логин", "Роль", "Состояние", "Действия"],
      r.content.map((u) => [
        esc(u.displayName),
        esc(u.email),
        esc(roles[u.role]),
        (u.active ? "Активен" : "Отключён") + (u.passwordChangeRequired ? " · Временный пароль" : ""),
        `<button data-edit="${u.id}">Изменить</button> <button data-reset="${u.id}">Сбросить пароль</button>`,
      ]),
    ) +
    '<div class="pager" id="pager"></div>';
  pager(r, (n) => {
    userPage = n;
    return staffView();
  });
  function form(u = {}) {
    modal(
      u.id ? "Изменить сотрудника" : "Новый сотрудник",
      saveForm(
        input("displayName", "Имя", u.displayName, "text", 'required maxlength="100"') +
          input("email", "Логин (почта)", u.email, "email", 'required maxlength="254"') +
          select("role", "Роль", roles, u.role || "VIEWER") +
          (u.id
            ? checkbox("active", "Активен", u.active)
            : input(
                "temporaryPassword",
                "Временный пароль",
                "",
                "password",
                'required minlength="4" maxlength="72" autocomplete="new-password"',
              )),
      ),
    );
    bindForm("#edit-form", async (f) => {
      const body = data(f);
      if (u.id) body.active = f.elements.active.checked;
      await api("/admin/users" + (u.id ? "/" + u.id : ""), { method: u.id ? "PUT" : "POST", body });
      $("#dialog").close();
      await staffView();
      notice("Сотрудник сохранён");
    });
  }
  $("#add").onclick = () => form();
  document
    .querySelectorAll("[data-edit]")
    .forEach((b) => (b.onclick = () => form(r.content.find((u) => u.id === b.dataset.edit))));
  document.querySelectorAll("[data-reset]").forEach(
    (b) =>
      (b.onclick = () => {
        modal(
          "Сбросить пароль",
          saveForm(
            input(
              "temporaryPassword",
              "Новый временный пароль",
              "",
              "password",
              'required minlength="4" maxlength="72" autocomplete="new-password"',
            ),
          ),
        );
        bindForm("#edit-form", async (f) => {
          await api("/admin/users/" + b.dataset.reset + "/reset-password", { method: "POST", body: data(f) });
          $("#dialog").close();
          await staffView();
          notice("Временный пароль установлен");
        });
      }),
  );
}
let auditQuery = { q: "", sort: "createdAt", direction: "DESC", page: 0, size: 10 };
export async function auditView() {
  const current = beginView("audit");
  const r = await api("/admin/audit?" + params(auditQuery));
  if (!current()) return;
  $("#main").innerHTML =
    heading("Журнал действий") +
    '<form id="audit-search" class="bar">' +
    input("q", "Поиск", auditQuery.q) +
    select(
      "sort",
      "Сортировка",
      { createdAt: "Время", eventType: "Действие", entityType: "Объект" },
      auditQuery.sort,
    ) +
    select("direction", "Порядок", { DESC: "По убыванию", ASC: "По возрастанию" }, auditQuery.direction) +
    "<button>Найти</button></form>" +
    table(
      ["Время", "Сотрудник", "Действие", "Объект", "Описание"],
      r.content.map((a) => [
        esc(dateTime(a.createdAt)),
        esc(a.staffName || "—"),
        esc(a.eventType),
        `<details><summary>${esc(a.entityType)}</summary><small>Объект: ${esc(a.entityId || "—")}<br>Запрос: ${esc(a.correlationId || "—")}</small></details>`,
        esc(a.description),
      ]),
    ) +
    '<div id="pager" class="pager"></div>';
  bindForm("#audit-search", (f) => {
    auditQuery = { ...auditQuery, ...data(f), page: 0 };
    return auditView();
  });
  pager(r, (n) => {
    auditQuery.page = n;
    return auditView();
  });
}
