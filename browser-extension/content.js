(() => {
  const FAB_ID = "omnix-bridge-fab";
  const TOAST_ID = "omnix-bridge-toast";
  const CARD_BTN_ATTR = "data-omnix-bridge-btn";

  let showCardButtons = true;
  let toastTimer = null;
  let syncScheduled = false;

  function getMetaContent(name) {
    const el = document.querySelector(`meta[name="${name}"]`);
    const value = el?.getAttribute("content")?.trim();
    return value || null;
  }

  function showToast(message, isError = false) {
    let toast = document.getElementById(TOAST_ID);
    if (!toast) {
      toast = document.createElement("div");
      toast.id = TOAST_ID;
      toast.className = "omnix-bridge-toast";
      document.body.appendChild(toast);
    }
    toast.textContent = message;
    toast.classList.toggle("omnix-bridge-toast--error", isError);
    toast.classList.add("omnix-bridge-toast--visible");
    if (toastTimer) clearTimeout(toastTimer);
    toastTimer = setTimeout(() => {
      toast.classList.remove("omnix-bridge-toast--visible");
    }, isError ? 4500 : 2200);
  }

  async function requestOpenItem(inventoryItemId, sku, triggerEl) {
    if (!inventoryItemId && !sku) return;
    if (triggerEl) triggerEl.classList.add("omnix-bridge-busy");
    try {
      const response = await chrome.runtime.sendMessage({
        type: "OMNIX_OPEN_ITEM",
        inventoryItemId,
        sku,
        edit: true,
      });
      if (response?.ok) {
        showToast(response.title ? `Opened "${response.title}" in Omnix` : "Opened in Omnix");
      } else {
        showToast(response?.error || "Failed to open item in Omnix", true);
      }
    } catch {
      showToast("Extension bridge unavailable — try reloading the page", true);
    } finally {
      if (triggerEl) triggerEl.classList.remove("omnix-bridge-busy");
    }
  }

  function createPencilSvg() {
    const svg = document.createElementNS("http://www.w3.org/2000/svg", "svg");
    svg.setAttribute("viewBox", "0 0 24 24");
    svg.setAttribute("fill", "none");
    svg.setAttribute("stroke", "currentColor");
    svg.setAttribute("stroke-width", "2.2");
    svg.setAttribute("stroke-linecap", "round");
    svg.setAttribute("stroke-linejoin", "round");
    svg.setAttribute("aria-hidden", "true");
    svg.classList.add("omnix-bridge-icon");

    const p1 = document.createElementNS("http://www.w3.org/2000/svg", "path");
    p1.setAttribute("d", "M12 20h9");
    const p2 = document.createElementNS("http://www.w3.org/2000/svg", "path");
    p2.setAttribute("d", "M16.5 3.5a2.121 2.121 0 1 1 3 3L7 19l-4 1 1-4L16.5 3.5z");
    svg.append(p1, p2);
    return svg;
  }

  function syncItemPageButton() {
    const itemId = getMetaContent("omnix:item-id");
    const sku = getMetaContent("omnix:sku");
    let fab = document.getElementById(FAB_ID);

    if (!itemId) {
      if (fab) fab.remove();
      return;
    }

    if (!fab) {
      fab = document.createElement("button");
      fab.id = FAB_ID;
      fab.type = "button";
      fab.className = "omnix-bridge-fab";
      fab.appendChild(createPencilSvg());
      const label = document.createElement("span");
      label.textContent = "Edit in Omnix";
      fab.appendChild(label);
      fab.title = "Open this item in Omnix Desktop (Alt+E)";
      fab.addEventListener("click", (e) => {
        e.preventDefault();
        e.stopPropagation();
        requestOpenItem(fab.dataset.itemId, fab.dataset.sku, fab);
      });
      document.body.appendChild(fab);
    }

    fab.dataset.itemId = itemId;
    fab.dataset.sku = sku || "";
  }

  function syncCardButtons() {
    const cards = document.querySelectorAll("[data-omnix-item-id]");
    if (!showCardButtons) {
      document.querySelectorAll(`[${CARD_BTN_ATTR}]`).forEach((btn) => btn.remove());
      return;
    }

    cards.forEach((card) => {
      const itemId = card.getAttribute("data-omnix-item-id")?.trim();
      const sku = card.getAttribute("data-omnix-sku")?.trim() || "";
      if (!itemId) return;

      let btn = card.querySelector(`[${CARD_BTN_ATTR}]`);
      if (!btn) {
        btn = document.createElement("button");
        btn.type = "button";
        btn.setAttribute(CARD_BTN_ATTR, "1");
        btn.className = "omnix-bridge-card-btn";
        btn.title = "Edit in Omnix Desktop";
        btn.setAttribute("aria-label", "Edit in Omnix Desktop");
        btn.appendChild(createPencilSvg());
        const span = document.createElement("span");
        span.textContent = "Edit";
        btn.appendChild(span);
        btn.addEventListener("click", (e) => {
          e.preventDefault();
          e.stopPropagation();
          requestOpenItem(btn.dataset.itemId, btn.dataset.sku, btn);
        });
        card.appendChild(btn);
      }

      btn.dataset.itemId = itemId;
      btn.dataset.sku = sku;
    });
  }

  function syncAll() {
    syncScheduled = false;
    syncItemPageButton();
    syncCardButtons();
  }

  function scheduleSync() {
    if (syncScheduled) return;
    syncScheduled = true;
    requestAnimationFrame(syncAll);
  }

  const isOmnixStorefront =
    getMetaContent("generator") === "Omnix Storefront" ||
    Boolean(getMetaContent("omnix:item-id")) ||
    Boolean(document.querySelector("[data-omnix-item-id]"));

  if (!isOmnixStorefront) {
    return;
  }

  chrome.runtime.onMessage.addListener((message) => {
    if (message?.type === "OMNIX_TRIGGER_CURRENT_ITEM") {
      const itemId = getMetaContent("omnix:item-id");
      const sku = getMetaContent("omnix:sku");
      if (itemId || sku) {
        requestOpenItem(itemId, sku, document.getElementById(FAB_ID));
      } else {
        showToast("Open a Storefront item page to edit in Omnix", true);
      }
    }
  });

  chrome.storage.onChanged.addListener((changes, areaName) => {
    if (areaName !== "local") return;
    if (changes.showCardButtons) {
      showCardButtons = changes.showCardButtons.newValue !== false;
      scheduleSync();
    }
  });

  chrome.storage.local.get({ showCardButtons: true }).then((stored) => {
    showCardButtons = stored.showCardButtons !== false;
    syncAll();

    const observer = new MutationObserver(scheduleSync);
    if (document.head) {
      observer.observe(document.head, { childList: true, subtree: true, attributes: true });
    }
    if (document.body) {
      observer.observe(document.body, { childList: true, subtree: true });
    }
    window.addEventListener("popstate", scheduleSync);
  });
})();
