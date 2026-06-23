import { useState } from 'react'

function FraudReview() {
  const [searchTerm, setSearchTerm] = useState('')

  return (
    <div>
      <h1 className="text-2xl font-bold text-gray-900 mb-6">Fraud Review Queue</h1>

      <div className="bg-white shadow rounded-lg p-6 mb-6">
        <div className="flex space-x-4">
          <input
            type="text"
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
            placeholder="Search flagged transactions..."
            className="flex-1 border border-gray-300 rounded-md shadow-sm py-2 px-3 focus:outline-none focus:ring-indigo-500 focus:border-indigo-500"
          />
          <button className="px-4 py-2 border border-transparent rounded-md shadow-sm text-sm font-medium text-white bg-indigo-600 hover:bg-indigo-700">
            Search
          </button>
        </div>
      </div>

      <div className="bg-white shadow rounded-lg p-6">
        <p className="text-gray-500 text-center py-8">
          Flagged transactions will appear here for manual review.
          <br />
          Trigger fraud rules from the Transfer page (send 6+ transactions quickly for velocity check).
        </p>
      </div>
    </div>
  )
}

export default FraudReview
