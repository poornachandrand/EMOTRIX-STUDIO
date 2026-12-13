const EMOTRIX = {
  getState() {
    try {
      return JSON.parse(localStorage.getItem("emotrix_session") || "null") || {
        consent: { text: false, voice: false, cam: false },
        selfReport: "Calm / Focused",
        text: null,
        voice: null,
        cam: null,
        moodHistory: [
          { day: "Mon", score: 64 },
          { day: "Tue", score: 70 },
          { day: "Wed", score: 58 },
          { day: "Thu", score: 66 },
          { day: "Fri", score: 74 },
          { day: "Sat", score: 79 }
        ]
      };
    } catch (e) {
      return { consent: { text: false, voice: false, cam: false }, selfReport: "Calm / Focused", text: null, voice: null, cam: null, moodHistory: [] };
    }
  },
  saveState(st) {
    localStorage.setItem("emotrix_session", JSON.stringify(st));
  },
  clearAll() {
    localStorage.removeItem("emotrix_session");
    alert("Privacy Wipe Complete (FR-09): All session inputs, consent flags, and mood history have been deleted.");
    window.location.href = "index.html";
  },
  renderHeader(activePage) {
    const pages = [
      { id: "index.html", label: "1. Consent & Home" },
      { id: "companion.html", label: "2. AI Companion" },
      { id: "voice.html", label: "3. Voice Prosody" },
      { id: "camera.html", label: "4. Camera Vision" },
      { id: "fusion.html", label: "5. Multimodal Fusion" },
      { id: "trends.html", label: "6. Mood & Breathing" },
      { id: "stress.html", label: "7. Stress & Support" }
    ];
    const links = pages.map(p => `<a href="${p.id}" class="${p.id === activePage ? "active" : ""}">${p.label}</a>`).join("");
    document.getElementById("appHeader").innerHTML = `
      <div>
        <div class="brand">EMOTRIX <span>STUDIO</span></div>
        <div style="font-size:0.72rem;color:var(--muted);">Multimodal Student Well-Being • Non-Diagnostic • Local-Only</div>
      </div>
      <nav>${links}</nav>
      <button type="button" class="btn-danger" onclick="EMOTRIX.clearAll()">Clear Session (FR-09)</button>
    `;
  }
};
