(function () {
  var key = "phonekey23-checklist-v1";
  var boxes = document.querySelectorAll("[data-check]");
  if (!boxes.length) return;

  var saved = {};
  try {
    saved = JSON.parse(localStorage.getItem(key) || "{}") || {};
  } catch (error) {
    saved = {};
  }

  boxes.forEach(function (box) {
    var id = box.getAttribute("data-check");
    box.checked = saved[id] === true;
    box.addEventListener("change", function () {
      saved[id] = box.checked;
      try {
        localStorage.setItem(key, JSON.stringify(saved));
      } catch (error) {
        /* Private mode can reject storage. The box still works for this visit. */
      }
    });
  });
})();

(function () {
  if ("serviceWorker" in navigator && window.isSecureContext) {
    var script = document.currentScript;
    if (script) {
      navigator.serviceWorker.register(new URL("sw.js", script.src))
        .catch(function (error) { console.warn("Offline guide unavailable", error); });
    }
  }

  var install = document.querySelector("[data-install-guide]");
  if (!install) return;
  var pending = null;
  window.addEventListener("beforeinstallprompt", function (event) {
    event.preventDefault();
    pending = event;
    install.hidden = false;
  });
  install.addEventListener("click", async function () {
    if (!pending) return;
    var prompt = pending;
    pending = null;
    install.hidden = true;
    await prompt.prompt();
  });
  window.addEventListener("appinstalled", function () {
    pending = null;
    install.hidden = true;
  });
})();
