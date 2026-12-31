package com.example.data.ai

object LeoWebsiteDefaults {
    const val DEFAULT_TITLE = "Leo AI — Official Website"

    val DEFAULT_LEO_WEBSITE_HTML = """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Leo AI — Your Personal Intelligence</title>
  <style>
    :root {
      --bg: #ffffff;
      --surface: #f7f9fc;
      --border: #e6ebf2;
      --ink: #111827;
      --muted: #5d697c;
      --blue: #3b6ff5;
      --violet: #7c5ce6;
      --amber: #e59b28;
    }
    * { box-sizing: border-box; margin: 0; padding: 0; }
    html { scroll-behavior: smooth; }
    body {
      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Inter, sans-serif;
      background: var(--bg);
      color: var(--ink);
      line-height: 1.6;
      -webkit-font-smoothing: antialiased;
    }
    header {
      position: sticky;
      top: 0;
      z-index: 20;
      background: rgba(255,255,255,0.9);
      backdrop-filter: blur(12px);
      border-bottom: 1px solid var(--border);
    }
    .nav {
      max-width: 1080px;
      margin: 0 auto;
      padding: 14px 20px;
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 12px;
    }
    .brand {
      display: flex;
      align-items: center;
      gap: 10px;
      font-weight: 700;
      font-size: 18px;
      color: var(--ink);
      text-decoration: none;
    }
    .brand-mark {
      width: 30px;
      height: 30px;
      border-radius: 50%;
      background: conic-gradient(from 140deg, var(--blue), var(--violet), var(--amber), var(--blue));
      display: grid;
      place-items: center;
      color: #fff;
      font-size: 14px;
      box-shadow: 0 4px 14px rgba(59,111,245,0.22);
    }
    .nav-links {
      display: flex;
      gap: 18px;
      align-items: center;
    }
    .nav-links a {
      color: var(--muted);
      text-decoration: none;
      font-size: 14px;
      font-weight: 500;
    }
    .nav-links a:hover { color: var(--ink); }
    .btn {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      padding: 12px 22px;
      border-radius: 999px;
      font-weight: 600;
      font-size: 14px;
      text-decoration: none;
      border: none;
      cursor: pointer;
      transition: transform 0.15s ease, box-shadow 0.2s ease;
    }
    .btn:active { transform: scale(0.97); }
    .btn-primary {
      background: linear-gradient(120deg, var(--blue), var(--violet), var(--amber));
      color: #fff;
      box-shadow: 0 10px 24px rgba(59,111,245,0.22);
    }
    .btn-outline {
      background: #fff;
      color: var(--ink);
      border: 1px solid var(--border);
    }
    .hero {
      max-width: 960px;
      margin: 0 auto;
      padding: 64px 20px 44px;
      text-align: center;
      position: relative;
    }
    .halo {
      width: 96px;
      height: 96px;
      margin: 0 auto 24px;
      border-radius: 50%;
      background: radial-gradient(circle at 30% 30%, rgba(59,111,245,0.22), rgba(124,92,230,0.16), rgba(229,155,40,0.16), transparent 72%);
      display: grid;
      place-items: center;
      animation: breathe 4s ease-in-out infinite;
    }
    .halo-core {
      width: 64px;
      height: 64px;
      border-radius: 50%;
      background: linear-gradient(135deg, var(--blue), var(--violet), var(--amber));
      display: grid;
      place-items: center;
      color: #fff;
      font-size: 28px;
      box-shadow: 0 12px 30px rgba(124,92,230,0.28);
    }
    @keyframes breathe {
      0%, 100% { transform: scale(0.96); }
      50% { transform: scale(1.06); }
    }
    .pill {
      display: inline-block;
      padding: 6px 14px;
      border-radius: 999px;
      background: #eef3ff;
      color: var(--blue);
      font-size: 12px;
      font-weight: 600;
      letter-spacing: 0.02em;
      margin-bottom: 18px;
    }
    h1 {
      font-size: clamp(32px, 6vw, 56px);
      line-height: 1.08;
      letter-spacing: -0.03em;
      margin-bottom: 16px;
    }
    .grad-text {
      background: linear-gradient(110deg, var(--blue), var(--violet), var(--amber));
      -webkit-background-clip: text;
      -webkit-text-fill-color: transparent;
    }
    .hero p {
      font-size: clamp(16px, 2.4vw, 19px);
      color: var(--muted);
      max-width: 600px;
      margin: 0 auto 28px;
    }
    .cta-row {
      display: flex;
      gap: 12px;
      justify-content: center;
      flex-wrap: wrap;
    }
    .demo-bar {
      max-width: 640px;
      margin: 36px auto 0;
      background: var(--surface);
      border: 1px solid var(--border);
      border-radius: 999px;
      padding: 8px 8px 8px 20px;
      display: flex;
      align-items: center;
      gap: 10px;
      box-shadow: 0 8px 26px rgba(17,24,39,0.05);
    }
    .demo-bar input {
      flex: 1;
      border: none;
      background: transparent;
      font-size: 14px;
      color: var(--ink);
      outline: none;
      min-width: 0;
    }
    .demo-output {
      max-width: 640px;
      margin: 12px auto 0;
      padding: 12px 16px;
      border-radius: 14px;
      background: #f3f6ff;
      border: 1px solid #dbe5ff;
      color: #20315c;
      font-size: 14px;
      display: none;
      text-align: left;
    }
    section {
      max-width: 1080px;
      margin: 0 auto;
      padding: 44px 20px;
    }
    .section-head {
      text-align: center;
      margin-bottom: 28px;
    }
    .section-head h2 {
      font-size: clamp(24px, 4vw, 34px);
      letter-spacing: -0.02em;
      margin-bottom: 8px;
    }
    .section-head p { color: var(--muted); font-size: 15px; }
    .grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(230px, 1fr));
      gap: 16px;
    }
    .card {
      background: var(--surface);
      border: 1px solid var(--border);
      border-radius: 22px;
      padding: 22px;
      transition: transform 0.18s ease, box-shadow 0.2s ease;
    }
    .card:hover {
      transform: translateY(-3px);
      box-shadow: 0 14px 32px rgba(17,24,39,0.06);
    }
    .icon-badge {
      width: 42px;
      height: 42px;
      border-radius: 14px;
      display: grid;
      place-items: center;
      font-size: 20px;
      margin-bottom: 14px;
    }
    .b-blue { background: rgba(59,111,245,0.12); color: var(--blue); }
    .b-violet { background: rgba(124,92,230,0.12); color: var(--violet); }
    .b-amber { background: rgba(229,155,40,0.14); color: #b9750e; }
    .card h3 { font-size: 17px; margin-bottom: 6px; }
    .card p { font-size: 14px; color: var(--muted); }
    .banner {
      background: linear-gradient(125deg, #f3f6ff, #f5f1ff, #fff7e9);
      border: 1px solid var(--border);
      border-radius: 26px;
      padding: 36px 24px;
      text-align: center;
    }
    .banner h2 { font-size: clamp(22px, 3.6vw, 30px); margin-bottom: 10px; }
    .banner p { color: var(--muted); max-width: 540px; margin: 0 auto 20px; font-size: 15px; }
    footer {
      border-top: 1px solid var(--border);
      padding: 26px 20px;
      text-align: center;
      color: var(--muted);
      font-size: 13px;
    }
    @media (max-width: 600px) {
      .nav-links { display: none; }
    }
  </style>
</head>
<body>
  <header>
    <div class="nav">
      <a href="#top" class="brand">
        <span class="brand-mark">&#10022;</span>
        <span>Leo AI</span>
      </a>
      <div class="nav-links">
        <a href="#features">Features</a>
        <a href="#studio">Studio</a>
        <a href="#start">Get Started</a>
      </div>
      <a href="#start" class="btn btn-primary" style="padding: 9px 16px; font-size: 13px;">Try Leo</a>
    </div>
  </header>

  <main id="top">
    <div class="hero">
      <div class="halo"><div class="halo-core">&#10022;</div></div>
      <span class="pill">Intelligent · Voice · Live · Studio</span>
      <h1>Think, talk, and create with <span class="grad-text">Leo AI</span></h1>
      <p>A calm, luminous AI companion designed for fluid conversations, live voice calls, video storyboards, and instant web creation.</p>
      <div class="cta-row">
        <a href="#features" class="btn btn-primary">Explore Features</a>
        <a href="#studio" class="btn btn-outline">Open Studio</a>
      </div>

      <div class="demo-bar">
        <input id="demoInput" type="text" placeholder="Ask Leo for a quick idea…" />
        <button class="btn btn-primary" style="padding: 9px 18px;" onclick="previewReply()">Ask</button>
      </div>
      <div id="demoOutput" class="demo-output"></div>
    </div>

    <section id="features">
      <div class="section-head">
        <h2>Everything you need in one clear space</h2>
        <p>Built for speed, clarity, and effortless creativity across every screen.</p>
      </div>
      <div class="grid">
        <div class="card">
          <div class="icon-badge b-blue">&#127908;</div>
          <h3>Voice &amp; Leo Live</h3>
          <p>Speak naturally with real-time dictation or start a continuous two-way voice call with live captions.</p>
        </div>
        <div class="card">
          <div class="icon-badge b-amber">&#127916;</div>
          <h3>Video Production Studio</h3>
          <p>Generate structured scripts, camera cues, scene-by-scene storyboards, and playable voiceover previews.</p>
        </div>
        <div class="card">
          <div class="icon-badge b-violet">&#127760;</div>
          <h3>Web Studio</h3>
          <p>Design responsive websites from a single prompt, preview live on mobile or desktop, and export clean HTML.</p>
        </div>
        <div class="card">
          <div class="icon-badge b-blue">&#129504;</div>
          <h3>Personal Memory</h3>
          <p>Save your style, goals, and routines so Leo adapts naturally to the way you think and work.</p>
        </div>
      </div>
    </section>

    <section id="studio">
      <div class="banner">
        <h2>From first idea to finished storyboard &amp; website</h2>
        <p>Switch seamlessly between chat, live voice, video scripting, and live web previews inside Leo AI Studio.</p>
        <div class="cta-row" id="start">
          <a href="#top" class="btn btn-primary">Launch Preview</a>
          <a href="#features" class="btn btn-outline">See Capabilities</a>
        </div>
      </div>
    </section>
  </main>

  <footer>
    <strong>Leo AI</strong> · Crafted with clarity, voice, and creative intelligence.
  </footer>

  <script>
    function previewReply() {
      const input = document.getElementById('demoInput');
      const out = document.getElementById('demoOutput');
      const q = (input.value || 'Plan a clean launch page').trim();
      out.style.display = 'block';
      out.textContent = 'Leo AI preview ready for: "' + q + '" — use the Web Studio prompt box above to generate a custom full-page site.';
    }
  </script>
</body>
</html>
    """.trimIndent()
}
