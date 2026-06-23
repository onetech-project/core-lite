import { useState, useEffect } from 'react'
import axios from 'axios'

const ACCOUNT_ID = '550e8400-e29b-41d4-a716-446655440000'

function Dashboard() {
  const [balance, setBalance] = useState(null)
  const [transactions, setTransactions] = useState([])

  useEffect(() => {
    fetchBalance()
    fetchTransactions()
    const interval = setInterval(fetchBalance, 3000)
    return () => clearInterval(interval)
  }, [])

  const fetchBalance = async () => {
    try {
      const res = await axios.get(`/accounts/${ACCOUNT_ID}/balance`)
      setBalance(res.data.balance)
    } catch (err) {
      console.error('Failed to fetch balance:', err)
    }
  }

  const fetchTransactions = async () => {
    try {
      const res = await axios.get(`/transactions/account/${ACCOUNT_ID}`)
      setTransactions(res.data.slice(0, 5))
    } catch (err) {
      console.error('Failed to fetch transactions:', err)
    }
  }

  return (
    <div>
      <h1 className="text-2xl font-bold text-gray-900 mb-6">Dashboard</h1>

      <div className="bg-white shadow rounded-lg p-6 mb-6">
        <h2 className="text-lg font-medium text-gray-900">Account Balance</h2>
        <p className="mt-2 text-3xl font-bold text-indigo-600">
          {balance !== null ? `Rp ${balance.toLocaleString()}` : 'Loading...'}
        </p>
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
    </div>
  )
}

export default Dashboard
