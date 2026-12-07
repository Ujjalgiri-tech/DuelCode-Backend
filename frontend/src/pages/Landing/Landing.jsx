import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { Icon } from "../../components/common/Icon";
import { Logo } from "../../components/common/Logo";
import { useTheme } from "../../context/ThemeContext";

const features = [
  ["sparkle", "Adaptive AI practice", "Recommendations evolve with your strengths, gaps, and recent performance."],
  ["terminal", "Secure code execution", "Run solutions through a backend-managed Judge0 workflow."],
  ["target", "Personalized learning", "Follow a focused path calibrated to your programming level."],
  ["braces", "Master DSA", "Practice structured modules from arrays through dynamic programming."],
  ["swords", "Live competitions", "Challenge peers in focused, fair, real-time coding rooms."],
  ["chart", "Actionable analytics", "Understand accuracy, consistency, speed, and topic-level progress."],
];

const modules = ["Arrays", "Strings", "Linked lists", "Trees", "Graphs", "Dynamic programming"];

function ThemeToggle() {
  const { theme, toggleTheme } = useTheme();
  return (
    <button className="icon-btn" aria-label="Toggle color theme" onClick={toggleTheme}>
      <Icon name={theme === "dark" ? "sun" : "moon"} />
    </button>
  );
}

function CodePreview() {
  return (
    <div className="code-preview">
      <div className="window-bar">
        <span className="dots"><i /><i /><i /></span>
        <span>two_sum.py</span>
        <em>Ready</em>
      </div>
      <div className="preview-main">
        <aside>
          <Icon name="code" size={18} />
          <Icon name="search" size={18} />
          <Icon name="book" size={18} />
        </aside>
        <pre>
          <code>
            <b>1</b> <i>def</i> <u>two_sum</u>(nums, target):{"\n"}
            <b>2</b> seen = {"{}"}{"\n"}
            <b>3</b> <i>for</i> i, value <i>in</i> <u>enumerate</u>(nums):{"\n"}
            <b>4</b> diff = target - value{"\n"}
            <b>5</b> <i>if</i> diff <i>in</i> seen:{"\n"}
            <b>6</b> <i>return</i> [seen[diff], i]{"\n"}
            <b>7</b> seen[value] = i
          </code>
        </pre>
      </div>
      <div className="test-pass">
        <span><Icon name="check" size={15} /></span>
        <div>
          <strong>All test cases passed</strong>
          <small>12 / 12 tests · 42 ms</small>
        </div>
        <em>Accepted</em>
      </div>
      <div className="float-card">
        <Icon name="flame" />
        <span><small>Current streak</small><strong>14 days</strong></span>
      </div>
    </div>
  );
}

function SectionTitle({ kicker, title, text }) {
  return (
    <div className="section-title">
      <div className="eyebrow">{kicker}</div>
      <h2>{title}</h2>
      <p>{text}</p>
    </div>
  );
}

export default function LandingPage() {
  const navigate = useNavigate();
  const [open, setOpen] = useState(false);

  return (
    <div>
      <header className="site-header">
        <div className="container nav">
          <Link className="brand" to="/" id="home"><Logo /></Link>
          <nav className={open ? "open" : ""}>
            <a href="#home" onClick={() => setOpen(false)}>Home</a>
            <a href="#features" onClick={() => setOpen(false)}>Features</a>
            <a href="#how" onClick={() => setOpen(false)}>How it works</a>
            <a href="#challenges" onClick={() => setOpen(false)}>Challenges</a>
            <a href="#about" onClick={() => setOpen(false)}>About us</a>
          </nav>
          <div className="nav-actions">
            <ThemeToggle />
            <button className="btn ghost" onClick={() => navigate("/login")}>Log in</button>
            <button className="btn primary" onClick={() => navigate("/register")}>Get started</button>
            <button className="menu" onClick={() => setOpen(!open)} aria-label="Open navigation">
              <Icon name={open ? "x" : "menu"} />
            </button>
          </div>
        </div>
      </header>

      <main>
        <section id="home" className="hero">
          <div className="container hero-grid">
            <div className="hero-copy">
              <div className="eyebrow"><Icon name="sparkle" size={15} /> AI-powered adaptive learning</div>
              <h1>Challenge your limits.<br /><span>Master your code.</span></h1>
              <p>
                DuelCode turns every practice session into a focused path forward—adapting questions
                to your level, evaluating real code, and connecting you with developers ready to
                compete.
              </p>
              <div className="hero-actions">
                <button className="btn primary" onClick={() => navigate("/register")}>
                  Start practicing free <Icon name="arrow" size={16} />
                </button>
                <button className="btn secondary" onClick={() => navigate("/challenges")}>
                  Explore challenges <Icon name="swords" size={16} />
                </button>
              </div>
              <div className="proof">
                <div><span>AK</span><span>JM</span><span>RS</span></div>
                <p><strong>12,000+</strong> developers building momentum</p>
              </div>
            </div>
            <CodePreview />
          </div>
        </section>

        <section className="trust">
          <div className="container">
            <span>Practice smarter</span>
            <span>Execute securely</span>
            <span>Compete fairly</span>
            <span>Improve consistently</span>
          </div>
        </section>

        <section id="features" className="section">
          <div className="container">
            <SectionTitle
              kicker="Built for measurable growth"
              title="Everything you need to become a stronger developer"
              text="A focused workspace that connects learning, practice, competition, and insight."
            />
            <div className="feature-grid">
              {features.map(([icon, title, text]) => (
                <article className="feature" key={title}>
                  <span><Icon name={icon} /></span>
                  <h3>{title}</h3>
                  <p>{text}</p>
                  <button onClick={() => navigate("/register")}>Learn more <Icon name="arrow" size={14} /></button>
                </article>
              ))}
            </div>
          </div>
        </section>

        <section id="how" className="section muted">
          <div className="container how">
            <div>
              <div className="eyebrow">How DuelCode works</div>
              <h2>From assessment to mastery, one clear path.</h2>
              <p>No endless browsing or one-size-fits-all lists. DuelCode continually focuses your effort where it matters most.</p>
              <button className="btn primary" onClick={() => navigate("/register")}>Take your assessment <Icon name="arrow" size={16} /></button>
            </div>
            <div className="steps">
              {[
                "Create your account and complete a focused skill assessment.",
                "Get a learning path calibrated to your programming level.",
                "Solve in a professional workspace with execution feedback.",
                "Track progress, strengthen weak topics, and challenge your peers.",
              ].map((x, i) => (
                <div className="step" key={x}><span>0{i + 1}</span><p>{x}</p></div>
              ))}
            </div>
          </div>
        </section>

        <section className="section">
          <div className="container">
            <SectionTitle
              kicker="Structured learning paths"
              title="Practice every essential programming module"
              text="Build durable foundations, then progress into patterns that power advanced problem solving."
            />
            <div className="module-links">
              {modules.map((x, i) => (
                <button onClick={() => navigate("/questions")} key={x}>
                  <span>{String(i + 1).padStart(2, "0")}</span>
                  {x}
                  <Icon name="chevron" size={16} />
                </button>
              ))}
            </div>
          </div>
        </section>

        <section id="challenges" className="section competition">
          <div className="container competition-grid">
            <div className="versus">
              <div><span className="avatar cyan">YK</span><strong>You</strong><small>2 / 3 solved</small></div>
              <b>VS</b>
              <div><span className="avatar">NP</span><strong>Nora P.</strong><small>1 / 3 solved</small></div>
              <footer><span><i /> Challenge live</span><strong>18:42</strong></footer>
            </div>
            <div>
              <div className="eyebrow"><Icon name="swords" size={15} /> Real-time challenges</div>
              <h2>Pressure reveals progress.</h2>
              <p>Invite another developer, enter a private room, and solve identical questions under the same clock. Correctness comes first; efficient execution breaks the tie.</p>
              <ul>
                <li><Icon name="check" /> Shared questions, independent editors</li>
                <li><Icon name="check" /> Live score and submission status</li>
                <li><Icon name="check" /> Optional, consent-based video chat</li>
              </ul>
              <button className="btn primary" onClick={() => navigate("/challenges")}>Find a challenger <Icon name="arrow" size={16} /></button>
            </div>
          </div>
        </section>

        <section id="about" className="section">
          <div className="container faq">
            <div>
              <div className="eyebrow">Frequently asked</div>
              <h2>Questions, answered.</h2>
              <p>DuelCode makes deliberate practice clear, secure, and motivating.</p>
            </div>
            <div>
              {[
                ["How does adaptive difficulty work?", "Your assessment and recent submission patterns determine topic and difficulty recommendations."],
                ["Which languages are supported?", "The workspace is designed for common competitive programming languages through Judge0."],
                ["Are video challenges recorded?", "No. Camera and microphone access is optional, explicit, and never recorded."],
              ].map(([q, a], i) => (
                <details key={q} open={i === 0}>
                  <summary>{q}<span>+</span></summary>
                  <p>{a}</p>
                </details>
              ))}
            </div>
          </div>
        </section>

        <section className="cta-section">
          <div className="container cta">
            <div>
              <span>Your next level starts here</span>
              <h2>Write better code. Build real confidence.</h2>
            </div>
            <button className="btn secondary" onClick={() => navigate("/register")}>Start practicing free <Icon name="arrow" size={16} /></button>
          </div>
        </section>
      </main>

      <footer className="site-footer">
        <div className="container footer-grid">
          <div>
            <Logo />
            <p>Adaptive coding practice for developers who want measurable progress.</p>
          </div>
          <div>
            <strong>Platform</strong>
            <a href="#features">Features</a>
            <a href="#how">How it works</a>
            <Link to="/questions">Questions</Link>
          </div>
          <div>
            <strong>Company</strong>
            <a href="#about">About us</a>
            <a href="#about">Contact</a>
            <a href="#about">Privacy</a>
          </div>
          <div>
            <strong>Connect</strong>
            <a href="#about">GitHub</a>
            <a href="#about">LinkedIn</a>
            <a href="#about">X / Twitter</a>
          </div>
        </div>
        <div className="container copyright">
          <span>© 2026 DuelCode. Built for focused developers.</span>
          <span>Secure by design</span>
        </div>
      </footer>
    </div>
  );
}
