(() => {
  // Всегда same-origin proxy через nginx на :8091 — так нет self-signed и кривых URL.
  const proxyWorker = `${location.origin}/worker-api`;
  const proxyHr = `${location.origin}/hr-api`;

  function normalizeSaved(key, fallback, mustInclude) {
    const saved = (localStorage.getItem(key) || "").replace(/\/$/, "");
    if (!saved) return fallback;
    // Любой старый/битый URL (без proxy-пути, :8181, обрезанный порт) сбрасываем.
    if (
      !saved.includes(mustInclude) ||
      /:(8181|8182)(\/|$)/.test(saved) ||
      /:809(\/|$)/.test(saved) // обрезанный :809 вместо :8091
    ) {
      localStorage.setItem(key, fallback);
      return fallback;
    }
    return saved;
  }

  const state = {
    workerBase: normalizeSaved("workerBase", proxyWorker, "/worker-api"),
    hrBase: normalizeSaved("hrBase", proxyHr, "/hr-api"),
    workers: [],
    pageMeta: { page: 0, size: 10, totalElements: 0, totalPages: 0 },
    selectedId: null,
    flashIds: new Set(),
    listQuery: { page: "0", size: "10", order: "asc" },
    ws: null,
    reconnectTimer: null,
    pingTimer: null,
    pollTimer: null,
    bootstrapped: false,
  };

  const $ = (sel) => document.querySelector(sel);
  const tbody = $("#workers-tbody");
  const toasts = $("#toasts");

  function toast(message, type = "info") {
    const el = document.createElement("div");
    el.className = `toast ${type}`;
    el.textContent = message;
    toasts.prepend(el);
    setTimeout(() => el.remove(), 4000);
  }

  function setConn(stateName, label) {
    $("#conn-badge").dataset.state = stateName;
    $("#conn-label").textContent = label;
  }

  function xmlEscape(value) {
    return String(value)
      .replaceAll("&", "&amp;")
      .replaceAll("<", "&lt;")
      .replaceAll(">", "&gt;")
      .replaceAll('"', "&quot;")
      .replaceAll("'", "&apos;");
  }

  function textOf(parent, tag) {
    if (!parent) return "";
    const node = parent.getElementsByTagName(tag)[0];
    return node ? (node.textContent || "").trim() : "";
  }

  function parseXml(text) {
    const doc = new DOMParser().parseFromString(text, "application/xml");
    if (doc.querySelector("parsererror")) {
      throw new Error("Сервис вернул невалидный XML");
    }
    return doc;
  }

  function formatErrorXml(doc, status) {
    const root = doc.documentElement;
    if (!root) return `HTTP ${status}`;
    const parts = [`HTTP ${status}`];
    const code = textOf(root, "errorCode");
    const message = textOf(root, "message");
    if (code) parts.push(code);
    if (message) parts.push(message);
    for (const v of root.getElementsByTagName("violation")) {
      parts.push(`${textOf(v, "field")}: ${textOf(v, "message")}`);
    }
    return parts.join(" · ");
  }

  function wsUrl() {
    // Всегда same-origin через nginx proxy — без wss/self-signed в браузере.
    const proto = location.protocol === "https:" ? "wss:" : "ws:";
    return `${proto}//${location.host}/ws/workers`;
  }

  async function api(base, path, options = {}) {
    const url = new URL(path.replace(/^\//, ""), base.endsWith("/") ? base : base + "/");
    if (options.query) {
      for (const [k, v] of Object.entries(options.query)) {
        if (v !== undefined && v !== null && String(v).trim() !== "") {
          url.searchParams.set(k, v);
        }
      }
    }

    let response;
    try {
      response = await fetch(url, {
        method: options.method || "GET",
        headers: {
          Accept: "application/xml",
          ...(options.headers || {}),
        },
        body: options.body,
        redirect: "follow",
      });
    } catch (err) {
      throw new Error(`Сеть/прокси: ${err.message}`);
    }

    const text = await response.text();
    if (!response.ok) {
      if (text.trim()) {
        try {
          throw new Error(formatErrorXml(parseXml(text), response.status));
        } catch (e) {
          if (String(e.message).startsWith("HTTP")) throw e;
          throw new Error(`HTTP ${response.status}`);
        }
      }
      throw new Error(`HTTP ${response.status}`);
    }
    return { response, text };
  }

  function parseWorker(node) {
    const coords = node.getElementsByTagName("coordinates")[0] || node;
    const person = node.getElementsByTagName("person")[0] || node;
    return {
      id: textOf(node, "id"),
      name: textOf(node, "name"),
      salary: textOf(node, "salary"),
      status: textOf(node, "status"),
      position: textOf(node, "position"),
      organizationId: textOf(node, "organizationId"),
      creationDate: textOf(node, "creationDate"),
      x: textOf(coords, "x"),
      y: textOf(coords, "y"),
      height: textOf(person, "height"),
      eyeColor: textOf(person, "eyeColor"),
      hairColor: textOf(person, "hairColor"),
      nationality: textOf(person, "nationality"),
    };
  }

  function renderDetail(worker) {
    const box = $("#worker-detail");
    if (!worker) {
      box.classList.add("hidden");
      return;
    }
    $("#detail-title").textContent = `${worker.name || "Worker"} #${worker.id}`;
    const fields = [
      ["ID", worker.id],
      ["Имя", worker.name],
      ["Зарплата", worker.salary],
      ["Статус", worker.status],
      ["Должность", worker.position || "—"],
      ["Организация", worker.organizationId || "—"],
      ["Дата", worker.creationDate || "—"],
      ["X", worker.x || "—"],
      ["Y", worker.y || "—"],
      ["Рост", worker.height || "—"],
      ["Глаза", worker.eyeColor || "—"],
      ["Волосы", worker.hairColor || "—"],
      ["Нац.", worker.nationality || "—"],
    ];
    $("#detail-grid").innerHTML = fields
      .map(([k, v]) => `<div><dt>${k}</dt><dd>${v || "—"}</dd></div>`)
      .join("");
    box.classList.remove("hidden");
  }

  function renderWorkers() {
    $("#page-meta").textContent =
      `Страница ${state.pageMeta.page} / ${state.pageMeta.totalPages || "?"} · size=${state.pageMeta.size} · всего=${state.pageMeta.totalElements}`;

    if (!state.workers.length) {
      tbody.innerHTML = `<tr><td colspan="8" class="meta">Пусто</td></tr>`;
      return;
    }

    tbody.innerHTML = state.workers
      .map((w) => `
        <tr class="${state.flashIds.has(String(w.id)) ? "flash" : ""}" data-id="${w.id}">
          <td>${w.id}</td>
          <td>${w.name || "—"}</td>
          <td>${w.salary || "—"}</td>
          <td><span class="pill ${w.status || ""}">${w.status || "—"}</span></td>
          <td>${w.position || "—"}</td>
          <td>${w.organizationId || "—"}</td>
          <td>${w.x || "—"}, ${w.y || "—"}</td>
          <td class="row-actions">
            <button type="button" class="btn btn-light" data-act="view" data-id="${w.id}">Карточка</button>
            <button type="button" class="btn btn-danger" data-act="del" data-id="${w.id}">Удалить</button>
          </td>
        </tr>`)
      .join("");

    if (state.selectedId) {
      const selected = state.workers.find((w) => String(w.id) === String(state.selectedId));
      if (selected) renderDetail(selected);
    }
  }

  function markFlash(id) {
    if (id == null) return;
    state.flashIds.add(String(id));
    setTimeout(() => {
      state.flashIds.delete(String(id));
      const row = tbody.querySelector(`tr[data-id="${id}"]`);
      if (row) row.classList.remove("flash");
    }, 1000);
  }

  async function reloadList({ silent = false } = {}) {
    try {
      const { text } = await api(state.workerBase, "workers", { query: state.listQuery });
      const doc = parseXml(text);
      const root = doc.documentElement;
      state.pageMeta = {
        page: textOf(root, "page") || "0",
        size: textOf(root, "size") || "10",
        totalElements: textOf(root, "totalElements") || "0",
        totalPages: textOf(root, "totalPages") || "0",
      };
      state.workers = [...doc.getElementsByTagName("Worker")].map(parseWorker);
      renderWorkers();
      if (!silent) toast("Список обновлён", "ok");
      return true;
    } catch (err) {
      $("#page-meta").textContent = "Не удалось загрузить данные";
      tbody.innerHTML = `<tr><td colspan="8" class="meta">${err.message}</td></tr>`;
      if (!silent) toast(err.message, "error");
      return false;
    }
  }

  function startPollFallback() {
    clearInterval(state.pollTimer);
    state.pollTimer = setInterval(() => {
      if (!state.ws || state.ws.readyState !== WebSocket.OPEN) {
        reloadList({ silent: true });
      }
    }, 12000);
  }

  function scheduleReconnect() {
    clearTimeout(state.reconnectTimer);
    state.reconnectTimer = setTimeout(connectWs, 2500);
  }

  function connectWs() {
    clearInterval(state.pingTimer);
    if (state.ws) {
      try { state.ws.close(); } catch (_) { /* ignore */ }
    }

    const url = wsUrl();
    $("#ws-url").textContent = url;
    setConn("connecting", "WS connecting");

    let socket;
    try {
      socket = new WebSocket(url);
    } catch (err) {
      setConn("offline", "WS offline");
      scheduleReconnect();
      return;
    }

    state.ws = socket;

    socket.addEventListener("open", () => {
      setConn("online", "WS online");
      if (state.bootstrapped) toast("Live-канал подключен", "ok");
      state.pingTimer = setInterval(() => {
        if (socket.readyState === WebSocket.OPEN) socket.send('{"type":"ping"}');
      }, 25000);
    });

    socket.addEventListener("message", async (ev) => {
      let msg;
      try { msg = JSON.parse(ev.data); } catch { return; }

      $("#last-event").textContent =
        `Последнее событие: ${msg.type || "?"} · ${new Date().toLocaleTimeString()}`;

      if (msg.type === "connected" || msg.type === "pong") return;

      if (msg.type === "created" || msg.type === "updated") {
        if (msg.id != null) markFlash(msg.id);
        if (msg.type === "created") toast(`Создан #${msg.id}`, "ok");
        if (msg.type === "updated") toast(`Обновлён #${msg.id}`, "info");
        await reloadList({ silent: true });
        return;
      }

      if (msg.type === "deleted") {
        markFlash(msg.id);
        toast(`Удалён #${msg.id}`, "info");
        if (String(state.selectedId) === String(msg.id)) {
          state.selectedId = null;
          renderDetail(null);
        }
        await reloadList({ silent: true });
        return;
      }

      if (msg.type === "bulk") {
        toast(`Массовое изменение: ${msg.reason || "bulk"}`, "info");
        await reloadList({ silent: true });
      }
    });

    socket.addEventListener("close", () => {
      setConn("offline", "WS offline");
      clearInterval(state.pingTimer);
      scheduleReconnect();
    });

    socket.addEventListener("error", () => {
      setConn("offline", "WS offline");
    });
  }

  function workerToXml(form) {
    const fd = new FormData(form);
    const get = (k) => (fd.get(k) || "").toString().trim();
    let xml = `<?xml version="1.0" encoding="UTF-8"?>\n<Worker>\n`;
    xml += `  <name>${xmlEscape(get("name"))}</name>\n`;
    xml += `  <coordinates>\n    <x>${xmlEscape(get("coordX"))}</x>\n    <y>${xmlEscape(get("coordY"))}</y>\n  </coordinates>\n`;
    xml += `  <salary>${xmlEscape(get("salary"))}</salary>\n`;
    if (get("position")) xml += `  <position>${xmlEscape(get("position"))}</position>\n`;
    xml += `  <status>${xmlEscape(get("status"))}</status>\n`;
    if (get("organizationId")) xml += `  <organizationId>${xmlEscape(get("organizationId"))}</organizationId>\n`;
    // person только целиком: иначе БД падает на NOT NULL nationality/height
    if (get("height") && get("nationality")) {
      xml += `  <person>\n`;
      xml += `    <height>${xmlEscape(get("height"))}</height>\n`;
      if (get("eyeColor")) xml += `    <eyeColor>${xmlEscape(get("eyeColor"))}</eyeColor>\n`;
      if (get("hairColor")) xml += `    <hairColor>${xmlEscape(get("hairColor"))}</hairColor>\n`;
      xml += `    <nationality>${xmlEscape(get("nationality"))}</nationality>\n`;
      xml += `  </person>\n`;
    }
    xml += `</Worker>\n`;
    return xml;
  }

  async function hrPost(path) {
    const url = new URL(path.replace(/^\//, ""), state.hrBase.endsWith("/") ? state.hrBase : state.hrBase + "/");
    let response;
    try {
      response = await fetch(url, {
        method: "POST",
        headers: { Accept: "application/xml" },
        redirect: "manual",
      });
    } catch {
      toast("HR запрос отправлен. Ждём live/poll обновление…", "info");
      return;
    }

    const redirected =
      response.status === 303 ||
      response.status === 302 ||
      response.type === "opaqueredirect" ||
      response.status === 0;

    if (!redirected && !response.ok) {
      const text = await response.text();
      if (text.trim()) {
        try {
          throw new Error(formatErrorXml(parseXml(text), response.status));
        } catch (e) {
          if (String(e.message).startsWith("HTTP")) throw e;
          throw new Error(`HTTP ${response.status}`);
        }
      }
      throw new Error(`HTTP ${response.status}`);
    }
  }

  document.querySelectorAll(".tab").forEach((btn) => {
    btn.addEventListener("click", () => {
      document.querySelectorAll(".tab").forEach((b) => b.classList.remove("active"));
      document.querySelectorAll(".panel").forEach((p) => p.classList.remove("active"));
      btn.classList.add("active");
      $(`#tab-${btn.dataset.tab}`).classList.add("active");
    });
  });

  $("#worker-base").value = state.workerBase;
  $("#hr-base").value = state.hrBase;

  $("#config-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    state.workerBase = $("#worker-base").value.replace(/\/$/, "");
    state.hrBase = $("#hr-base").value.replace(/\/$/, "");
    localStorage.setItem("workerBase", state.workerBase);
    localStorage.setItem("hrBase", state.hrBase);
    toast("URL сохранены", "ok");
    await reloadList({ silent: false });
    connectWs();
  });

  $("#list-form").addEventListener("submit", (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    state.listQuery = Object.fromEntries([...fd.entries()].filter(([, v]) => String(v).trim() !== ""));
    reloadList({ silent: false });
  });

  $("#btn-refresh").addEventListener("click", () => reloadList({ silent: false }));

  $("#btn-avg").addEventListener("click", async () => {
    try {
      const { text } = await api(state.workerBase, "extra/average-salary");
      const value = text.replace(/<[^>]+>/g, "").trim() || text.trim();
      toast(`Средняя зарплата: ${value}`, "ok");
    } catch (err) {
      toast(err.message, "error");
    }
  });

  $("#detail-close").addEventListener("click", () => {
    state.selectedId = null;
    renderDetail(null);
  });

  tbody.addEventListener("click", async (e) => {
    const btn = e.target.closest("button[data-act]");
    if (!btn) return;
    const id = btn.dataset.id;
    try {
      if (btn.dataset.act === "view") {
        const { text } = await api(state.workerBase, `workers/${id}`);
        const worker = parseWorker(parseXml(text).documentElement);
        state.selectedId = id;
        renderDetail(worker);
      } else if (btn.dataset.act === "del") {
        if (!confirm(`Удалить worker #${id}?`)) return;
        await api(state.workerBase, `workers/${id}`, { method: "DELETE" });
        toast(`Удаление #${id} отправлено`, "ok");
        // если WS ещё не online — сразу подтянем список
        setTimeout(() => reloadList({ silent: true }), 300);
      }
    } catch (err) {
      toast(err.message, "error");
    }
  });

  $("#worker-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const mode = e.submitter?.dataset?.mode || "create";
    const id = new FormData(e.target).get("id");
    const body = workerToXml(e.target);
    try {
      if (mode === "update") {
        if (!id) throw new Error("Для обновления нужен id");
        const { text } = await api(state.workerBase, `workers/${id}`, {
          method: "PUT",
          headers: { "Content-Type": "application/xml" },
          body,
        });
        const updated = parseWorker(parseXml(text).documentElement);
        toast(`Обновлён #${updated.id}`, "ok");
      } else {
        const { text } = await api(state.workerBase, "workers", {
          method: "POST",
          headers: { "Content-Type": "application/xml" },
          body,
        });
        const created = parseWorker(parseXml(text).documentElement);
        toast(`Создан #${created.id} (${created.name})`, "ok");
        state.selectedId = created.id;
        // сбрасываем фильтры и сразу показываем список
        state.listQuery = { page: "0", size: "10", order: "asc" };
        const listForm = $("#list-form");
        if (listForm) {
          listForm.page.value = "0";
          listForm.size.value = "10";
          listForm.name.value = "";
          listForm.salary.value = "";
          listForm.status.value = "";
          listForm.position.value = "";
        }
        document.querySelector('.tab[data-tab="list"]')?.click();
      }
      await reloadList({ silent: true });
    } catch (err) {
      toast(err.message, "error");
    }
  });

  $("#patch-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    const id = fd.get("id");
    const x = (fd.get("x") || "").toString().trim();
    const y = (fd.get("y") || "").toString().trim();
    if (!x && !y) {
      toast("Укажите x и/или y", "error");
      return;
    }
    let body = `<?xml version="1.0" encoding="UTF-8"?>\n<coordinates>\n`;
    if (x) body += `  <x>${xmlEscape(x)}</x>\n`;
    if (y) body += `  <y>${xmlEscape(y)}</y>\n`;
    body += `</coordinates>\n`;
    try {
      await api(state.workerBase, `workers/${id}`, {
        method: "PATCH",
        headers: { "Content-Type": "application/xml" },
        body,
      });
      toast(`PATCH #${id} отправлен`, "ok");
      setTimeout(() => reloadList({ silent: true }), 300);
    } catch (err) {
      toast(err.message, "error");
    }
  });

  $("#extra-person-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    const query = Object.fromEntries([...fd.entries()].filter(([, v]) => String(v).trim() !== ""));
    try {
      await api(state.workerBase, "extra/delete-all-workers-with-person", { method: "DELETE", query });
      toast("Удаление по person отправлено", "ok");
      setTimeout(() => reloadList({ silent: true }), 300);
    } catch (err) {
      toast(err.message, "error");
    }
  });

  $("#extra-salary-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const salary = new FormData(e.target).get("salary");
    try {
      await api(state.workerBase, "extra/delete-worker-with-salary", {
        method: "DELETE",
        query: { salary },
      });
      toast("Удаление по salary отправлено", "ok");
      setTimeout(() => reloadList({ silent: true }), 300);
    } catch (err) {
      toast(err.message, "error");
    }
  });

  $("#fire-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const id = new FormData(e.target).get("id");
    try {
      await hrPost(`hr/fire/${id}`);
      toast(`Fire #${id} отправлен`, "ok");
      setTimeout(() => reloadList({ silent: true }), 400);
    } catch (err) {
      toast(err.message, "error");
    }
  });

  $("#move-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    const workerId = fd.get("workerId");
    try {
      await hrPost(`hr/move/${workerId}/${fd.get("from")}/${fd.get("to")}`);
      toast(`Move #${workerId} отправлен`, "ok");
      setTimeout(() => reloadList({ silent: true }), 400);
    } catch (err) {
      toast(err.message, "error");
    }
  });

  // Сразу грузим данные через REST proxy — не ждём WebSocket.
  (async () => {
    await reloadList({ silent: true });
    state.bootstrapped = true;
    connectWs();
    startPollFallback();
  })();
})();
