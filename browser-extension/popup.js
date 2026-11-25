const DEFAULT_SETTINGS = {
  port: 8765,
  showCardButtons: true,
};

const statusDot = document.getElementById("status-dot");
const statusText = document.getElementById("status-text");
const portInput = document.getElementById("port-input");
const cardsToggle = document.getElementById("cards-toggle");
const saveBtn = document.getElementById("save-btn");

async function refreshStatus() {
  statusDot.className = "dot";
  statusText.textContent = "Checking Omnix Desktop…";

  const result = await chrome.runtime.sendMessage({ type: "OMNIX_CHECK_STATUS" });
  if (result?.ok) {
    statusDot.className = "dot ok";
    statusText.textContent = result.version
      ? `Connected to Omnix v${result.version} (:${result.port})`
      : `Connected to Omnix (:${result.port})`;
  } else {
    statusDot.className = "dot err";
    statusText.textContent = `Not reachable on 127.0.0.1:${result?.port || 8765}`;
  }
}

async function init() {
  const stored = await chrome.storage.local.get(DEFAULT_SETTINGS);
  portInput.value = String(Number(stored.port) || DEFAULT_SETTINGS.port);
  cardsToggle.checked = stored.showCardButtons !== false;
  await refreshStatus();
}

saveBtn.addEventListener("click", async () => {
  const parsedPort = Math.min(65535, Math.max(1024, Number(portInput.value) || 8765));
  portInput.value = String(parsedPort);
  await chrome.storage.local.set({
    port: parsedPort,
    showCardButtons: cardsToggle.checked,
  });
  await refreshStatus();
});

cardsToggle.addEventListener("change", async () => {
  await chrome.storage.local.set({ showCardButtons: cardsToggle.checked });
});

init();
