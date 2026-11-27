import {
  $,
  esc,
  data,
  params,
  options,
  input,
  select,
  checkbox,
  dateTime,
  pill,
  heading,
  table,
  pager,
  modal,
  saveForm,
  bindForm,
  api,
  canEdit,
  beginView,
  admin,
  statuses,
  states,
  run,
  notice,
} from "./common.js";

let filters = { archived: "false", sort: "createdAt", direction: "DESC", size: "10" };
let page = 0,
  clients = [],
  selected = new Set();
const clientOptions = () =>
  Object.fromEntries(clients.map((c) => [c.id, c.name + (c.active ? "" : " (отключён)")]));
const any = (dict) => ({ "": "Все", ...dict });
const flag = any({ true: "Да", false: "Нет" });
const actionNames = {
  ARCHIVE: "В архив",
  RESTORE: "Восстановить",
  CHANGE_STATUS: "Сменить статус",
  ADD_TAG: "Добавить тег",
  REMOVE_TAG: "Снять тег",
};

export async function ordersView() {
  const current = beginView("orders");
  const [result, directory] = await Promise.all([
    api("/orders?" + params({ ...filters, page })),
    api("/clients"),
  ]);
  if (!current()) return;
  clients = directory;
  if (page > 0 && !result.content.length) {
    page--;
    return ordersView();
  }
  selected.clear();
  const f = filters;
  const fields =
    select("clientId", "Клиент", any(clientOptions()), f.clientId) +
    select("status", "Статус", any(statuses), f.status) +
    select("urgent", "Срочно", flag, f.urgent) +
    select("deadlineState", "Состояние срока", any(states), f.deadlineState) +
    input("tag", "Тег", f.tag) +
    select("archived", "Архив", { false: "Текущие", true: "Архив", "": "Все" }, f.archived) +
    select(
      "wordsOp",
      "Число слов",
      { EQ: "Равно", NE: "Не равно", GT: "Больше", GTE: "Не меньше", LT: "Меньше", LTE: "Не больше" },
      f.wordsOp,
    ) +
    input("words", "Количество", f.words, "number", 'min="0"') +
    select(
      "sort",
      "Сортировка",
      { createdAt: "Создание", price: "Цена", deadline: "Срок", wordCount: "Объём", orderNumber: "Номер" },
      f.sort,
    ) +
    select("direction", "Порядок", { DESC: "По убыванию", ASC: "По возрастанию" }, f.direction) +
    select("size", "На странице", { 5: 5, 10: 10, 20: 20, 50: 50 }, f.size);
  $("#main").innerHTML =
    heading("Заказы", canEdit() ? '<button id="new" class="primary">+ Новый заказ</button>' : "") +
    `<form id="search"><div class="bar"><label>Поиск<input name="q" placeholder="Номер, название, описание" value="${esc(f.q)}"></label><button>Найти</button></div>
        <details class="filters" ${Object.entries(f).some(([k, v]) => v && !["q", "size", "sort", "direction", "archived"].includes(k)) || f.archived !== "false" ? "open" : ""}><summary>Фильтры и сортировка</summary>
        <div class="grid">${fields}</div><div class="bar"><button>Применить</button><button type="button" id="clear">Сбросить</button></div></details></form>` +
    `<div class="bar"><button id="export">Скачать CSV</button>${canEdit() ? '<button id="import">Импорт CSV</button><button id="bulk" disabled>Массовое действие</button>' : ""}</div>` +
    table(
      [
        ...(canEdit() ? ['<input type="checkbox" id="all" aria-label="Выбрать всю страницу">'] : []),
        "Заказ",
        "Клиент",
        "Статус",
        "Срок",
        "Слов",
        "Стоимость, ₽",
      ],
      result.content.map((o) => [
        ...(canEdit()
          ? [
              `<input class="pick" type="checkbox" value="${esc(o.id)}" aria-label="Выбрать ${esc(o.orderNumber)}">`,
            ]
          : []),
        `<button class="link open" data-id="${esc(o.id)}">${esc(o.title)}</button><br><small>${esc(o.orderNumber)}${o.urgent ? " · Срочно" : ""}${o.archived ? " · Архив" : ""}</small>`,
        esc(o.clientName),
        pill(statuses[o.status]),
        `${esc(o.deadline)}<br><small>${esc(states[o.deadlineState])}</small>`,
        esc(o.wordCount),
        esc(o.price),
      ]),
    ) +
    '<div id="pager" class="pager"></div>';
  pager(result, (n) => {
    page = n;
    return ordersView();
  });
  bindForm("#search", (form) => {
    filters = data(form);
    if (!filters.words) delete filters.wordsOp;
    page = 0;
    return ordersView();
  });
  $("#clear").onclick = () => {
    filters = { archived: "false", sort: "createdAt", direction: "DESC", size: "10" };
    page = 0;
    run(ordersView);
  };
  document.querySelectorAll(".open").forEach((b) => (b.onclick = () => run(() => card(b.dataset.id))));
  $("#export").onclick = () =>
    run(async () => {
      const blob = await api("/orders/export?" + params(filters), { raw: true });
      const url = URL.createObjectURL(blob),
        link = document.createElement("a");
      link.href = url;
      link.download = "orders.csv";
      link.click();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
    });
  if (!canEdit()) return;
  $("#new").onclick = () => orderForm();
  $("#import").onclick = importForm;
  $("#bulk").onclick = bulkForm;
  function selectRows() {
    const rows = [...document.querySelectorAll(".pick")];
    selected = new Set(rows.filter((x) => x.checked).map((x) => x.value));
    $("#bulk").disabled = !selected.size;
    if ($("#all")) $("#all").checked = !!rows.length && selected.size === rows.length;
  }
  document.querySelectorAll(".pick").forEach((i) => (i.onchange = selectRows));
  if ($("#all"))
    $("#all").onchange = (e) => {
      document.querySelectorAll(".pick").forEach((i) => (i.checked = e.target.checked));
      selectRows();
    };
}

function orderForm(o = {}) {
  const choices = Object.fromEntries(
    clients.filter((c) => c.active || c.id === o.clientId).map((c) => [c.id, c.name]),
  );
  const allowed =
    o.status === "IN_PROGRESS"
      ? ["IN_PROGRESS", "COMPLETED", "CANCELLED"]
      : ["NEW", "IN_PROGRESS", "CANCELLED"];
  const fields =
    input("title", "Название", o.title, "text", 'required maxlength="200"') +
    select("clientId", "Клиент", choices, o.clientId) +
    input("sourceLanguage", "Язык оригинала", o.sourceLanguage, "text", 'required maxlength="50"') +
    input("targetLanguage", "Язык перевода", o.targetLanguage, "text", 'required maxlength="50"') +
    input("wordCount", "Количество слов", o.wordCount, "number", 'min="1" required') +
    input("price", "Стоимость, ₽", o.price, "number", 'step="0.01" min="0" required') +
    input("deadline", "Срок", o.deadline, "date", "required") +
    (o.id
      ? select("status", "Статус", Object.fromEntries(allowed.map((k) => [k, statuses[k]])), o.status)
      : "") +
    input("tags", "Теги через |", (o.tags || []).join("|")) +
    checkbox("urgent", "Срочный заказ", o.urgent) +
    `<label class="wide">Описание<textarea name="description" rows="2">${esc(o.description)}</textarea></label>`;
  modal(o.id ? "Изменить заказ" : "Новый заказ", saveForm(fields));
  bindForm("#edit-form", async (form) => {
    const v = data(form);
    v.clientId = Number(v.clientId);
    v.wordCount = Number(v.wordCount);
    v.urgent = form.elements.urgent.checked;
    v.tags = v.tags
      .split("|")
      .map((x) => x.trim())
      .filter(Boolean);
    if (o.id) v.version = o.version;
    const saved = await api(o.id ? "/orders/" + o.id : "/orders", { method: o.id ? "PUT" : "POST", body: v });
    await ordersView();
    await card(saved.id);
    notice("Заказ сохранён");
  });
}
async function card(id) {
  const path = "/orders/" + id;
  const [o, notes] = await Promise.all([api(path), api(path + "/notes")]);
  const change = canEdit() && !o.archived && !["COMPLETED", "CANCELLED"].includes(o.status);
  const attrs = {
    Клиент: o.clientName,
    Статус: statuses[o.status],
    Языки: o.sourceLanguage + " → " + o.targetLanguage,
    Срок: o.deadline + " · " + states[o.deadlineState],
    "Объём и цена": o.wordCount + " слов · " + o.price + " ₽",
    Срочность: o.urgent ? "Срочно" : "Обычный заказ",
    Теги: o.tags.join(", ") || "—",
    Описание: o.description || "—",
  };
  modal(
    o.orderNumber + (o.archived ? " · Архив" : ""),
    `<h2>${esc(o.title)}</h2><dl>${Object.entries(attrs)
      .map(([k, v]) => `<dt>${k}</dt><dd class="wrap">${esc(v)}</dd>`)
      .join("")}</dl>
        <div class="bar">${change ? '<button id="edit">Изменить</button>' : ""}${canEdit() ? `<button id="archive">${o.archived ? "Восстановить" : "В архив"}</button>` : ""}
        ${admin() && o.archived ? '<button id="permanent" class="danger">Удалить навсегда</button>' : ""}</div><hr><div class="bar"><h2>Заметки</h2>
        ${canEdit() && !o.archived ? '<button id="add-note">Добавить заметку</button>' : ""}</div>` +
      (notes
        .map(
          (
            n,
          ) => `<article class="note"><small>${n.pinned ? "Закреплена · " : ""}${esc(n.authorName)} · ${esc(dateTime(n.createdAt))}</small><p>${esc(n.body)}</p>
        ${canEdit() && !o.archived ? `<button data-note="${n.id}">Изменить заметку</button> <button data-drop="${n.id}">Удалить заметку</button>` : ""}</article>`,
        )
        .join("") || '<p class="sub">Заметок пока нет.</p>'),
  );
  if (change) $("#edit").onclick = () => orderForm(o);
  if ($("#archive"))
    $("#archive").onclick = () =>
      run(async () => {
        await api(path + (o.archived ? "/restore" : "") + "?version=" + o.version, {
          method: o.archived ? "POST" : "DELETE",
        });
        $("#dialog").close();
        await ordersView();
        notice(o.archived ? "Заказ восстановлен" : "Заказ в архиве");
      });
  if ($("#permanent"))
    $("#permanent").onclick = () =>
      run(async () => {
        if (!confirm("Удалить заказ и его заметки навсегда?")) return;
        await api(path + "/permanent?version=" + o.version, { method: "DELETE" });
        $("#dialog").close();
        await ordersView();
        notice("Заказ удалён");
      });
  function noteForm(n = {}) {
    modal(
      n.id ? "Изменить заметку" : "Новая заметка",
      saveForm(
        `<label class="wide">Текст<textarea name="body" required maxlength="4000">${esc(n.body)}</textarea></label>` +
          checkbox("pinned", "Закрепить", n.pinned),
      ),
    );
    bindForm("#edit-form", async (f) => {
      await api(path + "/notes" + (n.id ? "/" + n.id : ""), {
        method: n.id ? "PUT" : "POST",
        body: { body: f.elements.body.value, pinned: f.elements.pinned.checked },
      });
      await card(id);
    });
  }
  if ($("#add-note")) $("#add-note").onclick = () => noteForm();
  document
    .querySelectorAll("[data-note]")
    .forEach((b) => (b.onclick = () => noteForm(notes.find((n) => n.id === b.dataset.note))));
  document.querySelectorAll("[data-drop]").forEach(
    (b) =>
      (b.onclick = () =>
        run(async () => {
          if (confirm("Удалить заметку?")) {
            await api(path + "/notes/" + b.dataset.drop, { method: "DELETE" });
            await card(id);
          }
        })),
  );
}
function bulkForm() {
  const ids = [...selected];
  modal(
    "Массовое действие",
    saveForm(
      select("action", "Действие", actionNames) +
        select("status", "Новый статус", statuses) +
        input("tag", "Тег"),
      "Применить к выбранным (" + ids.length + ")",
    ),
  );
  const f = $("#edit-form");
  function fields() {
    f.elements.status.parentElement.hidden = f.elements.action.value !== "CHANGE_STATUS";
    f.elements.tag.parentElement.hidden = !["ADD_TAG", "REMOVE_TAG"].includes(f.elements.action.value);
  }
  f.elements.action.onchange = fields;
  fields();
  bindForm("#edit-form", async (form) => {
    const v = data(form);
    const r = await api("/orders/bulk", { method: "POST", body: { ...v, ids } });
    await ordersView();
    modal(
      "Результат операции",
      `<p>Выполнено: ${r.succeeded.length}. Ошибок: ${Object.keys(r.errors).length}.</p>` +
        Object.entries(r.errors)
          .map(([k, v]) => `<p>${esc(k)} · ${esc(v)}</p>`)
          .join(""),
    );
  });
}
function importForm() {
  modal(
    "Импорт CSV",
    saveForm(
      input("file", "Файл CSV", "", "file", 'accept=".csv,text/csv" required') +
        select("mode", "Режим", { CREATE_ONLY: "Только новые", UPSERT: "Создать или обновить по номеру" }),
      "Проверить файл",
    ),
  );
  bindForm("#edit-form", async (f) => {
    const body = new FormData();
    body.append("file", f.elements.file.files[0]);
    const r = await api("/orders/import/preview?mode=" + f.elements.mode.value, { method: "POST", body });
    modal(
      "Проверка CSV",
      `<p>Корректных строк: ${r.validRows}. Ошибок: ${r.invalidRows}.</p>` +
        r.errors.map((e) => `<p>Строка ${e.row} · ${esc(e.message)}</p>`).join("") +
        (r.previewId
          ? '<button class="primary" id="apply">Применить импорт</button>'
          : '<button id="again">Выбрать другой файл</button>'),
    );
    if ($("#again")) $("#again").onclick = importForm;
    if ($("#apply"))
      $("#apply").onclick = (e) =>
        run(async () => {
          const b = e.currentTarget;
          b.disabled = true;
          try {
            const a = await api("/orders/import/apply", { method: "POST", body: { previewId: r.previewId } });
            await ordersView();
            modal(
              "Импорт завершён",
              `<p>Создано: ${a.created}. Обновлено: ${a.updated}. Без изменений: ${a.unchanged}.</p>`,
            );
          } finally {
            b.disabled = false;
          }
        });
  });
}
