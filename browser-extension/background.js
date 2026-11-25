const DEFAULT_SETTINGS = {
  port: 8765,
  showCardButtons: true,
};

async function getSettings() {
  const stored = await chrome.storage.local.get(DEFAULT_SETTINGS);
  const port = Number(stored.port) || DEFAULT_SETTINGS.port;
  return {
    port,
    showCardButtons: stored.showCardButtons !== false,
  };
}

async function openItemInOmnix({ inventoryItemId, sku, edit = true }) {
  const { port } = await getSettings();
  const url = `http://127.0.0.1:${port}/api/open-item`;
  try {
    const response = await fetch(url, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        inventoryItemId: inventoryItemId || null,
        sku: sku || null,
        edit,
      }),
    });
    const payload = await response.json().catch(() => ({}));
    if (!response.ok || !payload.success) {
      return {
        ok: false,
        error: payload.error || `Omnix returned HTTP ${response.status}`,
      };
    }
    return {
      ok: true,
      title: payload.title || null,
      inventoryItemId: payload.inventoryItemId || null,
      referenceItemId: payload.referenceItemId || null,
    };
  } catch (err) {
    return {
      ok: false,
      error: `Cannot reach Omnix on 127.0.0.1:${port}. Make sure Omnix Desktop is running with Local API Server enabled.`,
    };
  }
}

async function checkOmnixStatus() {
  const { port } = await getSettings();
  const url = `http://127.0.0.1:${port}/api/status`;
  try {
    const response = await fetch(url, { method: "GET" });
    if (!response.ok) {
      return { ok: false, port, error: `HTTP ${response.status}` };
    }
    const payload = await response.json().catch(() => ({}));
    return {
      ok: payload.status === "ok",
      port,
      version: payload.version || null,
    };
  } catch {
    return { ok: false, port, error: "Not reachable" };
  }
}

chrome.runtime.onMessage.addListener((message, _sender, sendResponse) => {
  if (!message || typeof message !== "object") return false;

  if (message.type === "OMNIX_OPEN_ITEM") {
    openItemInOmnix(message).then(sendResponse);
    return true;
  }

  if (message.type === "OMNIX_CHECK_STATUS") {
    checkOmnixStatus().then(sendResponse);
    return true;
  }

  return false;
});

chrome.commands.onCommand.addListener(async (command) => {
  if (command !== "open-in-omnix") return;
  const [tab] = await chrome.tabs.query({ active: true, currentWindow: true });
  if (!tab?.id) return;
  chrome.tabs.sendMessage(tab.id, { type: "OMNIX_TRIGGER_CURRENT_ITEM" }).catch(() => {});
});
