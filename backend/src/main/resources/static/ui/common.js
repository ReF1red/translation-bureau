export const $ = (s, root = document) => root.querySelector(s);
export const esc = (value) =>
  String(value ?? "").replace(
    /[&<>"']/g,
    (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" })[c],
  );
export const roles = { VIEWER: "Наблюдатель", MANAGER: "Менеджер", ADMIN: "Администратор" };
export const statuses = {
  NEW: "Новый",
  IN_PROGRESS: "В работе",
  COMPLETED: "Завершён",
  CANCELLED: "Отменён",
};
export const states = { ON_TIME: "В срок", OVERDUE: "Просрочен", CLOSED: "Закрыт" };
export const data = (form) => Object.fromEntries(new FormData(form));
export const params = (obj) =>
  new URLSearchParams(Object.entries(obj).filter(([, v]) => v !== "" && v != null)).toString();
export const options = (dict, selected) =>
  Object.entries(dict)
    .map(
      ([k, v]) =>
        '<option value="' +
        esc(k) +
        '"' +
        (String(selected) === k ? " selected" : "") +
        ">" +
        esc(v) +
        "</option>",
    )
    .join("");
export const input = (name, label, value = "", type = "text", attrs = "") =>
  "<label>" +
  label +
  '<input name="' +
  name +
  '" type="' +
  type +
  '" value="' +
  esc(value) +
  '" ' +
  attrs +
  "></label>";
export const select = (name, label, dict, value) =>
  "<label>" + label + '<select name="' + name + '">' + options(dict, value) + "</select></label>";
export const checkbox = (name, label, checked = false) =>
  '<label class="check"><input type="checkbox" name="' +
  name +
  '" ' +
  (checked ? "checked" : "") +
  ">" +
  label +
  "</label>";
export const dateTime = (value) => new Date(value).toLocaleString("ru-RU");
export const pill = (value) => '<span class="pill">' + esc(value) + "</span>";
export const heading = (title, actions = "") =>
  '<header class="heading"><h1>' + title + '</h1><div class="bar">' + actions + "</div></header>";
export function table(headers, rows) {
  if (!rows.length) return '<div class="table empty">Записей нет.</div>';
  return (
    '<div class="scroll table"><table><thead><tr>' +
    headers.map((x) => "<th>" + x + "</th>").join("") +
    "</tr></thead><tbody>" +
    rows.map((row) => "<tr>" + row.map((x) => "<td>" + x + "</td>").join("") + "</tr>").join("") +
    "</tbody></table></div>"
  );
}
export function pager(result, change) {
  const el = $("#pager");
  const btn = (name, text, off) =>
    '<button data-page="' + name + '" ' + (off ? "disabled" : "") + ">" + text + "</button>";
  el.innerHTML =
    "<span>Записей: " +
    result.totalElements +
    " · Страница " +
    (result.page + 1) +
    " из " +
    Math.max(1, result.totalPages) +
    "</span>" +
    btn(-1, "Назад", result.page === 0) +
    btn(1, "Далее", result.page + 1 >= result.totalPages);
  el.querySelectorAll("button").forEach(
    (b) => (b.onclick = () => run(() => change(result.page + Number(b.dataset.page)))),
  );
}
let timer;
export function notice(msg) {
  const n = $("#notice");
  n.textContent = msg;
  n.hidden = false;
  clearTimeout(timer);
  timer = setTimeout(() => (n.hidden = true), 6000);
}
export async function run(fn) {
  try {
    await fn();
  } catch (err) {
    if (err.name === "AbortError") return;
    if ($("#dialog").open) $("#dialog .error").textContent = err.message;
    else notice(err.message);
  }
}
export function modal(title, html) {
  const dialog = $("#dialog");
  $("#dialog-body").innerHTML =
    '<div class="heading"><h2>' +
    esc(title) +
    '</h2><button type="button" id="close-dialog">Закрыть</button></div>' +
    html;
  $("#dialog .error").textContent = "";
  $("#close-dialog").onclick = () => dialog.close();
  if (!dialog.open) dialog.showModal();
}
export function bindForm(selector, handler) {
  const f = $(selector);
  f.onsubmit = (e) => {
    e.preventDefault();
    if (f.dataset.busy) return;
    f.dataset.busy = "1";
    const b = e.submitter;
    if (b) b.disabled = true;
    run(() => handler(f)).finally(() => {
      delete f.dataset.busy;
      if (b) b.disabled = false;
    });
  };
}
export function saveForm(fields, text = "Сохранить") {
  return (
    '<form id="edit-form"><div class="grid">' +
    fields +
    '</div><div class="bar end"><button class="primary">' +
    text +
    "</button></div></form>"
  );
}
let session = JSON.parse(sessionStorage.getItem("bureau_session") || "null");
export const user = () => session?.user;
let sessionGeneration = 0;
let latestView = 0;
export function beginView(section) {
  const number = ++latestView;
  const generation = sessionGeneration;
  return () =>
    generation === sessionGeneration &&
    number === latestView &&
    !!user() &&
    !user().passwordChangeRequired &&
    location.hash === "#" + section;
}
export const canEdit = () => ["ADMIN", "MANAGER"].includes(user()?.role);
export const admin = () => user()?.role === "ADMIN";
export function setSession(value) {
  if (session?.user.id !== value?.user.id) sessionGeneration++;
  session = value;
  if (value) sessionStorage.setItem("bureau_session", JSON.stringify(value));
  else sessionStorage.removeItem("bureau_session");
}
let refreshing;
export async function api(path, { method = "GET", body, raw = false } = {}, retry = true) {
  const generation = sessionGeneration;
  const h = {};
  if (session) h.Authorization = "Bearer " + session.accessToken;
  const multipart = body instanceof FormData;
  if (body && !multipart) h["Content-Type"] = "application/json";
  const r = await fetch("/api" + path, {
    method,
    headers: h,
    body: body ? (multipart ? body : JSON.stringify(body)) : undefined,
  });
  if (generation !== sessionGeneration) throw new DOMException("Сеанс изменился", "AbortError");
  if (r.status === 401 && session && retry && !path.startsWith("/auth/")) {
    const current = session;
    if (!refreshing)
      refreshing = api(
        "/auth/refresh",
        { method: "POST", body: { refreshToken: current.refreshToken } },
        false,
      )
        .then((next) => {
          if (session === current) setSession(next);
        })
        .catch((err) => {
          if (session === current) {
            setSession(null);
            window.dispatchEvent(new Event("bureau-login"));
          }
          throw err;
        })
        .finally(() => (refreshing = null));
    await refreshing;
    if (generation !== sessionGeneration) throw new DOMException("Сеанс изменился", "AbortError");
    return api(path, { method, body, raw }, false);
  }
  if (!r.ok) {
    const error = await r.json().catch(() => ({}));
    throw new Error(error.message || "Ошибка запроса (" + r.status + ").");
  }
  return raw ? r.blob() : r.status === 204 ? null : r.json();
}
export const refreshToken = () => session?.refreshToken;
