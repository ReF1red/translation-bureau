import {
  $,
  esc,
  roles,
  user,
  admin,
  setSession,
  refreshToken,
  api,
  bindForm,
  data,
  input,
  run,
  notice,
  modal,
  saveForm,
} from "./common.js";
import { ordersView } from "./orders.js";
import { clientsView, analyticsView, staffView, auditView } from "./office.js";

const sections = {
  orders: ["Заказы", ordersView],
  clients: ["Клиенты", clientsView],
  analytics: ["Аналитика", analyticsView],
  staff: ["Сотрудники", staffView],
  audit: ["Журнал действий", auditView],
};
const brand = '<div class="brand"><span class="mark" aria-hidden="true">Б</span>Бюро переводов</div>';
const password = (name, label, mode) =>
  input(name, label, "", "password", `required minlength="4" maxlength="72" autocomplete="${mode}"`);

function loginView(change = false) {
  $("#sidebar").hidden = true;
  $("nav").replaceChildren();
  $("#account").replaceChildren();
  const fields = change
    ? password("currentPassword", "Текущий пароль", "current-password") +
      password("newPassword", "Новый пароль", "new-password")
    : input("email", "Почта", "", "email", 'autocomplete="username" required') +
      password("password", "Пароль", "current-password");
  $("#main").innerHTML =
    `<section class="login">${brand}<h1>${change ? "Смена пароля" : "Вход"}</h1>${change ? "<p>Для первого входа выберите новый пароль.</p>" : ""}
        <form id="login">${fields}<button class="primary">${change ? "Сохранить" : "Войти"}</button></form>${change ? '<button id="back">Другой аккаунт</button>' : ""}</section>`;
  bindForm("#login", async (f) => {
    if (change) {
      await api("/auth/change-password", { method: "POST", body: data(f) });
      setSession(null);
      notice("Пароль изменён. Войдите снова.");
    } else setSession(await api("/auth/login", { method: "POST", body: data(f) }));
    await route();
  });
  if (change) $("#back").onclick = logout;
}
async function logout() {
  try {
    if (refreshToken()) await api("/auth/logout", { method: "POST", body: { refreshToken: refreshToken() } });
  } finally {
    setSession(null);
    await route();
  }
}
async function route() {
  if ($("#dialog").open) $("#dialog").close();
  if (!user() || user().passwordChangeRequired) {
    loginView(!!user());
    return;
  }
  const key = location.hash.slice(1);
  if (!sections[key] || (!admin() && ["staff", "audit"].includes(key))) {
    location.hash = "orders";
    return;
  }
  $("#sidebar").hidden = false;
  $("nav").innerHTML = Object.entries(sections)
    .filter(([k]) => admin() || !["staff", "audit"].includes(k))
    .map(
      ([k, [name]]) =>
        `<button data-section="${k}" ${k === key ? 'aria-current="page"' : ""}>${name}</button>`,
    )
    .join("");
  $("nav")
    .querySelectorAll("button")
    .forEach(
      (b) =>
        (b.onclick = () => {
          location.hash = b.dataset.section;
        }),
    );
  $("#account").innerHTML =
    `${esc(user().displayName)}<br><small>${esc(roles[user().role])}</small>` +
    (admin()
      ? '<div><a style="color:inherit" href="/swagger-ui.html" target="_blank" rel="noopener">Swagger</a></div>'
      : "") +
    '<button id="password">Сменить пароль</button><button id="logout">Выйти</button>';
  $("#logout").onclick = () => run(logout);
  $("#password").onclick = () => {
    modal(
      "Сменить пароль",
      saveForm(
        password("currentPassword", "Текущий пароль", "current-password") +
          password("newPassword", "Новый пароль", "new-password"),
      ),
    );
    bindForm("#edit-form", async (f) => {
      await api("/auth/change-password", { method: "POST", body: data(f) });
      setSession(null);
      await route();
      notice("Войдите с новым паролем");
    });
  };
  $("#main").innerHTML = '<p class="sub">Загрузка…</p>';
  await sections[key][1]();
}
$("#dialog").addEventListener("close", () => {
  if (!$("#dialog").open) $("#dialog-body").replaceChildren();
});
window.addEventListener("hashchange", () => run(route));
window.addEventListener("bureau-login", () => run(route));
run(route);
