import { useState, useEffect } from 'react'
import axios from 'axios'

function Dashboard() {
  const [accounts, setAccounts] = useState([])
  const [selectedAccountId, setSelectedAccountId] = useState(null)
  const [balance, setBalance] = useState(null)
  const [lockedBalance, setLockedBalance] = useState(0)
  const [transactions, setTransactions] = useState([])
  const [loadingAccounts, setLoadingAccounts] = useState(true)

  useEffect(() => {
    fetchAccounts()
  }, [])

  useEffect(() => {
    if (!selectedAccountId) return
    fetchBalance()
    fetchTransactions()
    const interval = setInterval(fetchBalance, 3000)
    return () => clearInterval(interval)
  }, [selectedAccountId])

  const fetchAccounts = async () => {
    try {
      const res = await axios.get('/accounts')
      setAccounts(res.data)
      if (res.data.length > 0) {
        setSelectedAccountId(res.data[0].id)
      }
    } catch (err) {
      console.error('Failed to fetch accounts:', err)
    } finally {
      setLoadingAccounts(false)
    }
  }

  const fetchBalance = async () => {
    try {
      const res = await axios.get(`/accounts/${selectedAccountId}`)
      setBalance(res.data.balance)
      setLockedBalance(res.data.lockedBalance || 0)
    } catch (err) {
      console.error('Failed to fetch balance:', err)
    }
  }

  const fetchTransactions = async () => {
    try {
      const res = await axios.get(`/transactions/account/${selectedAccountId}`)
      setTransactions(res.data.slice(0, 5))
    } catch (err) {
      console.error('Failed to fetch transactions:', err)
    }
  }

  const selectedAccount = accounts.find((a) => a.id === selectedAccountId)

  return (
    <div>
      <h1 className="text-2xl font-bold text-gray-900 mb-6">Dashboard</h1>

      <div className="bg-white shadow rounded-lg p-6 mb-6">
        <h2 className="text-lg font-medium text-gray-900 mb-4">Select Account</h2>
        {loadingAccounts ? (
          <p className="text-gray-500">Loading accounts...</p>
        ) : accounts.length === 0 ? (
          <p className="text-gray-500">No accounts found. Create one first.</p>
        ) : (
          <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
            {accounts.map((account) => (
              <button
                key={account.id}
                onClick={() => {
                  setSelectedAccountId(account.id)
                  setBalance(null)
                  setTransactions([])
                }}
                className={`text-left p-4 rounded-lg border-2 transition-colors ${
                  selectedAccountId === account.id
                    ? 'border-indigo-600 bg-indigo-50'
                    : 'border-gray-200 hover:border-gray-300 bg-white'
                }`}
              >
                <div className="flex items-center justify-between mb-1">
                  <span className="font-semibold text-gray-900">{account.accountNumber}</span>
                  <span className={`text-xs px-2 py-0.5 rounded-full ${
                    account.status === 'ACTIVE' ? 'bg-green-100 text-green-700' : 'bg-red-100 text-red-700'
                  }`}>
                    {account.status}
                  </span>
                </div>
                <div className="text-sm text-gray-500">{account.accountType}</div>
              </button>
            ))}
          </div>
        )}
      </div>

      {selectedAccountId && (
        <>
          <div className="bg-white shadow rounded-lg p-6 mb-6">
            <h2 className="text-lg font-medium text-gray-900">Account Balance</h2>
            {selectedAccount && (
              <p className="text-sm text-gray-500 mt-1">
                {selectedAccount.accountNumber} &middot; {selectedAccount.accountType}
              </p>
            )}
            <p className="mt-2 text-3xl font-bold text-indigo-600">
              {balance !== null ? `Rp ${balance.toLocaleString()}` : 'Loading...'}
            </p>
            {lockedBalance > 0 && (
              <p className="mt-1 text-sm text-amber-600">
                Locked: Rp {lockedBalance.toLocaleString()} (pending transactions)
              </p>
            )}
            <p className="text-sm text-gray-500 mt-1">Auto-refreshes every 3 seconds</p>
          </div>

          <div className="bg-white shadow rounded-lg p-6">
            <h2 className="text-lg font-medium text-gray-900 mb-4">Recent Transactions</h2>
            <div className="overflow-x-auto">
              <table className="min-w-full divide-y divide-gray-200">
                <thead>
                  <tr>
                    <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Ref</th>
                    <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Type</th>
                    <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Amount</th>
                    <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Status</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-gray-200">
                  {transactions.map((trx) => (
                    <tr key={trx.id}>
                      <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-900">{trx.refNumber}</td>
                      <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-900">{trx.type}</td>
                      <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-900">
                        Rp {trx.amount?.toLocaleString()}
                      </td>
                      <td className="px-6 py-4 whitespace-nowrap">
                        <span className={`px-2 inline-flex text-xs leading-5 font-semibold rounded-full ${
                          trx.status === 'COMPLETED' ? 'bg-green-100 text-green-800' :
                          trx.status === 'FLAGGED' ? 'bg-red-100 text-red-800' :
                          'bg-yellow-100 text-yellow-800'
                        }`}>
                          {trx.status}
                        </span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </>
      )}
    </div>
  )
}

export default Dashboard
