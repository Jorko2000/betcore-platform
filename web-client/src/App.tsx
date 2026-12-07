import { useCallback, useEffect, useMemo, useState } from 'react';

type Selection = { id: string; marketName: string; outcome: string; odds: number; active: boolean };
type Event = { id: string; sport: string; competition: string; homeTeam: string; awayTeam: string; startsAt: string; status: string; selections: Selection[] };
type Wallet = { userId: string; availableBalance: number; currency: string };
type BetSelection = { id?: string; eventId?: string; outcome: string; odds: number };
type Bet = { id: string; stake: number; totalOdds: number; potentialPayout: number; status: string; createdAt: string; selections: BetSelection[] };

const USER_ID = '30000000-0000-4000-8000-000000000001';
const IS_PORTFOLIO_DEMO = import.meta.env.VITE_DEMO_MODE === 'true';
const DEMO_WALLET_KEY = 'betcore-pages-wallet-v1';
const DEMO_BETS_KEY = 'betcore-pages-bets-v1';
const DEMO_WINNERS_KEY = 'betcore-pages-winners-v1';
const api = {
  sportsbook: '/api/sportsbook/api/v1',
  wallet: '/api/wallet/api/v1',
  betting: '/api/betting/api/v1'
};



function demoFixtures(): Event[] {
  const now = Date.now();
  return [
    {
      id: '10000000-0000-4000-8000-000000000001', sport: 'FOOTBALL', competition: 'Demo Premier Division',
      homeTeam: 'Sofia United', awayTeam: 'Black Sea FC', startsAt: new Date(now + 2 * 86400000).toISOString(), status: 'OPEN',
      selections: [
        { id: '20000000-0000-4000-8000-000000000001', marketName: 'Match Winner', outcome: 'Sofia United', odds: 1.85, active: true },
        { id: '20000000-0000-4000-8000-000000000002', marketName: 'Match Winner', outcome: 'Draw', odds: 3.40, active: true },
        { id: '20000000-0000-4000-8000-000000000003', marketName: 'Match Winner', outcome: 'Black Sea FC', odds: 4.20, active: true }
      ]
    },
    {
      id: '10000000-0000-4000-8000-000000000002', sport: 'FOOTBALL', competition: 'Demo Premier Division',
      homeTeam: 'Plovdiv City', awayTeam: 'Danube Athletic', startsAt: new Date(now + 3 * 86400000).toISOString(), status: 'OPEN',
      selections: [
        { id: '20000000-0000-4000-8000-000000000004', marketName: 'Match Winner', outcome: 'Plovdiv City', odds: 2.10, active: true },
        { id: '20000000-0000-4000-8000-000000000005', marketName: 'Match Winner', outcome: 'Draw', odds: 3.10, active: true },
        { id: '20000000-0000-4000-8000-000000000006', marketName: 'Match Winner', outcome: 'Danube Athletic', odds: 3.55, active: true }
      ]
    }
  ];
}

function readDemoWallet(): Wallet {
  try {
    const stored = localStorage.getItem(DEMO_WALLET_KEY);
    if (stored) return JSON.parse(stored) as Wallet;
  } catch { /* Use the sample wallet when browser storage is unavailable. */ }
  return { userId: USER_ID, availableBalance: 250, currency: 'DEMO' };
}

function readDemoBets(): Bet[] {
  try {
    const stored = localStorage.getItem(DEMO_BETS_KEY);
    if (stored) return JSON.parse(stored) as Bet[];
  } catch { /* Start with an empty demo history. */ }
  return [];
}

function readDemoWinners(): Record<string, string> {
  try {
    const stored = localStorage.getItem(DEMO_WINNERS_KEY);
    if (stored) return JSON.parse(stored) as Record<string, string>;
  } catch { /* A missing winner map is normal on first visit. */ }
  return {};
}

function persistDemoState(nextWallet: Wallet, nextBets: Bet[]) {
  try {
    localStorage.setItem(DEMO_WALLET_KEY, JSON.stringify(nextWallet));
    localStorage.setItem(DEMO_BETS_KEY, JSON.stringify(nextBets));
  } catch { /* The demo remains interactive for this session without storage. */ }
}

function createDemoId(): string {
  return typeof crypto !== 'undefined' && 'randomUUID' in crypto
    ? crypto.randomUUID()
    : `demo-${Date.now()}-${Math.random().toString(16).slice(2)}`;
}

async function request<T>(url: string, init?: RequestInit): Promise<T> {
  const response = await fetch(url, { ...init, headers: { 'Content-Type': 'application/json', ...(init?.headers ?? {}) } });
  if (!response.ok) {
    const message = await response.text();
    throw new Error(message || `Request failed (${response.status})`);
  }
  if (response.status === 204) return undefined as T;
  return response.json() as Promise<T>;
}

function App() {
  const [events, setEvents] = useState<Event[]>(() => IS_PORTFOLIO_DEMO ? demoFixtures() : []);
  const [wallet, setWallet] = useState<Wallet | null>(() => IS_PORTFOLIO_DEMO ? readDemoWallet() : null);
  const [bets, setBets] = useState<Bet[]>(() => IS_PORTFOLIO_DEMO ? readDemoBets() : []);
  const [slip, setSlip] = useState<Selection[]>([]);
  const [stake, setStake] = useState('10.00');
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const refresh = useCallback(async () => {
    if (IS_PORTFOLIO_DEMO) {
      setEvents(demoFixtures());
      setWallet(readDemoWallet());
      setBets(readDemoBets());
      return;
    }
    const [nextEvents, nextWallet, nextBets] = await Promise.all([
      request<Event[]>(`${api.sportsbook}/events`),
      request<Wallet>(`${api.wallet}/wallet/${USER_ID}`).catch(() => null),
      request<Bet[]>(`${api.betting}/bets`, { headers: { 'X-Demo-User-Id': USER_ID } }).catch(() => [])
    ]);
    setEvents(nextEvents);
    setWallet(nextWallet);
    setBets(nextBets);
  }, []);

  useEffect(() => { refresh().catch((e: Error) => setError(e.message)); }, [refresh]);

  const totalOdds = useMemo(() => slip.reduce((total, selection) => total * selection.odds, 1), [slip]);
  const potentialPayout = useMemo(() => Number(stake || 0) * totalOdds, [stake, totalOdds]);

  function addSelection(selection: Selection, eventId: string) {
    setError('');
    setMessage('');
    setSlip((current) => {
      const withoutEvent = current.filter((s) => !events.some((event) => event.id === eventId && event.selections.some((candidate) => candidate.id === s.id)));
      return [...withoutEvent, selection];
    });
  }

  async function topUp() {
    setBusy(true); setError(''); setMessage('');
    if (IS_PORTFOLIO_DEMO) {
      const nextWallet = { ...(wallet ?? readDemoWallet()), availableBalance: (wallet ?? readDemoWallet()).availableBalance + 100 };
      setWallet(nextWallet);
      persistDemoState(nextWallet, bets);
      setMessage('100 demo credits added to your browser-only portfolio wallet.');
      setBusy(false);
      return;
    }
    try {
      await request(`${api.wallet}/wallet/${USER_ID}/demo-credit`, {
        method: 'POST', body: JSON.stringify({ amount: 100, referenceId: `demo-credit-${crypto.randomUUID()}` })
      });
      await refresh();
      setMessage('100 demo credits added to your sandbox wallet.');
    } catch (e) { setError((e as Error).message); }
    finally { setBusy(false); }
  }

  async function placeBet() {
    if (slip.length === 0) return;
    setBusy(true); setError(''); setMessage('');
    if (IS_PORTFOLIO_DEMO) {
      const currentWallet = wallet ?? readDemoWallet();
      const amount = Number(stake);
      if (!Number.isFinite(amount) || amount <= 0 || amount > currentWallet.availableBalance) {
        setError('Enter a valid stake that does not exceed your demo wallet balance.');
        setBusy(false);
        return;
      }
      const selected: BetSelection[] = slip.map((selection) => ({
        id: selection.id,
        eventId: events.find((event) => event.selections.some((candidate) => candidate.id === selection.id))?.id,
        outcome: selection.outcome,
        odds: selection.odds
      }));
      const total = selected.reduce((value, selection) => value * selection.odds, 1);
      const placed: Bet = { id: createDemoId(), stake: amount, totalOdds: total, potentialPayout: amount * total, status: 'PENDING', createdAt: new Date().toISOString(), selections: selected };
      const nextWallet = { ...currentWallet, availableBalance: currentWallet.availableBalance - amount };
      const nextBets = [placed, ...bets];
      setWallet(nextWallet); setBets(nextBets); persistDemoState(nextWallet, nextBets);
      setSlip([]);
      setMessage(`Demo bet ${placed.id.slice(0, 8)} accepted. Potential payout: ${placed.potentialPayout.toFixed(2)} demo credits.`);
      setBusy(false);
      return;
    }
    try {
      const placed = await request<Bet>(`${api.betting}/bets`, {
        method: 'POST',
        headers: { 'X-Demo-User-Id': USER_ID, 'Idempotency-Key': crypto.randomUUID() },
        body: JSON.stringify({ stake: Number(stake), selectionIds: slip.map((s) => s.id) })
      });
      setSlip([]);
      setMessage(`Bet ${placed.id.slice(0, 8)} accepted. Potential payout: ${placed.potentialPayout.toFixed(2)} demo credits.`);
      await refresh();
    } catch (e) { setError((e as Error).message); }
    finally { setBusy(false); }
  }

  async function declareResult(event: Event, selection: Selection) {
    setBusy(true); setError(''); setMessage('');
    if (IS_PORTFOLIO_DEMO) {
      const winners = { ...readDemoWinners(), [event.id]: selection.id };
      try { localStorage.setItem(DEMO_WINNERS_KEY, JSON.stringify(winners)); } catch { /* In-memory result still applies below. */ }
      let payoutToCredit = 0;
      const nextBets = bets.map((bet) => {
        if (bet.status !== 'PENDING') return bet;
        const related = bet.selections.filter((item) => item.eventId === event.id);
        if (related.length > 0 && related.some((item) => item.id !== selection.id)) return { ...bet, status: 'LOST' };
        const fullyResolved = bet.selections.every((item) => !!item.eventId && winners[item.eventId] === item.id);
        if (fullyResolved) { payoutToCredit += bet.potentialPayout; return { ...bet, status: 'WON' }; }
        return bet;
      });
      const currentWallet = wallet ?? readDemoWallet();
      const nextWallet = { ...currentWallet, availableBalance: currentWallet.availableBalance + payoutToCredit };
      setBets(nextBets); setWallet(nextWallet); persistDemoState(nextWallet, nextBets);
      setMessage(`Demo result recorded: ${selection.outcome} won ${event.homeTeam} vs ${event.awayTeam}. ${payoutToCredit > 0 ? `${payoutToCredit.toFixed(2)} demo credits were credited.` : 'Accumulator bets remain pending until all their events are resolved.'}`);
      setSlip((current) => current.filter((item) => !event.selections.some((candidate) => candidate.id === item.id)));
      setBusy(false);
      return;
    }
    try {
      await request(`${api.sportsbook}/demo/events/${event.id}/result`, {
        method: 'POST', body: JSON.stringify({ winningSelectionId: selection.id })
      });
      setMessage(`Demo result submitted for ${event.homeTeam} vs ${event.awayTeam}. Settlement is processed asynchronously through Kafka.`);
      setSlip((current) => current.filter((s) => !event.selections.some((candidate) => candidate.id === s.id)));
      await refresh();
    } catch (e) { setError((e as Error).message); }
    finally { setBusy(false); }
  }

  return (
    <main className="shell">
      <header className="topbar">
        <div className="brand"><span className="brand-mark">B</span><div><strong>BETCORE</strong><small>SPORTSBOOK ENGINE</small></div></div>
        <div className="topbar-right"><span className="env-pill"><i /> {IS_PORTFOLIO_DEMO ? 'GITHUB PORTFOLIO PREVIEW' : 'SANDBOX ENVIRONMENT'}</span><span className="avatar">JD</span></div>
      </header>

      <section className="hero">
        <div><div className="eyebrow">PORTFOLIO DEMONSTRATION · JAVA 21</div><h1>Sportsbook <em>platform</em></h1><p>Explore demo fixtures, build a bet slip and follow the event-driven settlement lifecycle.</p></div>
        <div className="hero-stat"><span>DEMO WALLET BALANCE</span><strong>{wallet ? wallet.availableBalance.toFixed(2) : '—'} <small>CR</small></strong><button className="secondary-btn" onClick={topUp} disabled={busy}>＋ Add 100 demo credits</button></div>
      </section>

      {IS_PORTFOLIO_DEMO && <div className="notice success">Interactive GitHub portfolio preview. Uses sample fixtures and browser-local demo credits; no live sportsbook or real-money transactions are connected.</div>}
      {(message || error) && <div className={error ? 'notice error' : 'notice success'}>{error || message}<button onClick={() => { setError(''); setMessage(''); }}>×</button></div>}

      <div className="layout">
        <section className="main-column">
          <div className="section-heading"><div><span className="eyebrow">UPCOMING FIXTURES</span><h2>Football markets</h2></div><span className="live-count">{events.length} EVENTS AVAILABLE</span></div>
          <div className="event-list">
            {events.map((event) => (
              <article className="event-card" key={event.id}>
                <div className="event-meta"><span>{event.competition}</span><span>{new Date(event.startsAt).toLocaleString()}</span></div>
                <div className="teams"><div><b>{event.homeTeam}</b><span>HOME</span></div><span className="versus">VS</span><div className="away"><b>{event.awayTeam}</b><span>AWAY</span></div></div>
                <div className="market-label">MATCH WINNER <span>DECIMAL ODDS</span></div>
                <div className="odds-grid">
                  {event.selections.map((selection) => (
                    <button key={selection.id} className={slip.some((s) => s.id === selection.id) ? 'odd selected' : 'odd'}
                      disabled={!selection.active || busy} onClick={() => addSelection(selection, event.id)}>
                      <span>{selection.outcome}</span><strong>{selection.odds.toFixed(2)}</strong>
                    </button>
                  ))}
                </div>
                <details className="operator-panel"><summary>Demo operator: declare a result</summary><div className="operator-actions">{event.selections.map((selection) => <button key={selection.id} disabled={busy} onClick={() => declareResult(event, selection)}>Winner: {selection.outcome}</button>)}</div><p>{IS_PORTFOLIO_DEMO ? 'Browser-only result simulation; no backend connection is required.' : 'For local demonstrations only. This publishes an event-result message to Kafka.'}</p></details>
              </article>
            ))}
            {events.length === 0 && <div className="empty-state">No open fixtures are available. Check whether the Sportsbook service is running.</div>}
          </div>
        </section>

        <aside className="side-column">
          <section className="slip-card">
            <div className="slip-heading"><div><span className="eyebrow">YOUR SELECTIONS</span><h2>Bet slip</h2></div><span className="count-badge">{slip.length}</span></div>
            {slip.length === 0 ? <div className="empty-slip"><div className="ticket-icon">▤</div><b>Your slip is empty</b><span>Select an outcome to add it to your bet slip.</span></div> : <>
              <div className="slip-items">{slip.map((selection) => <div className="slip-item" key={selection.id}><div><b>{selection.outcome}</b><span>{selection.marketName}</span></div><strong>{selection.odds.toFixed(2)}</strong><button aria-label="Remove selection" onClick={() => setSlip((current) => current.filter((s) => s.id !== selection.id))}>×</button></div>)}</div>
              <label className="stake-label" htmlFor="stake">STAKE <span>DEMO CREDITS</span></label>
              <input id="stake" type="number" min="1" max="500" step="0.01" value={stake} onChange={(e) => setStake(e.target.value)} />
              <div className="slip-summary"><div><span>Total odds</span><b>{totalOdds.toFixed(4)}</b></div><div><span>Potential payout</span><strong>{potentialPayout.toFixed(2)} CR</strong></div></div>
              <button className="place-btn" onClick={placeBet} disabled={busy || !wallet || Number(stake) <= 0 || slip.length === 0}> {busy ? 'Processing…' : 'Place demo bet'} </button>
              {!wallet && <p className="hint">Add demo credits to initialize your sandbox wallet.</p>}
              <p className="disclaimer">Sandbox credits have no monetary value. No real-money wagering is enabled.</p>
            </>}
          </section>

          <section className="history-card"><div className="section-heading compact"><div><span className="eyebrow">ACCOUNT ACTIVITY</span><h2>Recent bets</h2></div><button className="refresh-btn" onClick={() => refresh().catch((e: Error) => setError(e.message))}>↻</button></div>
            {bets.length === 0 ? <p className="muted">Your accepted demo bets will appear here.</p> : <div className="history-list">{bets.map((bet) => <div className="history-item" key={bet.id}><div><b>{bet.selections.map((s) => s.outcome).join(' · ')}</b><small>{new Date(bet.createdAt).toLocaleString()}</small></div><div className="history-right"><strong>{bet.stake.toFixed(2)} CR</strong><span className={`status ${bet.status.toLowerCase()}`}>{bet.status}</span></div></div>)}</div>}
          </section>
        </aside>
      </div>
      <footer><span>BETCORE · INDEPENDENT PORTFOLIO DEMO</span><span>{IS_PORTFOLIO_DEMO ? 'Interactive static preview · browser-local sample data' : 'Java 21 · Spring Boot · PostgreSQL · Redis · Kafka'}</span></footer>
    </main>
  );
}

export default App;
