(() => {
  const cfg = {
    worker: localStorage.getItem("workerBase") || "https://localhost:8181",
    hr: localStorage.getItem("hrBase") || "https://localhost:8182",
  };

  const $ = (sel) => document.querySelector(sel);
  const alertEl = $("#alert");

  function showAlert(message, type = "error") {
    alertEl.textContent = message;
    alertEl.classList.remove("hidden", "error", "ok");
    alertEl.classList.add(type === "ok" ? "ok" : "error");
  }

  function clearAlert() {
    alertEl.classList.add("hidden");
    alertEl.textContent = "";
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
    const node = parent.getElementsByTagName(tag)[0];
    return node ? (node.textContent || "").trim() : "";
  }

  function parseXml(text) {
    const doc = new DOMParser().parseFromString(text, "application/xml");
    if (doc.querySelector("parsererror")) {
      throw new Error("Сервис вернул невалидный XML:\n" + text.slice(0, 500));
    }
    return doc;
  }

  function formatErrorXml(doc, status) {
    const root = doc.documentElement;
    if (!root) return `HTTP ${status}`;
    const parts = [
      `HTTP ${status}`,
      `type: ${root.tagName}`,
      textOf(root, "errorCode") && `code: ${textOf(root, "errorCode")}`,
      textOf(root, "message") && `message: ${textOf(root, "message")}`,
    ].filter(Boolean);

    const violations = [...root.getElementsByTagName("violation")];
    if (violations.length) {
      parts.push("violations:");
      for (const v of violations) {
        parts.push(`  - ${textOf(v, "field")}: ${textOf(v, "message")}`);
      }
    }
    return parts.join("\n");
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

    const headers = {
      Accept: "application/xml",
      ...(options.headers || {}),
    };

    let response;
    try {
      response = await fetch(url, {
        method: options.method || "GET",
        headers,
        body: options.body,
        redirect: "follow",
      });
    } catch (err) {
      throw new Error(
        `Сеть/CORS/сертификат: ${err.message}\n` +
          `URL: ${url}\n` +
          "Проверь HTTPS, доверие к self-signed и CORS на сервисах."
      );
    }

    const text = await response.text();
    if (!response.ok) {
      if (text.trim()) {
        try {
          throw new Error(formatErrorXml(parseXml(text), response.status));
        } catch (e) {
          if (e.message.startsWith("HTTP")) throw e;
          throw new Error(`HTTP ${response.status}\n${text.slice(0, 800)}`);
        }
      }
      throw new Error(`HTTP ${response.status} (пустое тело)`);
    }

    return { response, text, url: url.toString() };
  }

  function workerToXml(form) {
    const fd = new FormData(form);
    const get = (k) => (fd.get(k) || "").toString().trim();

    let xml = `<?xml version="1.0" encoding="UTF-8"?>\n<Worker>\n`;
    xml += `  <name>${xmlEscape(get("name"))}</name>\n`;
    xml += `  <coordinates>\n`;
    xml += `    <x>${xmlEscape(get("coordX"))}</x>\n`;
    xml += `    <y>${xmlEscape(get("coordY"))}</y>\n`;
    xml += `  </coordinates>\n`;
    xml += `  <salary>${xmlEscape(get("salary"))}</salary>\n`;
    if (get("position")) xml += `  <position>${xmlEscape(get("position"))}</position>\n`;
    xml += `  <status>${xmlEscape(get("status"))}</status>\n`;
    if (get("organizationId")) {
      xml += `  <organizationId>${xmlEscape(get("organizationId"))}</organizationId>\n`;
    }
    if (get("height") || get("nationality") || get("eyeColor") || get("hairColor")) {
      xml += `  <person>\n`;
      if (get("height")) xml += `    <height>${xmlEscape(get("height"))}</height>\n`;
      if (get("eyeColor")) xml += `    <eyeColor>${xmlEscape(get("eyeColor"))}</eyeColor>\n`;
      if (get("hairColor")) xml += `    <hairColor>${xmlEscape(get("hairColor"))}</hairColor>\n`;
      if (get("nationality")) xml += `    <nationality>${xmlEscape(get("nationality"))}</nationality>\n`;
      xml += `  </person>\n`;
    }
    xml += `</Worker>\n`;
    return xml;
  }

  function parseWorker(node) {
    return {
      id: textOf(node, "id"),
      name: textOf(node, "name"),
      salary: textOf(node, "salary"),
      status: textOf(node, "status"),
      position: textOf(node, "position"),
      organizationId: textOf(node, "organizationId"),
      creationDate: textOf(node, "creationDate"),
      x: textOf(node.getElementsByTagName("coordinates")[0] || node, "x"),
      y: textOf(node.getElementsByTagName("coordinates")[0] || node, "y"),
      height: textOf(node.getElementsByTagName("person")[0] || node, "height"),
      eyeColor: textOf(node.getElementsByTagName("person")[0] || node, "eyeColor"),
      hairColor: textOf(node.getElementsByTagName("person")[0] || node, "hairColor"),
      nationality: textOf(node.getElementsByTagName("person")[0] || node, "nationality"),
    };
  }

  function humanWorker(w) {
    return [
      `ID: ${w.id || "—"}`,
      `Имя: ${w.name || "—"}`,
      `Зарплата: ${w.salary || "—"}`,
      `Статус: ${w.status || "—"}`,
      `Должность: ${w.position || "—"}`,
      `Организация: ${w.organizationId || "—"}`,
      `Дата создания: ${w.creationDate || "—"}`,
      `Координаты: x=${w.x || "—"}, y=${w.y || "—"}`,
      `Person: height=${w.height || "—"}, eyes=${w.eyeColor || "—"}, hair=${w.hairColor || "—"}, nationality=${w.nationality || "—"}`,
    ].join("\n");
  }

  function renderWorkers(doc) {
    const page = textOf(doc.documentElement, "page");
    const size = textOf(doc.documentElement, "size");
    const totalElements = textOf(doc.documentElement, "totalElements");
    const totalPages = textOf(doc.documentElement, "totalPages");
    $("#page-meta").textContent =
      `Страница ${page || 0} / ${totalPages || "?"} · size=${size || "?"} · всего=${totalElements || "?"}`;

    const items = [...doc.getElementsByTagName("Worker")].map(parseWorker);
    const tbody = $("#workers-tbody");
    tbody.innerHTML = "";

    if (!items.length) {
      tbody.innerHTML = `<tr><td colspan="8" class="muted">Пусто</td></tr>`;
      return;
    }

    for (const w of items) {
      const tr = document.createElement("tr");
      tr.innerHTML = `
        <td>${w.id}</td>
        <td>${w.name}</td>
        <td>${w.salary}</td>
        <td>${w.status}</td>
        <td>${w.position || "—"}</td>
        <td>${w.organizationId || "—"}</td>
        <td>${w.x}, ${w.y}</td>
        <td class="row-actions">
          <button type="button" class="secondary" data-act="view" data-id="${w.id}">Карточка</button>
          <button type="button" class="danger" data-act="del" data-id="${w.id}">Удалить</button>
        </td>`;
      tbody.appendChild(tr);
    }
  }

  // tabs
  document.querySelectorAll(".tab").forEach((btn) => {
    btn.addEventListener("click", () => {
      document.querySelectorAll(".tab").forEach((b) => b.classList.remove("active"));
      document.querySelectorAll(".panel").forEach((p) => p.classList.remove("active"));
      btn.classList.add("active");
      $(`#tab-${btn.dataset.tab}`).classList.add("active");
    });
  });

  // config
  $("#worker-base").value = cfg.worker;
  $("#hr-base").value = cfg.hr;
  $("#config-form").addEventListener("submit", (e) => {
    e.preventDefault();
    cfg.worker = $("#worker-base").value.replace(/\/$/, "");
    cfg.hr = $("#hr-base").value.replace(/\/$/, "");
    localStorage.setItem("workerBase", cfg.worker);
    localStorage.setItem("hrBase", cfg.hr);
    showAlert("URL сохранены", "ok");
  });

  // list
  $("#list-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    clearAlert();
    const fd = new FormData(e.target);
    const query = Object.fromEntries([...fd.entries()].filter(([, v]) => String(v).trim() !== ""));
    try {
      const { text } = await api(cfg.worker, "workers", { query });
      renderWorkers(parseXml(text));
      showAlert("Список обновлён", "ok");
    } catch (err) {
      showAlert(err.message);
    }
  });

  $("#btn-avg").addEventListener("click", async () => {
    clearAlert();
    try {
      const { text } = await api(cfg.worker, "extra/average-salary");
      const value = text.replace(/<[^>]+>/g, "").trim() || text.trim();
      showAlert(`Средняя зарплата: ${value}`, "ok");
    } catch (err) {
      showAlert(err.message);
    }
  });

  $("#workers-tbody").addEventListener("click", async (e) => {
    const btn = e.target.closest("button[data-act]");
    if (!btn) return;
    const id = btn.dataset.id;
    clearAlert();
    try {
      if (btn.dataset.act === "view") {
        const { text } = await api(cfg.worker, `workers/${id}`);
        if (!text.trim()) {
          showAlert("Пустой ответ (работник не найден?)", "error");
          return;
        }
        const w = parseWorker(parseXml(text).documentElement);
        $("#worker-detail").classList.remove("hidden");
        $("#worker-detail-text").textContent = humanWorker(w);
      } else if (btn.dataset.act === "del") {
        if (!confirm(`Удалить worker #${id}?`)) return;
        await api(cfg.worker, `workers/${id}`, { method: "DELETE" });
        showAlert(`Удалён #${id}`, "ok");
        $("#list-form").requestSubmit();
      }
    } catch (err) {
      showAlert(err.message);
    }
  });

  // create/update
  $("#worker-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    clearAlert();
    const mode = e.submitter?.dataset?.mode || "create";
    const id = new FormData(e.target).get("id");
    const body = workerToXml(e.target);
    try {
      if (mode === "update") {
        if (!id) throw new Error("Для PUT нужен id");
        const { text } = await api(cfg.worker, `workers/${id}`, {
          method: "PUT",
          headers: { "Content-Type": "application/xml" },
          body,
        });
        showAlert(text.trim() ? "Обновлено:\n" + humanWorker(parseWorker(parseXml(text).documentElement)) : "Обновлено (пустое тело)", "ok");
      } else {
        const { text } = await api(cfg.worker, "workers", {
          method: "POST",
          headers: { "Content-Type": "application/xml" },
          body,
        });
        showAlert(text.trim() ? "Создано:\n" + humanWorker(parseWorker(parseXml(text).documentElement)) : "Создано", "ok");
      }
    } catch (err) {
      showAlert(err.message);
    }
  });

  $("#patch-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    clearAlert();
    const fd = new FormData(e.target);
    const id = fd.get("id");
    const x = (fd.get("x") || "").toString().trim();
    const y = (fd.get("y") || "").toString().trim();
    if (!x && !y) {
      showAlert("Укажите x и/или y");
      return;
    }
    let body = `<?xml version="1.0" encoding="UTF-8"?>\n<coordinates>\n`;
    if (x) body += `  <x>${xmlEscape(x)}</x>\n`;
    if (y) body += `  <y>${xmlEscape(y)}</y>\n`;
    body += `</coordinates>\n`;
    try {
      const { text } = await api(cfg.worker, `workers/${id}`, {
        method: "PATCH",
        headers: { "Content-Type": "application/xml" },
        body,
      });
      showAlert(text.trim() ? "PATCH ok:\n" + humanWorker(parseWorker(parseXml(text).documentElement)) : "PATCH ok (пустое тело)", "ok");
    } catch (err) {
      showAlert(err.message);
    }
  });

  // extra
  $("#extra-person-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    clearAlert();
    const fd = new FormData(e.target);
    const query = Object.fromEntries([...fd.entries()].filter(([, v]) => String(v).trim() !== ""));
    try {
      await api(cfg.worker, "extra/delete-all-workers-with-person", { method: "DELETE", query });
      showAlert("Удаление по person выполнено", "ok");
    } catch (err) {
      showAlert(err.message);
    }
  });

  $("#extra-salary-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    clearAlert();
    const salary = new FormData(e.target).get("salary");
    try {
      await api(cfg.worker, "extra/delete-worker-with-salary", {
        method: "DELETE",
        query: { salary },
      });
      showAlert("Удаление по salary выполнено", "ok");
    } catch (err) {
      showAlert(err.message);
    }
  });

  // fire/move: 303 Location часто на payara-worker (браузер не резолвит → Load failed),
  // хотя операция уже выполнена. Не follow'им Location — читаем worker с cfg.worker.
  async function loadWorkerHuman(workerId) {
    const { text } = await api(cfg.worker, `workers/${workerId}`);
    return humanWorker(parseWorker(parseXml(text).documentElement));
  }

  async function hrPostThenLoadWorker(path, workerId) {
    const url = new URL(path.replace(/^\//, ""), cfg.hr.endsWith("/") ? cfg.hr : cfg.hr + "/");
    let response;
    try {
      response = await fetch(url, {
        method: "POST",
        headers: { Accept: "application/xml" },
        redirect: "manual",
      });
    } catch (err) {
      // Safari иногда кидает Load failed на opaque 303 — операция могла уже пройти
      try {
        return await loadWorkerHuman(workerId);
      } catch {
        throw new Error(
          `Сеть/CORS/сертификат: ${err.message}\nURL: ${url}\n` +
            "Проверь HTTPS, доверие к self-signed и CORS на сервисах."
        );
      }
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
          if (e.message.startsWith("HTTP")) throw e;
          throw new Error(`HTTP ${response.status}\n${text.slice(0, 800)}`);
        }
      }
      throw new Error(`HTTP ${response.status} (пустое тело)`);
    }

    return loadWorkerHuman(workerId);
  }

  $("#fire-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    clearAlert();
    const id = new FormData(e.target).get("id");
    try {
      const msg = await hrPostThenLoadWorker(`hr/fire/${id}`, id);
      showAlert("Fire:\n" + msg, "ok");
    } catch (err) {
      showAlert(err.message);
    }
  });

  $("#move-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    clearAlert();
    const fd = new FormData(e.target);
    const workerId = fd.get("workerId");
    const path = `hr/move/${workerId}/${fd.get("from")}/${fd.get("to")}`;
    try {
      const msg = await hrPostThenLoadWorker(path, workerId);
      showAlert("Move:\n" + msg, "ok");
    } catch (err) {
      showAlert(err.message);
    }
  });
})();
