import { useState, useEffect } from 'react'
import axios from 'axios'

function Transfer() {
  const [accounts, setAccounts] = useState([])
  const [sourceAccountId, setSourceAccountId] = useState('')
  const [recipientAccountId, setRecipientAccountId] = useState('')
  const [form, setForm] = useState({
    amount: '',
    receiverName: '',
    category: '',
    description: '',
    clientRef: ''
  })
  const [result, setResult] = useState(null)
  const [error, setError] = useState(null)

  useEffect(() => {
    const fetchAccounts = async () => {
      try {
        const res = await axios.get('/accounts')
        setAccounts(res.data)
        if (res.data.length > 0) {
          setSourceAccountId(res.data[0].id)
          setRecipientAccountId(res.data.length > 1 ? res.data[1].id : res.data[0].id)
        }
      } catch (err) {
        console.error('Failed to fetch accounts:', err)
      }
    }
    fetchAccounts()
  }, [])

  const handleSubmit = async (e) => {
    e.preventDefault()
    setError(null)
    setResult(null)

    try {
      const res = await axios.post('/transactions/transfer', {
        accountId: sourceAccountId,
        counterpartyAccountId: recipientAccountId,
        ...form,
        amount: parseFloat(form.amount)
      })
      setResult(res.data)
    } catch (err) {
      setError(err.response?.data?.message || 'Transfer failed')
    }
  }

  const selectedAccount = accounts.find((a) => a.id === sourceAccountId)
  const selectedRecipient = accounts.find((a) => a.id === recipientAccountId)

  return (
    <div>
      <h1 className="text-2xl font-bold text-gray-900 mb-6">Transfer Funds</h1>

      <div className="bg-white shadow rounded-lg p-6">
        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label className="block text-sm font-medium text-gray-700">Source of Fund</label>
            <select
              value={sourceAccountId}
              onChange={(e) => setSourceAccountId(e.target.value)}
              className="mt-1 block w-full border border-gray-300 rounded-md shadow-sm py-2 px-3 focus:outline-none focus:ring-indigo-500 focus:border-indigo-500"
              required
            >
              {accounts.map((account) => (
                <option key={account.id} value={account.id}>
                  {account.accountNumber} &mdash; {account.accountType} &mdash; Rp {account.balance?.toLocaleString()}
                </option>
              ))}
            </select>
            {selectedAccount && (
              <p className="mt-1 text-sm text-gray-500">
                Balance: Rp {selectedAccount.balance?.toLocaleString()}
              </p>
            )}
          </div>

          <div>
            <label className="block text-sm font-medium text-gray-700">Recipient Account</label>
            <select
              value={recipientAccountId}
              onChange={(e) => setRecipientAccountId(e.target.value)}
              className="mt-1 block w-full border border-gray-300 rounded-md shadow-sm py-2 px-3 focus:outline-none focus:ring-indigo-500 focus:border-indigo-500"
              required
            >
              {accounts
                .filter((a) => a.id !== sourceAccountId)
                .map((account) => (
                  <option key={account.id} value={account.id}>
                    {account.accountNumber} &mdash; {account.accountType} &mdash; Rp {account.balance?.toLocaleString()}
                  </option>
                ))}
            </select>
          </div>

          <div>
            <label className="block text-sm font-medium text-gray-700">Amount (IDR)</label>
            <input
              type="number"
              value={form.amount}
              onChange={(e) => setForm({ ...form, amount: e.target.value })}
              className="mt-1 block w-full border border-gray-300 rounded-md shadow-sm py-2 px-3 focus:outline-none focus:ring-indigo-500 focus:border-indigo-500"
              required
            />
          </div>

          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="block text-sm font-medium text-gray-700">Receiver Name</label>
              <input
                type="text"
                value={form.receiverName}
                onChange={(e) => setForm({ ...form, receiverName: e.target.value })}
                className="mt-1 block w-full border border-gray-300 rounded-md shadow-sm py-2 px-3 focus:outline-none focus:ring-indigo-500 focus:border-indigo-500"
              />
            </div>
            <div>
              <label className="block text-sm font-medium text-gray-700">Category</label>
              <input
                type="text"
                value={form.category}
                onChange={(e) => setForm({ ...form, category: e.target.value })}
                className="mt-1 block w-full border border-gray-300 rounded-md shadow-sm py-2 px-3 focus:outline-none focus:ring-indigo-500 focus:border-indigo-500"
              />
            </div>
          </div>

          <div>
            <label className="block text-sm font-medium text-gray-700">Description</label>
            <input
              type="text"
              value={form.description}
              onChange={(e) => setForm({ ...form, description: e.target.value })}
              className="mt-1 block w-full border border-gray-300 rounded-md shadow-sm py-2 px-3 focus:outline-none focus:ring-indigo-500 focus:border-indigo-500"
            />
          </div>

          <div>
            <label className="block text-sm font-medium text-gray-700">Client Reference (for idempotency test)</label>
            <input
              type="text"
              value={form.clientRef}
              onChange={(e) => setForm({ ...form, clientRef: e.target.value })}
              className="mt-1 block w-full border border-gray-300 rounded-md shadow-sm py-2 px-3 focus:outline-none focus:ring-indigo-500 focus:border-indigo-500"
              placeholder="Use same ref to test idempotency"
              required
            />
          </div>

          <button
            type="submit"
            className="w-full flex justify-center py-2 px-4 border border-transparent rounded-md shadow-sm text-sm font-medium text-white bg-indigo-600 hover:bg-indigo-700 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-indigo-500"
          >
            Submit Transfer
          </button>
        </form>

        {result && (
          <div className="mt-4 p-4 bg-green-50 border border-green-200 rounded-md">
            <p className="text-green-800">Transfer submitted successfully!</p>
            <p className="text-sm text-green-600">Transaction ID: {result.id}</p>
            <p className="text-sm text-green-600">Status: {result.status}</p>
          </div>
        )}

        {error && (
          <div className="mt-4 p-4 bg-red-50 border border-red-200 rounded-md">
            <p className="text-red-800">{error}</p>
          </div>
        )}
      </div>
    </div>
  )
}

export default Transfer
