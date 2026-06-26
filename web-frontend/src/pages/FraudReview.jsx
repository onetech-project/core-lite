import { useState, useEffect } from 'react'
import axios from 'axios'

function FraudReview() {
  const [alerts, setAlerts] = useState([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    fetchAlerts()
  }, [])

  const fetchAlerts = async () => {
    try {
      const res = await axios.get('/fraud/alerts?status=PENDING')
      setAlerts(res.data)
    } catch (err) {
      console.error('Failed to fetch fraud alerts:', err)
    } finally {
      setLoading(false)
    }
  }

  const handleDismiss = async (alertId) => {
    try {
      await axios.patch(`/fraud/alerts/${alertId}`, { status: 'DISMISSED' })
      setAlerts(alerts.filter((a) => a.id !== alertId))
    } catch (err) {
      console.error('Failed to dismiss alert:', err)
    }
  }

  const handleApprove = async (alertId) => {
    try {
      await axios.patch(`/fraud/alerts/${alertId}`, { status: 'APPROVED' })
      setAlerts(alerts.filter((a) => a.id !== alertId))
    } catch (err) {
      console.error('Failed to approve alert:', err)
    }
  }

  return (
    <div>
      <h1 className="text-2xl font-bold text-gray-900 mb-6">Fraud Review Queue</h1>

      <div className="bg-white shadow rounded-lg p-6">
        {loading ? (
          <p className="text-gray-500 text-center py-8">Loading...</p>
        ) : alerts.length === 0 ? (
          <p className="text-gray-500 text-center py-8">
            No pending fraud alerts.
            <br />
            Trigger fraud rules from the Transfer page (send 6+ transactions quickly for velocity check).
          </p>
        ) : (
          <div className="overflow-x-auto">
            <table className="min-w-full divide-y divide-gray-200">
              <thead>
                <tr>
                  <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Time</th>
                  <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Transaction</th>
                  <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Account</th>
                  <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Rule</th>
                  <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Reason</th>
                  <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Score</th>
                  <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-200">
                {alerts.map((alert) => (
                  <tr key={alert.id}>
                    <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-500">
                      {new Date(alert.createdAt).toLocaleString()}
                    </td>
                    <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-900">
                      {alert.transactionId.substring(0, 8)}...
                    </td>
                    <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-900">
                      {alert.accountId.substring(0, 8)}...
                    </td>
                    <td className="px-6 py-4 whitespace-nowrap text-sm">
                      <span className="px-2 inline-flex text-xs leading-5 font-semibold rounded-full bg-red-100 text-red-800">
                        {alert.ruleName}
                      </span>
                    </td>
                    <td className="px-6 py-4 text-sm text-gray-900 max-w-xs truncate">
                      {alert.reason}
                    </td>
                    <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-900">
                      {(alert.score * 100).toFixed(0)}%
                    </td>
                    <td className="px-6 py-4 whitespace-nowrap text-sm space-x-2">
                      <button
                        onClick={() => handleApprove(alert.id)}
                        className="text-green-600 hover:text-green-900"
                      >
                        Approve
                      </button>
                      <button
                        onClick={() => handleDismiss(alert.id)}
                        className="text-red-600 hover:text-red-900"
                      >
                        Dismiss
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  )
}

export default FraudReview
