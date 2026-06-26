import { useState, useEffect } from 'react'
import axios from 'axios'

function Transactions() {
  const [accounts, setAccounts] = useState([])
  const [selectedAccountId, setSelectedAccountId] = useState('')
  const [transactions, setTransactions] = useState([])
  const [searchReceiver, setSearchReceiver] = useState('')
  const [searchResults, setSearchResults] = useState(null)

  useEffect(() => {
    const fetchAccounts = async () => {
      try {
        const res = await axios.get('/accounts')
        setAccounts(res.data)
        if (res.data.length > 0) {
          setSelectedAccountId(res.data[0].id)
        }
      } catch (err) {
        console.error('Failed to fetch accounts:', err)
      }
    }
    fetchAccounts()
  }, [])

  useEffect(() => {
    if (!selectedAccountId) return
    setSearchResults(null)
    fetchTransactions()
  }, [selectedAccountId])

  const fetchTransactions = async () => {
    try {
      const res = await axios.get(`/transactions/account/${selectedAccountId}`)
      setTransactions(res.data)
    } catch (err) {
      console.error('Failed to fetch transactions:', err)
    }
  }

  const handleSearch = async () => {
    try {
      const params = { accountId: selectedAccountId }
      if (searchReceiver) params.receiverName = searchReceiver
      const res = await axios.get('/reporting/transactions/search', { params })
      setSearchResults(res.data)
    } catch (err) {
      console.error('Search failed:', err)
    }
  }

  const displayData = searchResults || transactions

  return (
    <div>
      <h1 className="text-2xl font-bold text-gray-900 mb-6">Transaction History</h1>

      <div className="bg-white shadow rounded-lg p-6 mb-6">
        <div className="mb-4">
          <label className="block text-sm font-medium text-gray-700">Select Account</label>
          <select
            value={selectedAccountId}
            onChange={(e) => setSelectedAccountId(e.target.value)}
            className="mt-1 block w-full border border-gray-300 rounded-md shadow-sm py-2 px-3 focus:outline-none focus:ring-indigo-500 focus:border-indigo-500"
          >
            {accounts.map((account) => (
              <option key={account.id} value={account.id}>
                {account.accountNumber} &mdash; {account.accountType}
              </option>
            ))}
          </select>
        </div>
        <div className="flex space-x-4">
          <input
            type="text"
            value={searchReceiver}
            onChange={(e) => setSearchReceiver(e.target.value)}
            placeholder="Search by receiver name..."
            className="flex-1 border border-gray-300 rounded-md shadow-sm py-2 px-3 focus:outline-none focus:ring-indigo-500 focus:border-indigo-500"
          />
          <button
            onClick={handleSearch}
            className="px-4 py-2 border border-transparent rounded-md shadow-sm text-sm font-medium text-white bg-indigo-600 hover:bg-indigo-700"
          >
            Search
          </button>
          {searchResults && (
            <button
              onClick={() => { setSearchResults(null); setSearchReceiver(''); }}
              className="px-4 py-2 border border-gray-300 rounded-md shadow-sm text-sm font-medium text-gray-700 bg-white hover:bg-gray-50"
            >
              Clear
            </button>
          )}
        </div>
      </div>

      <div className="bg-white shadow rounded-lg p-6">
        <div className="overflow-x-auto">
          <table className="min-w-full divide-y divide-gray-200">
            <thead>
              <tr>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Date</th>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Ref</th>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Receiver</th>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Category</th>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Type</th>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Amount</th>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Status</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-200">
              {displayData.map((trx) => (
                <tr key={trx.id}>
                  <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-500">
                    {new Date(trx.createdAt).toLocaleDateString()}
                  </td>
                  <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-900">{trx.refNumber}</td>
                  <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-900">{trx.receiverName || '-'}</td>
                  <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-900">{trx.category || '-'}</td>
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

export default Transactions
