const form = document.querySelector("#filter-form");
const grid = document.querySelector("#community-grid");
const resultCount = document.querySelector("#result-count");
const dialog = document.querySelector("#create-dialog");
const createForm = document.querySelector("#create-form");
const params = new URLSearchParams(window.location.search);
const allowedParams = ["title", "game", "author", "minMembers", "maxMembers", "minPosts", "maxPosts", "sort", "direction"];

for (const [key, value] of params) {
  const field = form.elements.namedItem(key);
  if (field) field.value = value;
}
if (!form.elements.direction.value) form.elements.direction.value = "asc";

function currentParams() {
  const result = new URLSearchParams();
  for (const key of allowedParams) {
    const field = form.elements.namedItem(key);
    if (field && field.value.trim()) result.set(key, field.value.trim());
  }
  return result;
}

function updateAddress() {
  const query = currentParams().toString();
  history.replaceState(null, "", query ? `/?${query}` : "/");
}

function escapeHtml(value = "") {
  return String(value).replace(/[&<>"']/g, char => ({
    "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;"
  })[char]);
}

function formatNumber(number) {
  return new Intl.NumberFormat("ru-RU").format(number);
}

function renderCard(topic) {
  const initials = [...(topic.author || "?")].slice(0, 1).join("").toUpperCase();
  return `<article class="community-card">
    <div class="card-top"><span class="game-tag"><span class="game-icon">✳</span>${escapeHtml(topic.game)}</span>
      <div class="card-actions">
        <button class="edit-button" data-edit="${escapeHtml(topic.id)}" aria-label="Редактировать сообщество ${escapeHtml(topic.title)}" title="Редактировать">✎</button>
        <button class="delete-button" data-delete="${escapeHtml(topic.id)}" aria-label="Удалить сообщество ${escapeHtml(topic.title)}" title="Удалить">×</button>
      </div>
    </div>
    <h3>${escapeHtml(topic.title)}</h3>
    <p class="description">${escapeHtml(topic.description)}</p>
    <div class="card-footer"><div class="author"><span class="avatar">${escapeHtml(initials)}</span>${escapeHtml(topic.author)}</div>
      <div class="card-stats"><span><span class="stat-icon">♙</span>${formatNumber(topic.memberCount)}</span><span><span class="stat-icon">▤</span>${formatNumber(topic.postCount)}</span></div>
    </div>
  </article>`;
}

function renderChips() {
  const labels = {
    title: "Название", game: "Игра", author: "Автор",
    minMembers: "Участники от", maxMembers: "Участники до",
    minPosts: "Сообщения от", maxPosts: "Сообщения до"
  };
  const container = document.querySelector("#active-filters");
  container.innerHTML = "";
  for (const key of Object.keys(labels)) {
    const value = form.elements.namedItem(key).value.trim();
    if (value) container.insertAdjacentHTML("beforeend", `<span class="filter-chip">${labels[key]}: <b>${escapeHtml(value)}</b></span>`);
  }
}

async function loadTopics(updateUrl = true) {
  if (updateUrl) updateAddress();
  renderChips();
  document.querySelector("#error-state").hidden = true;
  try {
    const response = await fetch(`/api/forums?${currentParams().toString()}`);
    if (!response.ok) throw new Error("Не удалось загрузить сообщества. Проверь подключение к MongoDB.");
    const topics = await response.json();
    grid.innerHTML = topics.map(renderCard).join("");
    document.querySelector("#empty-state").hidden = topics.length !== 0;
    resultCount.textContent = `${formatNumber(topics.length)} ${plural(topics.length, "сообщество", "сообщества", "сообществ")}`;
    document.querySelector("#hero-count").textContent = formatNumber(topics.length);
  } catch (error) {
    grid.innerHTML = "";
    document.querySelector("#empty-state").hidden = true;
    document.querySelector("#error-state").textContent = error.message;
    document.querySelector("#error-state").hidden = false;
    resultCount.textContent = "Нет соединения";
  }
}

function plural(value, one, few, many) {
  const n = Math.abs(value) % 100;
  const last = n % 10;
  if (n > 10 && n < 20) return many;
  if (last > 1 && last < 5) return few;
  if (last === 1) return one;
  return many;
}

form.addEventListener("submit", event => {
  event.preventDefault();
  loadTopics();
});
document.querySelector("#sort").addEventListener("change", () => loadTopics());
document.querySelector("#sort-direction").addEventListener("click", () => {
  const direction = form.elements.direction;
  direction.value = direction.value === "asc" ? "desc" : "asc";
  document.querySelector("#sort-direction").textContent = direction.value === "asc" ? "↑" : "↓";
  loadTopics();
});
document.querySelector("#reset-filters").addEventListener("click", () => {
  form.reset();
  form.elements.direction.value = "asc";
  document.querySelector("#sort-direction").textContent = "↑";
  loadTopics();
});
document.querySelector("#open-create").addEventListener("click", () => {
  createForm.reset();
  createForm.elements.id.value = "";
  document.querySelector("#dialog-eyebrow").textContent = "НОВЫЕ ЗНАКОМСТВА";
  document.querySelector("#dialog-title").innerHTML = 'Создать <span>сообщество</span>';
  document.querySelector("#submit-label").textContent = "Создать сообщество";
  document.querySelector("#form-error").textContent = "";
  dialog.showModal();
});
document.querySelector("#close-create").addEventListener("click", () => dialog.close());
dialog.addEventListener("click", event => {
  if (event.target === dialog) dialog.close();
});

createForm.addEventListener("submit", async event => {
  event.preventDefault();
  const error = document.querySelector("#form-error");
  error.textContent = "";
  const data = Object.fromEntries(new FormData(createForm));
  const id = data.id;
  delete data.id;
  data.memberCount = Number(data.memberCount);
  data.postCount = Number(data.postCount);
  try {
    const response = await fetch(id ? `/api/forums/${encodeURIComponent(id)}` : "/api/forums", {
      method: id ? "PUT" : "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(data)
    });
    if (!response.ok) {
      const body = await response.json().catch(() => ({}));
      throw new Error(body.detail || body.message || (id ? "Не удалось сохранить изменения." : "Не удалось создать сообщество."));
    }
    createForm.reset();
    dialog.close();
    await loadTopics();
  } catch (exception) {
    error.textContent = exception.message;
  }
});

grid.addEventListener("click", async event => {
  const editButton = event.target.closest("[data-edit]");
  if (editButton) {
    const error = document.querySelector("#form-error");
    error.textContent = "";
    try {
      const response = await fetch(`/api/forums/${encodeURIComponent(editButton.dataset.edit)}`);
      if (!response.ok) throw new Error("Не удалось загрузить сообщество для редактирования.");
      const topic = await response.json();
      for (const key of ["id", "title", "game", "author", "description", "memberCount", "postCount"]) {
        createForm.elements.namedItem(key).value = topic[key];
      }
      document.querySelector("#dialog-eyebrow").textContent = "ИЗМЕНЕНИЕ ДАННЫХ";
      document.querySelector("#dialog-title").innerHTML = 'Редактировать <span>сообщество</span>';
      document.querySelector("#submit-label").textContent = "Сохранить изменения";
      dialog.showModal();
    } catch (error) {
      window.alert(error.message);
    }
    return;
  }
  const button = event.target.closest("[data-delete]");
  if (!button || !window.confirm("Удалить это сообщество?")) return;
  try {
    const response = await fetch(`/api/forums/${encodeURIComponent(button.dataset.delete)}`, { method: "DELETE" });
    if (!response.ok) throw new Error("Не удалось удалить сообщество.");
    await loadTopics();
  } catch (error) {
    window.alert(error.message);
  }
});

loadTopics(false);
document.querySelector("#sort-direction").textContent = form.elements.direction.value === "desc" ? "↓" : "↑";
