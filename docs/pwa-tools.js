/* PhoneKey setup tools. No config upload, storage or fake tunnel status. */
(function () {
  "use strict";
  const byId = id => document.getElementById(id);
  const publicGuides = {
    octohide: "https://octohide.com/support/android-tutorials/how-to-export-and-use-wireguard-configuration-file",
    proton: "https://protonvpn.com/support/wireguard-configurations",
  };

  function inspectConfig(text) {
    const sections = [];
    let current = null;
    for (const line of text.replace(/^\uFEFF/, "").split(/\r?\n/)) {
      const cleaned = line.split("#", 1)[0].trim();
      if (!cleaned || cleaned.startsWith(";")) continue;
      const section = cleaned.match(/^\[([^\]]+)\]$/);
      if (section) {
        current = {name: section[1].trim().toLowerCase(), fields: new Map(), repeats: new Set()};
        sections.push(current);
      } else if (current) {
        const index = cleaned.indexOf("=");
        if (index > 0) {
          const name = cleaned.slice(0, index).trim().toLowerCase();
          if (current.fields.has(name)) current.repeats.add(name);
          current.fields.set(name, cleaned.slice(index + 1).trim());
        }
      }
    }
    const interfaces = sections.filter(section => section.name === "interface");
    const peers = sections.filter(section => section.name === "peer");
    const key = value => typeof value === "string" && /^[A-Za-z0-9+/]{43}=$/.test(value);
    const problems = [];
    if (interfaces.length !== 1) problems.push("Expected exactly one Interface section.");
    if (sections.some(s => s.name !== "interface" && s.name !== "peer")) problems.push("Unknown configuration section.");
    if (interfaces.some(s => ["privatekey", "mtu", "listenport"].some(name => s.repeats.has(name))) ||
        peers.some(s => ["publickey", "presharedkey", "endpoint", "persistentkeepalive"].some(name => s.repeats.has(name)))) {
      problems.push("Conflicting repeated singleton settings.");
    }
    if (!interfaces[0] || !key(interfaces[0].fields.get("privatekey"))) problems.push("Interface private key is missing or not in standard WireGuard format.");
    if (!interfaces[0]?.fields.get("address")) problems.push("Interface address is missing.");
    if (!peers.length) problems.push("No Peer section found.");
    if (peers.some(peer => !key(peer.fields.get("publickey")))) problems.push("One or more peer public keys are missing or malformed.");
    if (peers.some(peer => !peer.fields.get("allowedips"))) problems.push("One or more peers lack AllowedIPs.");
    if (peers.length && !peers.some(peer => peer.fields.get("endpoint"))) problems.push("No client peer endpoint was found.");
    for (const peer of peers) {
      const endpoint = peer.fields.get("endpoint");
      if (!endpoint) continue;
      const match = /^(?:\[([^\]\s]+)\]|([^:\s/]+)):(\d+)$/.exec(endpoint);
      if (!match || Number(match[3]) < 1 || Number(match[3]) > 65535) {
        problems.push("A peer endpoint has an invalid host or port.");
        continue;
      }
      const host = (match[1] || match[2]).toLowerCase().replace(/\.$/, "");
      if (/^(?:.*\.)?(?:example\.(?:com|net|org)|example|invalid|test)$/.test(host) ||
          /^(?:192\.0\.2|198\.51\.100|203\.0\.113)\.\d+$/.test(host) ||
          /^2001:0?db8(?::|$)/.test(host)) {
        problems.push("A peer uses a documentation endpoint, not a connectable server.");
      }
    }
    return {peers: peers.length, problems};
  }

  const input = byId("config-file");
  const result = byId("profile-result");
  let readId = 0;
  async function inspectFile(file) {
    const id = ++readId;
    if (!file) return;
    if (!/\.conf$/i.test(file.name) || file.size > 1_000_000) {
      result.textContent = "Choose a .conf file no larger than 1 MB.";
      input.value = "";
      return;
    }
    result.textContent = "Checking structure…";
    try {
      const report = inspectConfig(await file.text());
      if (id !== readId) return;
      result.textContent = report.problems.length
        ? "Structure check: " + report.problems.join(" ")
        : "Basic WireGuard structure recognized. " + report.peers + " peer(s). No keys are displayed. Import into the native Android app for full validation and a real handshake.";
    } catch {
      if (id === readId) result.textContent = "Could not read the selected file.";
    } finally {
      if (id === readId) input.value = "";
    }
  }
  if (input) {
    input.addEventListener("change", () => inspectFile(input.files[0]));
    byId("clear-profile").addEventListener("click", () => {
      ++readId;
      input.value = "";
      result.textContent = "No configuration selected.";
    });
    if ("launchQueue" in window) {
      window.launchQueue.setConsumer(async launch => {
        if (!launch.files?.length) return;
        try {
          await inspectFile(await launch.files[0].getFile());
        } catch {
          result.textContent = "The selected file could not be opened. Use the file picker.";
        }
      });
    }
  }

  const note = byId("setup-note");
  if (note) {
    const status = byId("note-status");
    const noteKey = "phonekey23-setup-note-v1";
    try {
      const stored = localStorage.getItem(noteKey);
      if (stored !== null) {
        note.value = stored;
        status.textContent = "Saved note loaded.";
      }
    } catch { status.textContent = "Browser storage is unavailable; notes cannot be saved."; }
    byId("save-note").addEventListener("click", () => {
      // Discourage accidental saving of WireGuard configurations.
      if (/\b(?:PrivateKey|PresharedKey|password|access_token)\s*[:=]/i.test(note.value)) {
        status.textContent = "Remove credentials or private configuration text before saving.";
        return;
      }
      try {
        localStorage.setItem(noteKey, note.value.slice(0, 4000));
        status.textContent = "Note saved on this device.";
      } catch { status.textContent = "Browser storage is unavailable; note not saved."; }
    });
    byId("clear-note").addEventListener("click", () => {
      note.value = "";
      try {
        localStorage.removeItem(noteKey);
        status.textContent = "Local note cleared.";
      } catch { status.textContent = "Could not clear saved storage. Check browser settings."; }
    });
  }

  const params = new URL(location.href).searchParams;
  const shared = byId("shared-result");
  if (shared) {
    const provider = params.get("provider");
    if (Object.hasOwn(publicGuides, provider)) {
      shared.textContent = "Recognized public " + (provider === "octohide" ? "OctoHide" : "Proton VPN") + " guide.";
      const link = byId("shared-link");
      link.href = publicGuides[provider];
      link.hidden = false;
    } else if (provider) {
      shared.textContent = "No recognized provider guide was shared. No shared content was kept.";
    }
    history.replaceState(null, "", location.pathname);
  }

  if (byId("command-title")) {
    const commands = {
      "web+phonekey:profiles": ["Find a provider", "../#providers"],
      "web+phonekey:check": ["Check a profile", "../tools/"],
      "web+phonekey:notes": ["Open setup notes", "../notes/"],
      "web+phonekey:download": ["Download Android app", "../#download"],
    };
    const command = params.get("command");
    if (Object.hasOwn(commands, command)) {
      const [title, destination] = commands[command];
      byId("command-title").textContent = title;
      byId("command-link").textContent = title;
      byId("command-link").href = destination;
    } else if (command) {
      byId("command-status").textContent = "Unsupported command. Use the provider or profile tools below.";
    }
    history.replaceState(null, "", location.pathname);
  }

  const refresh = byId("refresh-guide");
  if (refresh) {
    const status = byId("refresh-status");
    const toggle = byId("periodic-toggle");
    const tag = "phonekey23-refresh-public-guide";
    const pending = "phonekey23-refresh-pending";
    function setPending(value) {
      try { if (value) localStorage.setItem(pending, "yes"); else localStorage.removeItem(pending); } catch {}
    }
    async function requestRefresh() {
      if (!("serviceWorker" in navigator)) {
        status.textContent = "Background refresh is not supported in this browser. Reload when online.";
        return;
      }
      refresh.disabled = true;
      try {
        const registration = await navigator.serviceWorker.getRegistration();
        const worker = registration?.active;
        if (!worker) throw Error("No active worker");
        // Refresh only public, allowlisted site documents. The reply indicates completion.
        const ok = await new Promise(resolve => {
          const channel = new MessageChannel();
          const timer = setTimeout(() => { channel.port1.close(); resolve(false); }, 10000);
          channel.port1.onmessage = event => { clearTimeout(timer); channel.port1.close(); resolve(event.data?.ok === true); };
          worker.postMessage({type: "REFRESH_PUBLIC_GUIDE"}, [channel.port2]);
        });
        if (ok) {
          setPending(false);
          status.textContent = "Public offline guide refreshed.";
        } else {
          setPending(true);
          if ("sync" in registration) {
            try {
              await registration.sync.register(tag);
              status.textContent = "Refresh queued; the browser will retry when online.";
              return;
            } catch {}
          }
          status.textContent = "Refresh pending. This page will retry when online.";
        }
      } catch {
        setPending(true);
        status.textContent = "Offline worker is not ready. Reopen the guide and try again.";
      } finally { refresh.disabled = false; }
    }
    refresh.addEventListener("click", requestRefresh);
    window.addEventListener("online", () => {
      try { if (localStorage.getItem(pending) === "yes") requestRefresh(); } catch {}
    });
    if ("serviceWorker" in navigator) {
      navigator.serviceWorker.ready.then(async registration => {
        try { if (localStorage.getItem(pending) === "yes" && navigator.onLine) requestRefresh(); } catch {}
        if (!("periodicSync" in registration)) return;
        async function updateToggle() {
          const enabled = (await registration.periodicSync.getTags()).includes(tag);
          toggle.textContent = enabled ? "Disable periodic refresh" : "Enable periodic refresh";
          toggle.hidden = false;
          return enabled;
        }
        try { await updateToggle(); } catch { return; }
        toggle.addEventListener("click", async () => {
          toggle.disabled = true;
          try {
            if (await updateToggle()) {
              await registration.periodicSync.unregister(tag);
              status.textContent = "Periodic refresh disabled.";
            } else {
              await registration.periodicSync.register(tag, {minInterval: 24 * 60 * 60 * 1000});
              status.textContent = "Periodic refresh enabled when the browser permits.";
            }
            await updateToggle();
          } catch { status.textContent = "Periodic refresh is unavailable. You can refresh manually."; }
          finally { toggle.disabled = false; }
        });
      }).catch(() => {});
    }
  }
})();
