import { useEffect, useState } from "react";

const API = "http://localhost:8088/api/accounts";

export default function App() {
  const [accounts, setAccounts] = useState([]);
  const [msg, setMsg] = useState("");
  const [isError, setIsError] = useState(false);

  const [createOwner, setCreateOwner] = useState("");
  const [createBalance, setCreateBalance] = useState("0");

  const [accountId, setAccountId] = useState("");
  const [amount, setAmount] = useState("0");

  const [fromId, setFromId] = useState("");
  const [toId, setToId] = useState("");
  const [transferAmount, setTransferAmount] = useState("0");

  const loadAccounts = async () => {
    const res = await fetch(API);
    if (!res.ok) throw new Error("Failed to load accounts");
    const data = await res.json();
    setAccounts(data);
    if (!accountId && data.length) {
      setAccountId(data[0].id);
      setFromId(data[0].id);
      setToId(data[0].id);
    }
  };

  const run = async (fn) => {
    try {
      setIsError(false);
      setMsg("");
      await fn();
      await loadAccounts();
      setMsg("Success");
    } catch (e) {
      setIsError(true);
      setMsg(e.message || "Request failed");
    }
  };

  useEffect(() => {
    run(loadAccounts);
  }, []);

  const post = async (url, body) => {
    const res = await fetch(url, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body)
    });
    if (!res.ok) {
      const err = await res.json().catch(() => ({}));
      throw new Error(err.message || `HTTP ${res.status}`);
    }
    return res.json();
  };

  return (
    <div className="container">
      <h1>Fast & Reckless Bank</h1>
      <p>Simple React client for account overview, deposit, withdraw, and transfer.</p>

      <div className="grid">
        <div className="card">
          <strong>Create account</strong>
          <input value={createOwner} onChange={(e) => setCreateOwner(e.target.value)} placeholder="Owner name" />
          <input value={createBalance} onChange={(e) => setCreateBalance(e.target.value)} placeholder="Initial balance" />
          <button onClick={() => run(() => post(`${API}/create`, { ownerName: createOwner, initialBalance: createBalance }))}>
            Create
          </button>
        </div>

        <div className="card">
          <strong>Deposit / Withdraw</strong>
          <select value={accountId} onChange={(e) => setAccountId(e.target.value)}>
            {accounts.map((a) => (
              <option key={a.id} value={a.id}>{a.ownerName} ({a.id.slice(0, 8)})</option>
            ))}
          </select>
          <input value={amount} onChange={(e) => setAmount(e.target.value)} placeholder="Amount" />
          <button onClick={() => run(() => post(`${API}/${accountId}/deposit`, { amount }))}>Deposit</button>
          <button className="secondary" onClick={() => run(() => post(`${API}/${accountId}/withdraw`, { amount }))}>Withdraw</button>
        </div>

        <div className="card">
          <strong>Transfer</strong>
          <select value={fromId} onChange={(e) => setFromId(e.target.value)}>
            {accounts.map((a) => (
              <option key={a.id} value={a.id}>From: {a.ownerName}</option>
            ))}
          </select>
          <select value={toId} onChange={(e) => setToId(e.target.value)}>
            {accounts.map((a) => (
              <option key={a.id} value={a.id}>To: {a.ownerName}</option>
            ))}
          </select>
          <input value={transferAmount} onChange={(e) => setTransferAmount(e.target.value)} placeholder="Amount" />
          <button onClick={() => run(() => post(`${API}/${fromId}/transfer`, { toAccountId: toId, amount: transferAmount }))}>
            Transfer
          </button>
        </div>
      </div>

      <small className={`msg ${isError ? "error" : "ok"}`}>{msg}</small>

      <h3>Accounts Overview</h3>
      <button onClick={() => run(loadAccounts)}>Refresh</button>
      <table>
        <thead>
          <tr><th>Owner</th><th>Account ID</th><th>Balance</th></tr>
        </thead>
        <tbody>
          {accounts.map((a) => (
            <tr key={a.id}>
              <td>{a.ownerName}</td>
              <td>{a.id}</td>
              <td>{a.balance}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
