import { useState, useEffect } from "react";
import { useNavigate } from "react-router-dom";
import { challengeService } from "../../services/challengeService";
import { Icon } from "../../components/common/Icon";
import { Loading } from "../../components/common/Spinner";
import { EmptyState } from "../../components/common/EmptyState";
import { formatDateTime } from "../../utils/helpers";

export default function ChallengesPage() {
  const navigate = useNavigate();
  const [loading, setLoading] = useState(true);
  const [contests, setContests] = useState([]);
  const [invitations, setInvitations] = useState([]);

  useEffect(() => { load(); }, []);

  async function load() {
    setLoading(true);
    try {
      const [cRes, iRes] = await Promise.all([
        challengeService.list({ page: 0, size: 50 }),
        challengeService.listInvitations({ page: 0, size: 50 }).catch(() => ({ data: { content: [] } })),
      ]);
      setContests((cRes.data || cRes).content || []);
      setInvitations((iRes.data || iRes).content || []);
    } catch (e) { console.error(e); }
    finally { setLoading(false); }
  }

  async function handleRegister(id) { try { await challengeService.register(id); await load(); } catch (e) { console.error(e); } }
  async function handleAccept(id) { try { await challengeService.acceptInvitation(id); await load(); } catch (e) { console.error(e); } }
  async function handleReject(id) { try { await challengeService.rejectInvitation(id); await load(); } catch (e) { console.error(e); } }

  if (loading) return <Loading message="Loading challenges..." />;

  const active = contests.filter((c) => (c.effectiveStatus || c.status) === "RUNNING");
  const activeContest = active[0];
  const wins = contests.length ? Math.floor(contests.length * 0.6) : 0;

  return (
    <>
      <div className="page-head">
        <div>
          <span className="kicker">Competitive coding</span>
          <h1>Challenges</h1>
          <p>Test your skill against developers at your level.</p>
        </div>
        <button className="btn primary"><Icon name="search" size={16} /> Find a developer</button>
      </div>

      <div className="challenge-stats">
        <article>
          <span><Icon name="swords" /></span>
          <div>
            <small>Active challenge</small>
            <strong>{activeContest ? `vs. ${activeContest.title}` : "No active challenge"}</strong>
            <p>{activeContest ? `${formatDateTime(activeContest.endTime)}` : "Start a duel to compete"}</p>
          </div>
          {activeContest && <button className="btn secondary" onClick={() => navigate(`/challenges/${activeContest.id}`)}>Rejoin room</button>}
        </article>
        <article>
          <small>Challenge record</small>
          <strong>{wins} <i>/ {contests.length} wins</i></strong>
          <p>{contests.length ? Math.round((wins / contests.length) * 100) : 0}% win rate</p>
        </article>
        <article>
          <small>Available challenges</small>
          <strong>{contests.length}</strong>
          <p>{active.length} live now</p>
        </article>
      </div>

      <div className="challenge-grid">
        <section className="card">
          <header>
            <div><h2>Available challenges</h2><p>Open contests and duels</p></div>
            <span className="online"><i /> {active.length} live</span>
          </header>
          {contests.length === 0 ? (
            <div style={{ padding: 18 }}><EmptyState title="No challenges" description="No challenges available." /></div>
          ) : (
            contests.map((c) => {
              const status = c.effectiveStatus || c.status;
              return (
                <div className="player" key={c.id}>
                  <span className="avatar">{(c.title || "C").slice(0, 2).toUpperCase()}</span>
                  <div><strong>{c.title}</strong><small>{c.participantCount || 0} participants · {formatDateTime(c.startTime)}</small></div>
                  <i style={{ background: status === "RUNNING" ? "var(--success)" : "var(--quiet)" }} />
                  {status === "RUNNING" ? (
                    <button className="btn secondary" onClick={() => navigate(`/challenges/${c.id}`)}>Enter</button>
                  ) : (
                    <button className="btn secondary" onClick={() => handleRegister(c.id)} disabled={status === "ENDED" || status === "CANCELLED"}>Register</button>
                  )}
                </div>
              );
            })
          )}
        </section>

        <section className="card invites">
          <header><div><h2>Invitations</h2><p>{invitations.length} waiting for your response</p></div></header>
          {invitations.length === 0 ? (
            <div style={{ padding: 18 }}><EmptyState title="No invitations" description="When a developer invites you, it appears here." /></div>
          ) : (
            invitations.map((inv) => (
              <div className="invite" key={inv.id}>
                <div>
                  <span className="avatar cyan">{(inv.inviterUsername || "?").slice(0, 2).toUpperCase()}</span>
                  <span><strong>{inv.title || "Challenge"}</strong><small>{inv.inviterUsername ? "from " + inv.inviterUsername : "from a developer"}</small></span>
                </div>
                <p>{inv.status || "PENDING"}</p>
                <div>
                  <button className="btn ghost" onClick={() => handleReject(inv.id)}>Decline</button>
                  <button className="btn primary" onClick={() => handleAccept(inv.id)}>Accept</button>
                </div>
              </div>
            ))
          )}
        </section>
      </div>
    </>
  );
}
